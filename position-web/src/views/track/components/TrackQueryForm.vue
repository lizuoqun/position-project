<template>
  <div class="flex min-h-0 flex-col overflow-hidden">
    <div class="flex items-start justify-between border-b border-[#eef2f7] px-4 py-3.5">
      <div>
        <h2 class="m-0 text-[16px] font-semibold text-[#0f172a]">轨迹回放</h2>
        <p class="mt-1 mb-0 text-xs text-[#94a3b8]">选择设备与时间段，查看历史行驶轨迹</p>
      </div>
      <el-tag v-if="queried" type="info" effect="plain" size="small" round>
        共 {{ points.length }} 个点
      </el-tag>
    </div>

    <div class="min-h-0 flex-1 overflow-y-auto px-4 py-4">
      <el-form label-position="top">
        <el-form-item label="回放设备">
          <el-select
            v-model="deviceId"
            filterable
            remote
            reserve-keyword
            :remote-method="searchDevices"
            :loading="deviceLoading"
            placeholder="输入设备编号 / 名称搜索"
            class="w-full!"
            @change="handleDeviceChange"
          >
            <el-option
              v-for="device in deviceOptions"
              :key="device.id"
              :label="deviceLabel(device)"
              :value="device.id"
            >
              <div class="flex items-center justify-between gap-3">
                <span class="truncate">{{ deviceLabel(device) }}</span>
                <span class="shrink-0 text-xs text-[#94a3b8]">
                  {{ statusMeta(device.status).label }}
                </span>
              </div>
            </el-option>
          </el-select>
        </el-form-item>

        <div
          v-if="selectedDevice"
          class="mb-3.5 flex items-center justify-between gap-2 rounded-lg bg-[#f8fafc] px-3 py-2 text-xs"
        >
          <div class="min-w-0">
            <span class="font-medium text-[#334155]">{{ selectedDevice.deviceNo }}</span>
            <span v-if="selectedDevice.deviceName" class="ml-1.5 text-[#64748b]">
              {{ selectedDevice.deviceName }}
            </span>
            <div class="mt-1 truncate text-[#94a3b8]">
              上次位置：
              {{
                selectedDevice.lastLng != null && selectedDevice.lastLat != null
                  ? `${Number(selectedDevice.lastLng).toFixed(6)}, ${Number(selectedDevice.lastLat).toFixed(6)}`
                  : '暂无'
              }}
              · {{ selectedDevice.lastReportTime || '未上报' }}
            </div>
          </div>
          <el-tag
            :type="statusMeta(selectedDevice.status).tag"
            size="small"
            effect="light"
            round
            class="shrink-0!"
          >
            {{ statusMeta(selectedDevice.status).label }}
          </el-tag>
        </div>

        <el-form-item label="回放时间段">
          <el-date-picker
            v-model="dateRange"
            type="datetimerange"
            range-separator="至"
            start-placeholder="开始时间"
            end-placeholder="结束时间"
            value-format="YYYY-MM-DD HH:mm:ss"
            :shortcuts="shortcuts"
            :disabled-date="disabledDate"
            unlink-panels
            class="w-full!"
            @calendar-change="handleCalendarChange"
            @visible-change="handleVisibleChange"
          />
          <div class="mt-1.5 text-xs text-[#94a3b8]">可选范围：最长支持 31 天</div>
        </el-form-item>

        <el-form-item label="轨迹处理">
          <div class="flex w-full flex-col gap-2.5 rounded-lg bg-[#f8fafc] px-3 py-2.5">
            <div class="flex items-center justify-between gap-3">
              <div class="min-w-0">
                <div class="text-xs text-[#334155]">异常去噪</div>
                <div class="mt-0.5 truncate text-[11px] text-[#94a3b8]">
                  剔除漂移、重复与静止抖动点
                </div>
              </div>
              <el-switch v-model="denoiseEnabled" class="shrink-0" />
            </div>
            <div class="h-px bg-[#eef2f7]"></div>
            <div class="flex items-center justify-between gap-3">
              <div class="min-w-0">
                <div class="text-xs text-[#334155]">轨迹抽稀</div>
                <div class="mt-0.5 truncate text-[11px] text-[#94a3b8]">减少点数，保持轨迹形状</div>
              </div>
              <el-switch v-model="simplifyEnabled" class="shrink-0" />
            </div>
          </div>
        </el-form-item>
      </el-form>

      <div class="flex gap-2">
        <el-button
          type="primary"
          class="flex-1!"
          :loading="loading"
          :disabled="!deviceId"
          @click="queryTrack"
        >
          查询轨迹
        </el-button>
        <el-button :disabled="loading" @click="resetTrack">重置</el-button>
      </div>

      <div v-if="queried" class="mt-4 rounded-lg border border-[#e6f0ff] bg-[#f5f9ff] px-3 py-3">
        <div class="grid grid-cols-3 gap-2 text-center">
          <div>
            <div class="text-[11px] text-[#94a3b8]">轨迹点数</div>
            <div class="mt-0.5 text-[15px] font-semibold text-[#1e293b]">
              {{ points.length }}
            </div>
          </div>
          <div>
            <div class="text-[11px] text-[#94a3b8]">行驶里程</div>
            <div class="mt-0.5 text-[15px] font-semibold text-[#1e293b]">
              {{ mileageText }}
            </div>
          </div>
          <div>
            <div class="text-[11px] text-[#94a3b8]">时间跨度</div>
            <div class="mt-0.5 text-[15px] font-semibold text-[#1e293b]">
              {{ durationText }}
            </div>
          </div>
        </div>
        <div
          v-if="points.length"
          class="mt-3 border-t border-[#e6f0ff] pt-2.5 text-xs leading-5 text-[#64748b] flex justify-between"
        >
          <div>开始：{{ points[0].ts }}</div>
          <div>结束：{{ points[points.length - 1].ts }}</div>
        </div>
        <div
          v-else
          class="mt-3 border-t border-[#e6f0ff] pt-2.5 text-center text-xs text-[#94a3b8]"
        >
          该时间段内暂无轨迹数据
        </div>
      </div>
      <div
        v-else-if="!loading"
        class="mt-4 rounded-lg border border-dashed border-[#e2e8f0] bg-[#f8fafc] px-3 py-6 text-center text-xs leading-5 text-[#94a3b8]"
      >
        选择设备与时间段后点击「查询轨迹」
        <br />
        查询结果将以折线展示在地图上
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ElMessage } from 'element-plus'
import dayjs from '@/utils/dayjs'
import { deviceApi } from '@/api'
import { useUserStore } from '@/stores/user'
import type { Device, DeviceQuery, DeviceTrackPoint } from '@/types'

