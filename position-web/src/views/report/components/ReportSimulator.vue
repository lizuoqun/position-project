<template>
  <section
    class="flex w-[420px] shrink-0 flex-col overflow-hidden rounded-xl border border-[#eef2f7] bg-white shadow-[0_2px_10px_rgba(15,23,42,0.04)] max-[1200px]:w-full"
  >
    <div class="flex items-start justify-between gap-2 border-b border-[#eef2f7] px-[18px] py-3.5">
      <div>
        <h2 class="m-0 text-[16px] font-semibold text-[#0f172a]">模拟位置上报</h2>
        <p class="mt-1 mb-0 text-xs text-[#94a3b8]">模拟设备上报实时位置，入库并刷新设备最新位置</p>
      </div>
      <el-tag v-if="simulating" type="success" effect="light" round>
        <span class="inline-flex items-center gap-1">
          <span class="h-1.5 w-1.5 animate-pulse rounded-full bg-[#67c23a]"></span>
          模拟中 {{ simCount }} 次
        </span>
      </el-tag>
    </div>

    <div class="min-h-0 flex-1 overflow-auto px-[18px] py-4">
      <el-form ref="formRef" :model="form" :rules="rules" label-position="top">
        <el-form-item label="上报设备" prop="deviceId">
          <el-select
            v-model="form.deviceId"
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

        <div class="grid grid-cols-2 gap-x-3">
          <el-form-item label="经度（°）" prop="lng">
            <el-input-number
              v-model="form.lng"
              :precision="7"
              :step="0.0001"
              :min="-180"
              :max="180"
              controls-position="right"
              class="w-full!"
            />
          </el-form-item>
          <el-form-item label="纬度（°）" prop="lat">
            <el-input-number
              v-model="form.lat"
              :precision="7"
              :step="0.0001"
              :min="-90"
              :max="90"
              controls-position="right"
              class="w-full!"
            />
          </el-form-item>
        </div>

        <div class="-mt-1 mb-3.5 flex flex-wrap items-center gap-2">
          <el-button size="small" plain type="primary" :disabled="simulating" @click="randomizeAll">
            随机生成
          </el-button>
          <el-button size="small" plain :disabled="simulating" @click="useLastLocation">
            使用上次位置
          </el-button>
          <span class="text-xs text-[#94a3b8]">随机生成将同步填充速度、方向等参数</span>
        </div>

        <div class="grid grid-cols-2 gap-x-3">
          <el-form-item label="速度（km/h）">
            <el-input-number
              v-model="form.speed"
              :precision="2"
              :step="1"
              :min="0"
              :max="500"
              controls-position="right"
              class="w-full!"
            />
          </el-form-item>
          <el-form-item label="方向角（°）">
            <el-input-number
              v-model="form.direction"
              :precision="0"
              :step="1"
              :min="0"
              :max="359"
              controls-position="right"
              class="w-full!"
            />
          </el-form-item>
        </div>

        <div class="grid grid-cols-2 gap-x-3">
          <el-form-item label="海拔（m）">
            <el-input-number
              v-model="form.altitude"
              :precision="2"
              :step="1"
              :min="-500"
              :max="10000"
              controls-position="right"
              class="w-full!"
            />
          </el-form-item>
          <el-form-item label="定位精度（m）">
            <el-input-number
              v-model="form.accuracy"
              :precision="2"
              :step="1"
              :min="0"
              :max="10000"
              controls-position="right"
              class="w-full!"
            />
          </el-form-item>
        </div>

        <el-form-item>
          <template #label>
            <div class="flex w-full items-center justify-between">
              <span>电量</span>
              <span class="ml-1 text-xs font-normal" :style="{ color: batteryColor(form.battery) }">
                {{ form.battery }}%
              </span>
            </div>
          </template>
          <el-slider v-model="form.battery" :min="0" :max="100" :step="1" show-stops />
        </el-form-item>

        <el-form-item label="上报时间" prop="reportTime">
          <div class="flex w-full items-center gap-2">
            <el-date-picker
              v-model="form.reportTime"
              type="datetime"
              placeholder="请选择上报时间"
              value-format="YYYY-MM-DD HH:mm:ss"
              class="min-w-0 flex-1!"
            />
            <el-button :disabled="simulating" @click="setNow">此刻</el-button>
          </div>
        </el-form-item>
      </el-form>
    </div>

    <div class="shrink-0 border-t border-[#eef2f7] px-[18px] py-3">
      <div class="flex gap-2">
        <el-button
          type="primary"
          class="flex-1!"
          :loading="submitting"
          :disabled="simulating"
          @click="submit"
        >
          立即上报
        </el-button>
        <el-button :disabled="submitting || simulating" @click="resetForm">重置</el-button>
      </div>
      <div class="mt-3 rounded-lg border border-[#e6f0ff] bg-[#f5f9ff] px-3 py-2.5">
        <div class="flex flex-wrap items-center gap-2">
          <span class="text-xs font-medium text-[#334155]">连续模拟</span>
          <el-select v-model="simInterval" size="small" class="w-[88px]!" :disabled="simulating">
            <el-option
              v-for="second in SIM_INTERVALS"
              :key="second"
              :label="`每 ${second} 秒`"
              :value="second"
            />
          </el-select>
          <el-button
            v-if="!simulating"
            size="small"
            type="success"
            plain
            :disabled="submitting"
            @click="startSimulation"
          >
            开始模拟
          </el-button>
          <el-button v-else size="small" type="danger" plain @click="stopSimulation()">
            停止模拟
          </el-button>
          <span class="ml-auto text-xs text-[#94a3b8]">
            {{ simulating ? `已上报 ${simCount} 次` : '围绕当前位置随机漂移上报' }}
          </span>
        </div>
      </div>
    </div>
  </section>
