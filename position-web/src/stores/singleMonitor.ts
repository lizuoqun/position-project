import { deviceApi, pushApi, pushStreamUrl } from '@/api'
import { useMonitorStore } from '@/stores/monitor'
import type { DeviceMapPoint, PushLocation } from '@/types'

/** 单设备监控同时订阅的设备上限（与后端 PushTicketService.MAX_DEVICES 保持一致） */
export const MAX_MONITOR_DEVICES = 10

const RECONNECT_BASE_DELAY = 3000
const RECONNECT_MAX_DELAY = 15000

export type PushConnection = 'idle' | 'connecting' | 'open' | 'error'

/** 被监控设备的展示状态：位置来自 SSE 推送，名称/分组来自设备列表 */
export interface MonitoredDevice {
  id: number
  deviceNo: string
  deviceName?: string
  groupName?: string
  /** 设备自身状态 0离线 1在线 2故障 3停用 */
  status: number
  /** 实时在线判定（最后上报时间未超过离线阈值） */
  online: boolean
  lng?: number
  lat?: number
  speed?: number
  direction?: number
  battery?: number
  /** 上报时间（毫秒时间戳） */
  ts?: number
  hasLocation: boolean
}

export const useSingleMonitorStore = defineStore('singleMonitor', () => {
  // 复用实时监控页的状态字典与设备图标，保持状态口径一致
  const monitorStore = useMonitorStore()

  const candidates = ref<DeviceMapPoint[]>([])
  const candidateLoading = ref(false)
  const selectedIds = ref<number[]>([])
  const deviceMap = ref<Record<number, MonitoredDevice>>({})
  const connection = ref<PushConnection>('idle')
  const lastError = ref('')
  const lastEventAt = ref('')
  const receivedCount = ref(0)

  let source: EventSource | null = null
  let reconnectTimer: ReturnType<typeof setTimeout> | null = null
  let reconnectAttempt = 0
  let disposed = false

  const devices = computed(() =>
    selectedIds.value
      .map(id => deviceMap.value[id])
      .filter((device): device is MonitoredDevice => Boolean(device))
  )

  const onlineCount = computed(() => devices.value.filter(device => device.online).length)

  const noLocationCount = computed(() => devices.value.filter(device => !device.hasLocation).length)

  const candidateMap = computed(() => new Map(candidates.value.map(item => [item.id, item])))

  const statusMeta = (status: number) => monitorStore.statusMeta(status)

  const iconUri = (status: number) => monitorStore.iconUri(status)

  const preloadIcons = () => monitorStore.preloadIcons()

  /** 展示用状态：在线优先，其次沿用设备的故障/停用状态 */
  const displayStatus = (device: MonitoredDevice) => {
    if (device.online) return 1
    if (device.status === 2 || device.status === 3) return device.status
    return 0
  }

  const formatTime = (ts: number) => new Date(ts).toLocaleTimeString('zh-CN', { hour12: false })

  const touch = () => {
    lastEventAt.value = formatTime(Date.now())
  }

  /** 合并一条位置数据（离线事件只带 deviceId，保留最后一次位置） */
  const mergeLocation = (item: PushLocation, online: boolean) => {
    const id = item.deviceId
    const existing = deviceMap.value[id]
    const meta = candidateMap.value.get(id)
    const lng = item.lng ?? existing?.lng ?? meta?.lastLng
    const lat = item.lat ?? existing?.lat ?? meta?.lastLat
    deviceMap.value[id] = {
      id,
      deviceNo: item.deviceNo || existing?.deviceNo || meta?.deviceNo || String(id),
      deviceName: existing?.deviceName ?? meta?.deviceName,
      groupName: existing?.groupName ?? meta?.groupName,
      status: meta?.status ?? existing?.status ?? 0,
      online,
      lng,
      lat,
      speed: online ? (item.speed ?? existing?.speed) : existing?.speed,
      direction: online ? (item.direction ?? existing?.direction) : existing?.direction,
      battery: online ? (item.battery ?? existing?.battery) : existing?.battery,
      ts: item.ts ?? existing?.ts,
      hasLocation: lng != null && lat != null
    }
  }

  const parseList = (raw: string): PushLocation[] => {
    try {
      const data = JSON.parse(raw) as PushLocation[] | PushLocation
      return Array.isArray(data) ? data : [data]
    } catch {
      return []
    }
  }

  const closeSource = () => {
    if (!source) return
    source.onopen = null
    source.onerror = null
    source.close()
    source = null
  }

  const clearReconnect = () => {
    if (reconnectTimer) {
      clearTimeout(reconnectTimer)
      reconnectTimer = null
    }
  }

  const scheduleReconnect = () => {
    if (disposed || !selectedIds.value.length) return
    connection.value = 'error'
    if (reconnectTimer) return
    const delay = Math.min(RECONNECT_BASE_DELAY * (reconnectAttempt + 1), RECONNECT_MAX_DELAY)
    reconnectTimer = setTimeout(() => {
      reconnectTimer = null
      reconnectAttempt += 1
      void connect()
    }, delay)
  }

  /** 建立 SSE 连接：先换取一次性票据，再由 EventSource 建连 */
  const connect = async () => {
    clearReconnect()
    closeSource()
    if (!selectedIds.value.length) {
      connection.value = 'idle'
      return
    }
    disposed = false
    connection.value = 'connecting'
    lastError.value = ''

    let ticket = ''
    try {
      const result = await pushApi.createTicket(selectedIds.value)
      ticket = result.ticket
    } catch (error) {
      const code = (error as { code?: number } | undefined)?.code
      // 登录失效由请求拦截器统一跳转，其余（无权限/设备不可用）不自动重连，避免死循环
      if (code === 401 || code === 401001) {
        connection.value = 'idle'
        return
      }
      lastError.value = (error as { message?: string } | undefined)?.message || '申请推送票据失败'
      connection.value = 'error'
      return
    }
    if (disposed) return

    const eventSource = new EventSource(pushStreamUrl(ticket))
    source = eventSource
    eventSource.onopen = () => {
      reconnectAttempt = 0
      connection.value = 'open'
      touch()
    }
    eventSource.addEventListener('snapshot', event => {
      connection.value = 'open'
      parseList((event as MessageEvent<string>).data).forEach(item =>
        mergeLocation(item, item.online !== false)
      )
      touch()
    })
    eventSource.addEventListener('location', event => {
      const list = parseList((event as MessageEvent<string>).data)
      list.forEach(item => mergeLocation(item, true))
      receivedCount.value += list.length
      touch()
    })
    eventSource.addEventListener('offline', event => {
      try {
        const payload = JSON.parse((event as MessageEvent<string>).data) as { deviceIds?: number[] }
        ;(payload.deviceIds ?? []).forEach(id => mergeLocation({ deviceId: id }, false))
      } catch {
        // 非法事件忽略
      }
    })
    eventSource.addEventListener('close', event => {
      try {
        const payload = JSON.parse((event as MessageEvent<string>).data) as { reason?: string }
        lastError.value = payload.reason || '推送连接已关闭'
      } catch {
        lastError.value = '推送连接已关闭'
      }
      closeSource()
      scheduleReconnect()
    })
    eventSource.onerror = () => {
      lastError.value = '推送连接中断'
      closeSource()
      scheduleReconnect()
    }
  }

  const disconnect = () => {
    clearReconnect()
    closeSource()
    connection.value = 'idle'
  }

  /** 设置监控设备（去重并截断到上限），并重建连接 */
  const setSelected = (ids: number[]) => {
    const unique = [...new Set(ids)].slice(0, MAX_MONITOR_DEVICES)
    selectedIds.value = unique
    const next: Record<number, MonitoredDevice> = {}
    unique.forEach(id => {
      const existing = deviceMap.value[id]
      const meta = candidateMap.value.get(id)
      const lastReportTs = meta?.lastReportTime
        ? new Date(meta.lastReportTime.replace(' ', 'T')).getTime()
        : undefined
      next[id] = {
        id,
        deviceNo: meta?.deviceNo ?? existing?.deviceNo ?? String(id),
        deviceName: existing?.deviceName ?? meta?.deviceName,
        groupName: existing?.groupName ?? meta?.groupName,
        status: meta?.status ?? existing?.status ?? 0,
        online: false,
        lng: existing?.lng ?? meta?.lastLng,
        lat: existing?.lat ?? meta?.lastLat,
        speed: existing?.speed,
        direction: existing?.direction,
        battery: existing?.battery,
        ts: existing?.ts ?? lastReportTs,
        hasLocation:
          (existing?.lng ?? meta?.lastLng) != null && (existing?.lat ?? meta?.lastLat) != null
      }
    })
    deviceMap.value = next
    reconnectAttempt = 0
    void connect()
  }

  /** 勾选/取消单台设备（达到上限时忽略新增） */
  const toggleDevice = (id: number) => {
    if (selectedIds.value.includes(id)) {
      setSelected(selectedIds.value.filter(item => item !== id))
      return
    }
    if (selectedIds.value.length >= MAX_MONITOR_DEVICES) return
    setSelected([...selectedIds.value, id])
  }

  /** 加载可监控设备（普通用户仅本人拥有或被授权查看的设备） */
  const loadCandidates = async () => {
    candidateLoading.value = true
    try {
      candidates.value = await deviceApi.mapPoints()
      // 同步一次设备状态，避免选中后仍展示旧状态
      selectedIds.value.forEach(id => {
        const meta = candidateMap.value.get(id)
        const existing = deviceMap.value[id]
        if (meta && existing) {
          existing.status = meta.status
          existing.deviceName = existing.deviceName ?? meta.deviceName
          existing.groupName = existing.groupName ?? meta.groupName
        }
      })
    } catch {
      // 业务错误已由请求拦截器提示
    } finally {
      candidateLoading.value = false
    }
  }

  /** 页面卸载：关闭连接，避免遗留 SSE 会话 */
  const dispose = () => {
    disposed = true
    clearReconnect()
    closeSource()
    connection.value = 'idle'
  }

  return {
    candidates,
    candidateLoading,
    selectedIds,
    devices,
    deviceMap,
    connection,
    lastError,
    lastEventAt,
    receivedCount,
    onlineCount,
    noLocationCount,
    statusMeta,
    iconUri,
    displayStatus,
    preloadIcons,
    formatTime,
    connect,
    disconnect,
    setSelected,
    toggleDevice,
    loadCandidates,
    dispose
  }
})
