<template>
  <div class="relative min-h-0 w-full flex-1">
    <div ref="mapEl" class="absolute inset-0"></div>

    <!-- 地图左上角浮层说明 -->
    <div
      class="pointer-events-none absolute top-4 left-14 z-[500] max-w-[300px] rounded-[10px] bg-[rgba(255,255,255,0.92)] px-4 py-3 shadow-[0_6px_20px_rgba(15,23,42,0.14)] backdrop-blur-[6px]"
    >
      <div class="flex items-center gap-1.5 text-sm font-semibold text-[#0f172a]">
        <el-icon class="text-[#2563eb]!"><Location /></el-icon>
        <span>实时监控</span>
      </div>
      <p class="mt-1.5 text-xs leading-[1.6] text-[#64748b]">
        设备位置将在此实时刷新，接入 MQTT 上报与 SSE 推送后生效
      </p>
    </div>
  </div>
</template>

<script setup lang="ts">
import type { Map as LeafletMap } from 'leaflet'
import { createMap } from '@/utils/leafletTdt'

const mapEl = ref<HTMLElement | null>(null)
let map: LeafletMap | null = null
let eventSource: EventSource | null = null

onMounted(() => {
  if (!mapEl.value) return
  map = createMap(mapEl.value)
  // 布局切换/折叠侧边栏后重新计算地图尺寸
  requestAnimationFrame(() => map?.invalidateSize())

  // SSE 实时位置推送（占位：与后端 /sse/position 对接）
  // eventSource = new EventSource('/api/sse/position')
  // eventSource.addEventListener('position', (e: MessageEvent) => {
  //   const data = JSON.parse(e.data)
  //   // 更新设备点位 marker
  // })
  // eventSource.addEventListener('kickout', () => {
  //   // 被顶下线：清 token 并跳转登录
  // })
})

onUnmounted(() => {
  eventSource?.close()
  map?.remove()
  map = null
})
</script>
