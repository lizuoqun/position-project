<template>
  <div ref="mapEl" class="absolute inset-0"></div>
</template>

<script setup lang="ts">
import L from 'leaflet'
import type { Map as LeafletMap, Marker } from 'leaflet'
import { ElMessage } from 'element-plus'
import { useSingleMonitorStore } from '@/stores/singleMonitor'
import { createMap } from '@/utils/leafletTdt'
import type { MonitoredDevice } from '@/stores/singleMonitor'

const store = useSingleMonitorStore()

const MARKER_SIZE = 32

const mapEl = ref<HTMLElement | null>(null)
let map: LeafletMap | null = null
const markers = new Map<number, Marker>()
const markerStatus = new Map<number, number>()

const esc = (value: unknown) =>
  String(value ?? '').replace(
    /[&<>"']/g,
    char =>
      ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' })[char] as string
  )

const makeIcon = (status: number) => {
  const uri = store.iconUri(status)
  return L.divIcon({
    className: 'single-device-marker',
    html: `<img src="${uri}" style="width:${MARKER_SIZE}px;height:${MARKER_SIZE}px;display:block"/>`,
    iconSize: [MARKER_SIZE, MARKER_SIZE],
    iconAnchor: [MARKER_SIZE / 2, MARKER_SIZE],
    popupAnchor: [0, -MARKER_SIZE]
  })
}

const popupHtml = (device: MonitoredDevice) => {
  const info = store.statusMeta(store.displayStatus(device))
  const row = (label: string, value: string) =>
    `<tr><td style="padding:3px 8px 3px 0;color:#94a3b8;white-space:nowrap">${label}</td><td style="color:#334155;word-break:break-all">${value}</td></tr>`
  const location =
    device.hasLocation && device.lng != null && device.lat != null
      ? `${Number(device.lng).toFixed(6)}, ${Number(device.lat).toFixed(6)}`
      : '-'
  const speed = device.speed != null ? `${Number(device.speed).toFixed(1)} km/h` : '-'
  const battery = device.battery != null ? `${device.battery}%` : '-'
  const reportTime = device.ts ? store.formatTime(device.ts) : '-'
  return `<div style="min-width:230px;font-family:inherit">
    <div style="display:flex;align-items:center;gap:8px;margin-bottom:8px;padding-bottom:8px;border-bottom:1px solid #eef2f7">
      <img src="${store.iconUri(store.displayStatus(device))}" style="width:22px;height:22px"/>
      <strong style="font-size:14px;color:#1e293b">${esc(device.deviceName || device.deviceNo)}</strong>
      <span style="margin-left:auto;font-size:12px;color:${info.color}">${info.label}</span>
    </div>
    <table style="width:100%;font-size:12px;border-collapse:collapse">
      ${row('设备编号', esc(device.deviceNo))}
      ${row('所属分组', esc(device.groupName || '-'))}
      ${row('经纬度', location)}
      ${row('速度', speed)}
      ${row('电量', battery)}
      ${row('最后上报', reportTime)}
    </table>
  </div>`
}

const renderMarkers = () => {
  if (!map) return
  const located = store.devices.filter(device => device.hasLocation)
  const visibleIds = new Set(located.map(device => device.id))

  for (const [id, marker] of markers) {
    if (!visibleIds.has(id)) {
      marker.remove()
      markers.delete(id)
      markerStatus.delete(id)
    }
  }

  for (const device of located) {
    const position: L.LatLngTuple = [Number(device.lat), Number(device.lng)]
    const status = store.displayStatus(device)
    const existing = markers.get(device.id)
    if (existing) {
      existing.setLatLng(position)
      existing.setPopupContent(popupHtml(device))
      if (markerStatus.get(device.id) !== status) {
        existing.setIcon(makeIcon(status))
        markerStatus.set(device.id, status)
      }
    } else {
      const marker = L.marker(position, {
        icon: makeIcon(status),
        title: device.deviceName || device.deviceNo
      })
        .bindPopup(popupHtml(device))
        .addTo(map)
      markers.set(device.id, marker)
      markerStatus.set(device.id, status)
    }
  }
}

const fit = () => {
  if (!map) return
  const located = store.devices.filter(
    device => device.hasLocation && device.lng != null && device.lat != null
  )
  if (!located.length) {
    ElMessage.info('所选设备暂无位置数据')
    return
  }
  if (located.length === 1) {
    map.setView([Number(located[0].lat), Number(located[0].lng)], 15)
    return
  }
  const bounds = L.latLngBounds(
    located.map(device => [Number(device.lat), Number(device.lng)] as L.LatLngTuple)
  )
  const narrow = window.innerWidth < 900
  map.fitBounds(bounds, {
    paddingTopLeft: narrow ? [40, 40] : [400, 60],
    paddingBottomRight: [60, 60],
    maxZoom: 15
  })
}

/** 位置变化后自动适应：所有设备都已在当前视口内则保持不动，避免每次推送都抖动地图 */
const autoFit = () => {
  if (!map) return
  const located = store.devices.filter(
    device => device.hasLocation && device.lng != null && device.lat != null
  )
  if (!located.length) return
  const current = map.getBounds()
  const allVisible = located.every(device =>
    current.contains([Number(device.lat), Number(device.lng)] as L.LatLngTuple)
  )
  if (allVisible) return
  fit()
}

/** 当前所有有位置设备的经纬度快照，用于判断位置是否真的发生变化 */
const positionSignature = () =>
  store.devices
    .filter(device => device.hasLocation && device.lng != null && device.lat != null)
    .map(device => `${device.id}:${device.lng},${device.lat}`)
    .join('|')

const focus = (deviceId: number) => {
  if (!map) return
  const device = store.deviceMap[deviceId]
  if (!device?.hasLocation || device.lng == null || device.lat == null) {
    ElMessage.warning('该设备暂无位置数据')
    return
  }
  map.setView([Number(device.lat), Number(device.lng)], Math.max(map.getZoom(), 15))
  markers.get(deviceId)?.openPopup()
}

let lastSignature = ''

watch(
  () => store.devices,
  () => {
    renderMarkers()
    // 仅位置真正变化时才自动适应视口，速度/电量/在线状态等更新只刷新标记与弹窗
    const signature = positionSignature()
    if (signature === lastSignature) return
    lastSignature = signature
    autoFit()
  },
  { deep: true }
)

onMounted(() => {
  if (!mapEl.value) return
  map = createMap(mapEl.value, { zoomControl: false })
  L.control.zoom({ position: 'bottomright' }).addTo(map)
  requestAnimationFrame(() => map?.invalidateSize())
})

onUnmounted(() => {
  markers.forEach(marker => marker.remove())
  markers.clear()
  markerStatus.clear()
  map?.remove()
  map = null
})

defineExpose({ fit, focus })
</script>
