<template>
  <div class="monitor">
    <div ref="mapEl" class="map"></div>
  </div>
</template>

<script setup lang="ts">
// ref / onMounted / onUnmounted 由 unplugin-auto-import 自动导入
import type { Map as LeafletMap } from 'leaflet'
import { createMap } from '@/utils/leafletTdt'

const mapEl = ref<HTMLElement | null>(null)
let map: LeafletMap | null = null
let eventSource: EventSource | null = null

onMounted(() => {
  if (!mapEl.value) return
  map = createMap(mapEl.value)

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
})
</script>

<style scoped>
.monitor,
.map {
  width: 100%;
  height: 100%;
}
</style>
