<template>
  <aside
    class="absolute bottom-4 left-4 top-4 z-[1000] flex w-[450px] flex-col overflow-hidden rounded-xl border border-white/80 bg-white/95 shadow-[0_8px_30px_rgba(15,46,80,0.16)] backdrop-blur"
  >
    <div class="flex items-center justify-between border-b border-[#eef2f7] px-4 py-3">
      <div class="flex items-center gap-2">
        <span class="text-sm font-semibold text-[#1e293b]">设备列表</span>
        <span class="text-sm text-[#94a3b8]">{{ points.length }}</span>
      </div>
      <span class="text-[11px] text-[#94a3b8]">
        {{ lastUpdated ? `更新于 ${lastUpdated}` : '加载中' }}
      </span>
    </div>

    <div class="px-3 py-3">
      <el-input
        v-model="keyword"
        clearable
        placeholder="搜索设备名称 / 编号 / 分组"
        :prefix-icon="Search"
      />
    </div>

    <div class="min-h-0 flex-1">
      <el-scrollbar height="100%">
        <div
          v-if="!loading && filteredPoints.length === 0"
          class="px-4 py-12 text-center text-xs text-[#94a3b8]"
        >
          暂无匹配设备
        </div>
        <button
          v-for="p in filteredPoints"
          :key="p.id"
          class="flex w-full items-center gap-3 border-b border-[#f1f5f9] px-4 py-3 text-left transition hover:bg-[#f8fafc]"
          @click="emit('focus', p)"
        >
          <img :src="iconUri(p.status)" class="h-8 w-8 shrink-0" alt="" />
          <div class="min-w-0 flex-1">
            <p class="truncate font-medium text-[#1e293b]">
              {{ p.deviceName || p.deviceNo }}
            </p>
            <p class="mt-0.5 truncate text-[#94a3b8]">
              {{ p.deviceNo }} ·
              {{
                p.hasLocation
                  ? `${Number(p.lastLng).toFixed(4)}, ${Number(p.lastLat).toFixed(4)}`
                  : '暂无位置'
              }}
            </p>
          </div>
          <div class="shrink-0 text-right">
            <p class="text-[14px]" :style="{ color: statusMeta(p.status).color }">
              {{ statusMeta(p.status).label }}
            </p>
            <p class="mt-0.5 text-[14px] text-[#94a3b8]">{{ shortTime(p.lastReportTime) }}</p>
          </div>
        </button>
      </el-scrollbar>
    </div>
  </aside>
</template>

<script setup lang="ts">
import { Search } from '@element-plus/icons-vue'
import { useMonitorStore } from '@/stores/monitor'
import type { DeviceMapPoint } from '@/types'

const emit = defineEmits<{ focus: [point: DeviceMapPoint] }>()
const store = useMonitorStore()
const { keyword, loading, lastUpdated, filteredPoints, points } =
  storeToRefs(store)
const { iconUri, statusMeta, shortTime } = store
</script>
