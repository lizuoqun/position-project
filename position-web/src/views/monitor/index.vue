<template>
  <div class="monitor">
    <div ref="mapEl" class="map"></div>

    <!-- 地图左上角浮层说明 -->
    <div class="monitor-tip">
      <div class="tip-title">
        <el-icon><Location /></el-icon>
        <span>实时监控</span>
      </div>
      <p>设备位置将在此实时刷新，接入 MQTT 上报与 SSE 推送后生效</p>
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

<style scoped>
.monitor {
  position: relative;
  flex: 1;
  min-height: 0;
  width: 100%;
}
.map {
  position: absolute;
  inset: 0;
}
.monitor-tip {
  position: absolute;
  z-index: 500;
  top: 16px;
  left: 56px;
  max-width: 300px;
  padding: 12px 16px;
  border-radius: 10px;
  background: rgba(255, 255, 255, 0.92);
  box-shadow: 0 6px 20px rgba(15, 23, 42, 0.14);
  backdrop-filter: blur(6px);
  pointer-events: none;
}
.tip-title {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 14px;
  font-weight: 600;
  color: #0f172a;
}
.tip-title .el-icon {
  color: #2563eb;
}
.monitor-tip p {
  margin: 6px 0 0;
  font-size: 12px;
  line-height: 1.6;
  color: #64748b;
}
</style>
