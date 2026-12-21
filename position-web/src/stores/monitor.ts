import { defineStore } from 'pinia'
import { computed, reactive, ref, watch } from 'vue'
import { deviceApi, geofenceApi } from '@/api'
import { loadIcon } from '@/assets/icons'
import type { DeviceMapPoint, Geofence } from '@/types'

export interface StatusInfo {
  label: string
  color: string
  icon: string
}

const STATUS_INFO: Record<number, StatusInfo> = {
  0: { label: '离线', color: '#909399', icon: 'device-offline' },
  1: { label: '在线', color: '#67c23a', icon: 'device-online' },
  2: { label: '故障', color: '#f56c6c', icon: 'device-fault' },
  3: { label: '停用', color: '#e6a23c', icon: 'device-disabled' }
}

const EMPTY_ICON =
  'data:image/svg+xml;charset=utf-8,%3Csvg xmlns=%22http://www.w3.org/2000/svg%22/%3E'

const REFRESH_INTERVAL = 30000

export const useMonitorStore = defineStore('monitor', () => {
  const points = ref<DeviceMapPoint[]>([])
  const loading = ref(false)
  const keyword = ref('')
  const autoRefresh = ref(true)
  const lastUpdated = ref('')
  const svgCache = reactive<Record<number, string>>({})

  // ---------- 当前用户围栏 ----------
  const fences = ref<Geofence[]>([])
  const fenceVisible = ref(true)

  const toggleFenceVisible = () => {
    fenceVisible.value = !fenceVisible.value
  }

  let refreshTimer: ReturnType<typeof setInterval> | null = null

  const statusMeta = (status: number): StatusInfo =>
    STATUS_INFO[status] ?? { label: '未知', color: '#94a3b8', icon: 'device-offline' }

  const legend = [1, 0, 2, 3].map(value => ({ value, ...statusMeta(value) }))

  const statusVisible = reactive<Record<number, boolean>>({ 1: true, 0: true, 2: true, 3: true })

  const toggleStatusVisible = (status: number) => {
    statusVisible[status] = !statusVisible[status]
  }

  const noLocationCount = computed(() => points.value.filter(p => !p.hasLocation).length)

  const filteredPoints = computed(() => {
    const kw = keyword.value.trim().toLowerCase()
    if (!kw) return points.value
    return points.value.filter(p =>
      `${p.deviceNo} ${p.deviceName ?? ''} ${p.groupName ?? ''}`.toLowerCase().includes(kw)
    )
  })

  const shortTime = (value?: string) => (value ? value.slice(5, 16) : '-')

  const iconUri = (status: number) => {
    const svg = svgCache[status]
    return svg ? `data:image/svg+xml;charset=utf-8,${encodeURIComponent(svg)}` : EMPTY_ICON
  }

  const preloadIcons = () =>
    Promise.all(
      [1, 0, 2, 3].map(async status => {
        svgCache[status] = await loadIcon(statusMeta(status).icon)
      })
    )

  const loadPoints = async () => {
    loading.value = true
    try {
      points.value = await deviceApi.mapPoints()
      lastUpdated.value = new Date().toLocaleTimeString('zh-CN', { hour12: false })
    } catch {
      // 业务错误已由请求拦截器提示
    } finally {
      loading.value = false
    }
  }

  const loadFences = async () => {
    try {
      fences.value = await geofenceApi.myList()
    } catch {
      fences.value = []
    }
  }

  const stopAutoRefresh = () => {
    if (refreshTimer) {
      clearInterval(refreshTimer)
      refreshTimer = null
    }
  }

  const startAutoRefresh = () => {
    stopAutoRefresh()
    if (autoRefresh.value) {
      refreshTimer = setInterval(() => {
        loadPoints()
        loadFences()
      }, REFRESH_INTERVAL)
    }
  }

  watch(autoRefresh, value => (value ? startAutoRefresh() : stopAutoRefresh()))

  const dispose = () => stopAutoRefresh()

  return {
    points,
    loading,
    keyword,
    autoRefresh,
    lastUpdated,
    fences,
    fenceVisible,
    toggleFenceVisible,
    statusMeta,
    legend,
    statusVisible,
    toggleStatusVisible,
    noLocationCount,
    filteredPoints,
    shortTime,
    iconUri,
    preloadIcons,
    loadPoints,
    loadFences,
    startAutoRefresh,
    dispose
  }
})