</template>

<script setup lang="ts">
import { ElMessage } from 'element-plus'
import type { FormInstance, FormRules } from 'element-plus'
import dayjs from '@/utils/dayjs'
import { deviceApi, deviceReportApi, userApi } from '@/api'
import { useUserStore } from '@/stores/user'
import type { Device, DeviceQuery, DeviceReportSubmitData } from '@/types'
import { batteryColor, statusMeta } from '../reportMeta'

const emit = defineEmits<{ submitted: [] }>()

const SIM_INTERVALS = [1, 2, 3, 5]
const DEFAULT_LNG = 116.397428
const DEFAULT_LAT = 39.90923

const userStore = useUserStore()

const nowString = () => dayjs().format('YYYY-MM-DD HH:mm:ss')
const clamp = (value: number, min: number, max: number) => Math.min(max, Math.max(min, value))

// ---------- 上报表单 ----------
const formRef = ref<FormInstance>()
const form = reactive({
  deviceId: undefined as number | undefined,
  lng: DEFAULT_LNG,
  lat: DEFAULT_LAT,
  altitude: 45,
  speed: 0,
  direction: 0,
  accuracy: 8,
  battery: 100,
  reportTime: nowString()
})

const rules: FormRules = {
  deviceId: [{ required: true, message: '请选择上报设备', trigger: 'change' }],
  lng: [{ required: true, message: '请输入经度', trigger: 'blur' }],
  lat: [{ required: true, message: '请输入纬度', trigger: 'blur' }],
  reportTime: [{ required: true, message: '请选择上报时间', trigger: 'change' }]
}

// ---------- 设备选择（普通用户仅本人设备） ----------
const deviceLoading = ref(false)
const deviceOptions = ref<Device[]>([])
const selectedDevice = ref<Device | null>(null)
let searchSeq = 0

const deviceLabel = (device: Device) =>
  device.deviceName ? `${device.deviceNo} · ${device.deviceName}` : device.deviceNo

const ensureUserId = async () => {
  if (userStore.isAdmin || userStore.userInfo.id) return
  try {
    const profile = await userApi.getProfile()
    userStore.setUserInfo({
      ...userStore.userInfo,
      id: profile.id,
      username: profile.username,
      nickname: profile.nickname,
      avatar: profile.avatar,
      admin: profile.admin === true
    })
  } catch {
    // 拦截器已提示
  }
}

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

const handleDeviceChange = (id: number) => {
  if (simulating.value) stopSimulation(false)
  const device = deviceOptions.value.find(d => d.id === id) ?? null
  selectedDevice.value = device
  if (device?.lastLng != null && device?.lastLat != null) {
    form.lng = Number(device.lastLng)
    form.lat = Number(device.lastLat)
  }
}

const loadDeviceOptions = async () => {
  deviceLoading.value = true
  try {
    const records = await fetchDevices('')
    deviceOptions.value = records
    if (records.length) {
      if (form.deviceId == null || !records.some(d => d.id === form.deviceId)) {
        form.deviceId = records[0].id
      }
      handleDeviceChange(form.deviceId)
    }
  } catch {
    // 拦截器已提示
  } finally {
    deviceLoading.value = false
  }
}

const refreshSelectedDevice = async () => {
  const id = form.deviceId
  if (!id) return
  try {
    const device = await deviceApi.detail(id)
    selectedDevice.value = device
    const index = deviceOptions.value.findIndex(d => d.id === id)
    if (index >= 0) {
      deviceOptions.value[index] = device
    } else {
      deviceOptions.value = [device, ...deviceOptions.value]
    }
  } catch {
    // 忽略刷新失败
  }
}

// ---------- 表单操作 ----------
const setNow = () => {
  form.reportTime = nowString()
}