const props = defineProps<{
  loading: boolean
  queried: boolean
  points: DeviceTrackPoint[]
}>()
const emit = defineEmits<{
  query: [
    params: {
      deviceId: number
      startTime: string
      endTime: string
      denoise: boolean
      simplify: boolean
    }
  ]
  reset: []
}>()

const STATUS_META: Record<
  number,
  { label: string; tag: 'info' | 'success' | 'danger' | 'warning' }
> = {
  0: { label: '离线', tag: 'info' },
  1: { label: '在线', tag: 'success' },
  2: { label: '故障', tag: 'danger' },
  3: { label: '停用', tag: 'warning' }
}

const statusMeta = (status?: number) => STATUS_META[status ?? 0] ?? STATUS_META[0]
const DATE_FMT = 'YYYY-MM-DD HH:mm:ss'
/** 时间段最大跨度（天） */
const MAX_RANGE_DAYS = 31
const userStore = useUserStore()

// ---------- 默认查询最近三天，打开页面即可直接选择设备查询 ----------
const dateRange = ref<[string, string] | null>([
  dayjs().subtract(3, 'day').format(DATE_FMT),
  dayjs().format(DATE_FMT)
])

// 选择区间过程中已点下的那一端（用于限制另一端最多 31 天）
const pickingRange = ref<[Date, Date | null] | null>(null)

const handleCalendarChange = (value: [Date, Date | null]) => {
  pickingRange.value = value
}

const handleVisibleChange = (visible: boolean) => {
  if (!visible) pickingRange.value = null
}

const disabledDate = (date: Date) => {
  const range = pickingRange.value
  if (!range) return false
  const [start, end] = range
  if (!end) return dayjs(date).isAfter(dayjs(start).add(MAX_RANGE_DAYS, 'day'), 'day')
  return dayjs(date).isBefore(dayjs(end).subtract(MAX_RANGE_DAYS, 'day'), 'day')
}

const shortcuts = [
  {
    text: '最近三天',
    value: (): [Date, Date] => [dayjs().subtract(3, 'day').toDate(), new Date()]
  },
  {
    text: '最近一周',
    value: (): [Date, Date] => [dayjs().subtract(7, 'day').toDate(), new Date()]
  },
  {
    text: '最近一个月',
    value: (): [Date, Date] => [dayjs().subtract(1, 'month').toDate(), new Date()]
  }
]

// ---------- 设备选择（普通用户仅本人设备） ----------
const deviceLoading = ref(false)
const deviceOptions = ref<Device[]>([])
const deviceId = ref<number | undefined>(undefined)
const selectedDevice = ref<Device | null>(null)
let searchSeq = 0

