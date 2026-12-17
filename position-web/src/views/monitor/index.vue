<template>
  <div class="relative min-h-0 w-full flex-1">
    <div ref="mapEl" class="absolute inset-0"></div>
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