const randomizeAll = () => {
  const baseLng = Number(form.lng) || DEFAULT_LNG
  const baseLat = Number(form.lat) || DEFAULT_LAT
  form.lng = Number((baseLng + (Math.random() - 0.5) * 0.004).toFixed(7))
  form.lat = Number((baseLat + (Math.random() - 0.5) * 0.003).toFixed(7))
  form.speed = Number((Math.random() * 65).toFixed(2))
  form.direction = Math.floor(Math.random() * 360)
  form.altitude = Number((20 + Math.random() * 60).toFixed(2))
  form.accuracy = Number((3 + Math.random() * 10).toFixed(2))
  if (form.battery == null || form.battery < 10) {
    form.battery = Math.floor(70 + Math.random() * 31)
  }
  if (!form.reportTime) form.reportTime = nowString()
}

const useLastLocation = () => {
  const device = selectedDevice.value
  if (!device || device.lastLng == null || device.lastLat == null) {
    ElMessage.warning('该设备暂无历史位置，请先随机生成坐标')
    return
  }
  form.lng = Number(device.lastLng)
  form.lat = Number(device.lastLat)
  ElMessage.success('已填入设备上次上报位置')
}

const resetForm = () => {
  if (simulating.value) stopSimulation(false)
  const deviceId = form.deviceId
  Object.assign(form, {
    deviceId,
    lng: DEFAULT_LNG,
    lat: DEFAULT_LAT,
    altitude: 45,
    speed: 0,
    direction: 0,
    accuracy: 8,
    battery: 100,
    reportTime: nowString()
  })
  if (selectedDevice.value?.lastLng != null && selectedDevice.value?.lastLat != null) {
    form.lng = Number(selectedDevice.value.lastLng)
    form.lat = Number(selectedDevice.value.lastLat)
  }
  formRef.value?.clearValidate()
}

const buildPayload = (): DeviceReportSubmitData => ({
  deviceId: form.deviceId as number,
  lng: Number(form.lng),
  lat: Number(form.lat),
  altitude: form.altitude == null ? undefined : Number(form.altitude),
  speed: form.speed == null ? undefined : Number(form.speed),
  direction: form.direction == null ? undefined : Math.round(form.direction),
  accuracy: form.accuracy == null ? undefined : Number(form.accuracy),
  battery: form.battery == null ? undefined : Math.round(form.battery),
  reportTime: form.reportTime || undefined
})

const validateForm = async () => {
  try {
    await formRef.value?.validate()
    return true
  } catch {
    return false
  }
}

// ---------- 单次上报 ----------
const submitting = ref(false)

const submit = async () => {
  if (!form.deviceId) {
    ElMessage.warning('请先选择上报设备')
    return
  }
  if (!(await validateForm())) return
  submitting.value = true
  try {
    await deviceReportApi.submit(buildPayload())
    ElMessage.success('位置上报成功，已入库')
    form.reportTime = nowString()
    await refreshSelectedDevice()
    emit('submitted')
  } catch {
    // 拦截器已提示
  } finally {
    submitting.value = false
  }
}

// ---------- 连续模拟上报 ----------
const simulating = ref(false)
const simInterval = ref(2)
const simCount = ref(0)
let simTimer: ReturnType<typeof setInterval> | null = null
let simBusy = false

const clearSimTimer = () => {
  if (simTimer) {
    clearInterval(simTimer)
    simTimer = null
  }
}

const simulationTick = async () => {
  if (simBusy || !form.deviceId) return
  simBusy = true
  try {
    form.lng = Number(
      clamp(Number(form.lng) + (Math.random() - 0.5) * 0.0007, -180, 180).toFixed(7)
    )
    form.lat = Number(clamp(Number(form.lat) + (Math.random() - 0.5) * 0.0005, -90, 90).toFixed(7))
    form.speed = Number((Math.random() * 55).toFixed(2))
    form.direction = Math.floor(Math.random() * 360)
    form.accuracy = Number((3 + Math.random() * 8).toFixed(2))
    if (Math.random() < 0.4) form.battery = Math.max(0, form.battery - 1)
    form.reportTime = nowString()
    await deviceReportApi.submit(buildPayload())
    simCount.value += 1
    if (simCount.value % 5 === 0) {
      await refreshSelectedDevice()
      emit('submitted')
    }
  } catch {
    ElMessage.warning('连续模拟已停止')
    stopSimulation(false)
  } finally {
    simBusy = false
  }
}

const startSimulation = async () => {
  if (simulating.value) return
  if (!form.deviceId) {
    ElMessage.warning('请先选择上报设备')
    return
  }
  if (!(await validateForm())) return
  simulating.value = true
  simCount.value = 0
  await simulationTick()
  if (!simulating.value) return
  clearSimTimer()
  simTimer = setInterval(simulationTick, simInterval.value * 1000)
}

const stopSimulation = (refresh = true) => {
  clearSimTimer()
  if (!simulating.value) return
  simulating.value = false
  if (refresh) {
    refreshSelectedDevice()
    emit('submitted')
  }
}

onMounted(async () => {
  await ensureUserId()
  await loadDeviceOptions()
})

onUnmounted(() => {
  clearSimTimer()
})
</script>