const deviceLabel = (device: Device) =>
  device.deviceName ? `${device.deviceNo} · ${device.deviceName}` : device.deviceNo

const fetchDevices = async (keyword = '') => {
  const params: DeviceQuery = { pageNum: 1, pageSize: 50 }
  const kw = keyword.trim()
  if (kw) params.keyword = kw
  if (!userStore.isAdmin && userStore.userInfo.id) params.ownerId = userStore.userInfo.id
  const res = await deviceApi.page(params)
  let records = res.records || []
  if (selectedDevice.value && !records.some(d => d.id === selectedDevice.value!.id)) {
    records = [selectedDevice.value, ...records]
  }
  return records
}

const searchDevices = async (keyword: string) => {
  const seq = ++searchSeq
  deviceLoading.value = true
  try {
    const records = await fetchDevices(keyword)
    if (seq === searchSeq) deviceOptions.value = records
  } catch {
    // 拦截器已提示
  } finally {
    if (seq === searchSeq) deviceLoading.value = false
  }
}

const loadDeviceOptions = async () => {
  deviceLoading.value = true
  try {
    deviceOptions.value = await fetchDevices('')
  } catch {
    // 拦截器已提示
  } finally {
    deviceLoading.value = false
  }
}

const handleDeviceChange = (id: number) => {
  const device = deviceOptions.value.find(d => d.id === id) ?? null
  selectedDevice.value = device
}

// ---------- 里程与时间跨度统计 ----------
const haversine = (a: DeviceTrackPoint, b: DeviceTrackPoint) => {
  const rad = Math.PI / 180
  const dLat = (Number(b.lat) - Number(a.lat)) * rad
  const dLng = (Number(b.lng) - Number(a.lng)) * rad
  const lat1 = Number(a.lat) * rad
  const lat2 = Number(b.lat) * rad
  const h = Math.sin(dLat / 2) ** 2 + Math.cos(lat1) * Math.cos(lat2) * Math.sin(dLng / 2) ** 2
  return 6371000 * 2 * Math.asin(Math.sqrt(h))
}

const mileageText = computed(() => {
  const list = props.points
  if (list.length < 2) return '-'
  let meters = 0
  for (let i = 1; i < list.length; i++) {
    meters += haversine(list[i - 1], list[i])
  }
  return meters >= 1000 ? `${(meters / 1000).toFixed(2)} km` : `${meters.toFixed(0)} m`
})

const durationText = computed(() => {
  const list = props.points
  if (!list.length) return '-'
  const ms = dayjs(list[list.length - 1].ts).valueOf() - dayjs(list[0].ts).valueOf()
  if (!Number.isFinite(ms) || ms <= 0) return '0 分钟'
  const mins = Math.round(ms / 60000)
  if (mins < 60) return `${mins} 分钟`
  const hours = Math.floor(mins / 60)
  const restMin = mins % 60
  if (hours < 24) return restMin ? `${hours} 小时 ${restMin} 分` : `${hours} 小时`
  const days = Math.floor(hours / 24)
  const restHour = hours % 24
  return restHour ? `${days} 天 ${restHour} 小时` : `${days} 天`
})

// ---------- 轨迹处理开关（默认开启，由后端按入参决定是否执行） ----------
const denoiseEnabled = ref(true)
const simplifyEnabled = ref(true)

// ---------- 查询与重置 ----------
const queryTrack = () => {
  if (!deviceId.value) {
    ElMessage.warning('请先选择回放设备')
    return
  }
  if (!dateRange.value || !dateRange.value[0] || !dateRange.value[1]) {
    ElMessage.warning('请选择回放时间段')
    return
  }
  const [startTime, endTime] = dateRange.value
  if (!dayjs(endTime).isAfter(dayjs(startTime))) {
    ElMessage.warning('结束时间必须晚于开始时间')
    return
  }
  if (dayjs(endTime).isAfter(dayjs(startTime).add(MAX_RANGE_DAYS, 'day'))) {
    ElMessage.warning(`回放时间段最长支持 ${MAX_RANGE_DAYS} 天`)
    return
  }
  emit('query', {
    deviceId: deviceId.value,
    startTime,
    endTime,
    denoise: denoiseEnabled.value,
    simplify: simplifyEnabled.value
  })
}

const resetTrack = () => {
  dateRange.value = [dayjs().subtract(3, 'day').format(DATE_FMT), dayjs().format(DATE_FMT)]
  emit('reset')
}

onMounted(() => {
  loadDeviceOptions()
})
</script>
