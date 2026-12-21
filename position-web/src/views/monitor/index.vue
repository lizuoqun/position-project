<template>
  <div class="relative min-h-0 w-full flex-1 overflow-hidden bg-[#eef3f8]">
    <MapView ref="mapRef" />
    <DeviceListPanel @focus="mapRef?.focusDevice($event)" />
    <div class="pointer-events-none absolute right-4 top-4 z-[1000] flex flex-col items-end gap-3">
      <MonitorTopBar @fit="mapRef?.fitAll()" />
      <StatusLegend />
    </div>
  </div>
</template>

<script setup lang="ts">
import { useMonitorStore } from '@/stores/monitor'
import DeviceListPanel from './components/DeviceListPanel.vue'
import MapView from './components/MapView.vue'
import MonitorTopBar from './components/MonitorTopBar.vue'
import StatusLegend from './components/StatusLegend.vue'

const store = useMonitorStore()
const mapRef = ref<InstanceType<typeof MapView> | null>(null)

onMounted(async () => {
  await store.preloadIcons()
  await Promise.all([store.loadPoints(), store.loadFences()])
  store.startAutoRefresh()
})

onUnmounted(() => store.dispose())
</script>
