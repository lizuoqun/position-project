<template>
  <div class="relative min-h-0 w-full flex-1 overflow-hidden bg-[#eef3f8]">
    <SingleMap ref="mapRef" />

    <!-- 左侧设备选择与实时状态面板 -->
    <aside
      class="absolute bottom-4 left-4 top-4 z-[1000] flex w-[360px] max-w-[calc(100vw-2rem)] flex-col overflow-hidden rounded-xl border border-white/80 bg-white/95 shadow-[0_8px_30px_rgba(15,46,80,0.16)] backdrop-blur"
    >
      <header class="flex items-center gap-2 border-b border-slate-100 px-4 py-3">
        <div class="text-base font-semibold text-slate-800">单设备监控</div>
        <span class="ml-auto flex items-center gap-1 text-sm" :style="{ color: statusColor }">
          <span
            class="inline-block h-2 w-2 rounded-full"
            :style="{ backgroundColor: statusColor }"
          ></span>
          {{ statusText }}
        </span>
      </header>

      <div class="border-b border-slate-100 px-4 py-3">
        <el-select
          v-model="selected"
          multiple
          filterable
          collapse-tags
          :max-collapse-tags="2"
          :multiple-limit="MAX_MONITOR_DEVICES"
          :loading="store.candidateLoading"
          placeholder="选择需要监控的设备"
          class="w-full"
        >
          <el-option
            v-for="item in store.candidates"
            :key="item.id"
            :label="item.deviceName ? `${item.deviceName}（${item.deviceNo}）` : item.deviceNo"
            :value="item.id"
          />
        </el-select>
        <p class="mt-2 text-sm text-slate-400">
          已选 {{ store.devices.length }} / {{ MAX_MONITOR_DEVICES }} 台，位置由服务端实时推送
        </p>
      </div>

      <div class="min-h-0 flex-1 overflow-y-auto px-3 py-3">
        <el-empty
          v-if="!store.devices.length"
          description="请选择 1~10 台设备开始监控"
          :image-size="76"
        />
        <div
          v-for="device in store.devices"
          :key="device.id"
          class="mb-2 rounded-lg border border-slate-100 bg-white px-3 py-2 transition hover:border-[#409eff]"
        >
          <div class="flex items-center gap-2">
            <img :src="store.iconUri(store.displayStatus(device))" class="h-6 w-6" alt="" />
            <button
              type="button"
              class="truncate text-left text-base font-medium text-slate-800 hover:text-[#409eff]"
              @click="focus(device.id)"
            >
              {{ device.deviceName || device.deviceNo }}
            </button>
            <span
              class="ml-auto shrink-0 text-sm"
              :style="{ color: store.statusMeta(store.displayStatus(device)).color }"
            >
              {{ store.statusMeta(store.displayStatus(device)).label }}
            </span>
            <button
              type="button"
              class="shrink-0 text-sm text-slate-400 hover:text-[#f56c6c]"
              @click="store.toggleDevice(device.id)"
            >
              移除
            </button>
          </div>
          <div class="mt-1.5 grid grid-cols-2 gap-x-3 gap-y-1 text-sm text-slate-500">
            <span class="truncate">编号 {{ device.deviceNo }}</span>
            <span>速度 {{ speedText(device) }}</span>
            <span>电量 {{ device.battery != null ? `${device.battery}%` : '-' }}</span>
            <span>更新 {{ device.ts ? store.formatTime(device.ts) : '-' }}</span>
          </div>
          <div class="mt-1 text-sm text-slate-400">经纬度 {{ locationText(device) }}</div>
        </div>
      </div>

      <footer class="border-t border-slate-100 px-4 py-2 text-sm text-slate-400">
        已接收 {{ store.receivedCount }} 次位置推送 · 最近推送
        {{ store.lastEventAt || '-' }}
      </footer>
    </aside>

    <!-- 右上角连接状态与地图工具 -->
    <div class="pointer-events-none absolute right-4 top-4 z-[1000] flex flex-col items-end gap-2">
      <div
        class="pointer-events-auto flex items-center gap-3 rounded-lg bg-white/95 px-3 py-2 text-sm text-slate-500 shadow"
      >
        <span>在线 {{ store.onlineCount }} / {{ store.devices.length }}</span>
        <span v-if="store.noLocationCount">无位置 {{ store.noLocationCount }}</span>
        <el-button
          v-if="store.connection === 'error'"
          size="small"
          type="primary"
          plain
          @click="store.connect()"
        >
          重新连接
        </el-button>
      </div>
      <el-button class="pointer-events-auto" size="small" @click="mapRef?.fit()">
        适应视图
      </el-button>
    </div>
  </div>
</template>

<script setup lang="ts">
import { useSingleMonitorStore, MAX_MONITOR_DEVICES } from '@/stores/singleMonitor'
import type { MonitoredDevice } from '@/stores/singleMonitor'
import SingleMap from './components/SingleMap.vue'

const store = useSingleMonitorStore()
const mapRef = ref<InstanceType<typeof SingleMap> | null>(null)

const selected = computed({
  get: () => store.selectedIds,
  set: (ids: number[]) => store.setSelected(ids)
})

const statusText = computed(() => {
  switch (store.connection) {
    case 'open':
      return '实时推送中'
    case 'connecting':
      return '连接中'
    case 'error':
      return store.lastError || '连接中断'
    default:
      return '未连接'
  }
})

const statusColor = computed(() => {
  switch (store.connection) {
    case 'open':
      return '#67c23a'
    case 'connecting':
      return '#e6a23c'
    case 'error':
      return '#f56c6c'
    default:
      return '#909399'
  }
})

const speedText = (device: MonitoredDevice) =>
  device.speed != null ? `${Number(device.speed).toFixed(1)} km/h` : '-'

const locationText = (device: MonitoredDevice) =>
  device.hasLocation && device.lng != null && device.lat != null
    ? `${Number(device.lng).toFixed(6)}, ${Number(device.lat).toFixed(6)}`
    : '暂无位置'

const focus = (deviceId: number) => mapRef.value?.focus(deviceId)

onMounted(async () => {
  await store.preloadIcons()
  await store.loadCandidates()
  // 从其他页面返回时保留上次的设备选择，并恢复推送连接
  if (store.selectedIds.length) await store.connect()
})

onUnmounted(() => store.dispose())
</script>
