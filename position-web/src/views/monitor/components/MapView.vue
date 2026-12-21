<template>
  <div ref="mapEl" class="absolute inset-0"></div>
</template>

<script setup lang="ts">
import L from 'leaflet'
import { MarkerClusterGroup } from 'leaflet.markercluster'
import type { MarkerClusterGroupOptions } from 'leaflet.markercluster'
import 'leaflet.markercluster/dist/MarkerCluster.Default.css'
import type { Map as LeafletMap, Marker } from 'leaflet'
import { ElMessage } from 'element-plus'
import { useMonitorStore } from '@/stores/monitor'
import { createMap } from '@/utils/leafletTdt'
import type { DeviceMapPoint, FencePoint, Geofence } from '@/types'

const STATUS_VALUES = [1, 0, 2, 3]
const ALERT_TYPE_LABELS: Record<number, string> = {
  1: '进入告警',
  2: '离开告警',
  3: '进出都告警'
}

const store = useMonitorStore()

const mapEl = ref<HTMLElement | null>(null)
let map: LeafletMap | null = null
const markers = new Map<number, Marker>()
const markerStatus = new Map<number, number>()
const clusterGroups: Partial<Record<number, MarkerClusterGroup>> = {}
let fenceLayer: L.LayerGroup | null = null
let fitted = false

const esc = (value: unknown) =>
  String(value ?? '').replace(
    /[&<>"']/g,
    char =>
      ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' })[char] as string
  )

const MARKER_SIZE = 32

const makeIcon = (status: number) => {
  const uri = store.iconUri(status)
  return L.divIcon({
    className: 'device-map-marker',
    html: `<img src="${uri}" style="width:${MARKER_SIZE}px;height:${MARKER_SIZE}px;display:block"/>`,
    iconSize: [MARKER_SIZE, MARKER_SIZE],
    iconAnchor: [MARKER_SIZE / 2, MARKER_SIZE],
    popupAnchor: [0, -MARKER_SIZE]
  })
}

const popupHtml = (point: DeviceMapPoint) => {
  const info = store.statusMeta(point.status)
  const row = (label: string, value: string) =>
    `<tr><td style="padding:3px 8px 3px 0;color:#94a3b8;white-space:nowrap">${label}</td><td style="color:#334155;word-break:break-all">${value}</td></tr>`
  const location = point.hasLocation
    ? `${Number(point.lastLng).toFixed(6)}, ${Number(point.lastLat).toFixed(6)}`
    : '-'
  return `<div style="min-width:230px;font-family:inherit">
    <div style="display:flex;align-items:center;gap:8px;margin-bottom:8px;padding-bottom:8px;border-bottom:1px solid #eef2f7">
      <img src="${store.iconUri(point.status)}" style="width:22px;height:22px"/>
      <strong style="font-size:14px;color:#1e293b">${esc(point.deviceName || point.deviceNo)}</strong>
      <span style="margin-left:auto;font-size:12px;color:${info.color}">${info.label}</span>
    </div>
    <table style="width:100%;font-size:12px;border-collapse:collapse">
      ${row('设备编号', esc(point.deviceNo))}
      ${row('所属分组', esc(point.groupName || '-'))}
      ${row('所属用户', esc(point.ownerName || '-'))}
      ${row('经纬度', location)}
      ${row('最后上报', esc(point.lastReportTime || '-'))}
    </table>
  </div>`
}

const fencePopupHtml = (fence: Geofence) => {
  const row = (label: string, value: string) =>
    `<tr><td style="padding:3px 8px 3px 0;color:#94a3b8;white-space:nowrap">${label}</td><td style="color:#334155;word-break:break-all">${value}</td></tr>`
  const enabled = fence.status === 1
  const shape = fence.fenceType === 1 ? '圆形' : '多边形'
  let area = '-'
  if (fence.fenceType === 1 && fence.radius != null) {
    area = `半径 ${fence.radius} 米`
  } else if (fence.fenceType === 2 && fence.points) {
    try {
      const points = JSON.parse(fence.points) as FencePoint[]
      area = `${points.length} 个顶点`
    } catch {
      area = '顶点数据异常'
    }
  }
  return `<div style="min-width:220px;font-family:inherit">
    <div style="display:flex;align-items:center;gap:8px;margin-bottom:8px;padding-bottom:8px;border-bottom:1px solid #eef2f7">
      <strong style="font-size:14px;color:#1e293b">${esc(fence.fenceName)}</strong>
      <span style="margin-left:auto;font-size:12px;color:${enabled ? '#67c23a' : '#909399'}">${enabled ? '启用' : '停用'}</span>
    </div>
    <table style="width:100%;font-size:12px;border-collapse:collapse">
      ${row('围栏类型', shape)}
      ${row('范围', area)}
      ${row('告警方式', ALERT_TYPE_LABELS[fence.alertType] ?? '-')}
      ${row('所属用户', esc(fence.userName || '-'))}
      ${fence.remark ? row('备注', esc(fence.remark)) : ''}
    </table>
  </div>`
}

const renderFences = () => {
  if (!map || !fenceLayer) return
  fenceLayer.clearLayers()
  for (const fence of store.fences) {
    const enabled = fence.status === 1
    // 使用围栏自身颜色，停用时统一显示为灰色
    const baseColor = fence.color || '#409EFF'
    const style: L.PathOptions = {
      color: enabled ? baseColor : '#94a3b8',
      weight: 2,
      fillColor: enabled ? baseColor : '#cbd5e1',
      fillOpacity: 0.15
    }
    let layer: L.Layer | null = null
    if (
      fence.fenceType === 1 &&
      fence.centerLng != null &&
      fence.centerLat != null &&
      fence.radius != null
    ) {
      layer = L.circle([Number(fence.centerLat), Number(fence.centerLng)], {
        ...style,
        radius: fence.radius
      })
    } else if (fence.fenceType === 2 && fence.points) {
      try {
        const points = JSON.parse(fence.points) as FencePoint[]
        const latlngs = points
          .filter(p => p.lng != null && p.lat != null)
          .map(p => [Number(p.lat), Number(p.lng)] as L.LatLngTuple)
        if (latlngs.length >= 3) layer = L.polygon(latlngs, style)
      } catch {
        // 顶点数据异常则跳过该围栏
      }
    }
    if (layer && 'bindPopup' in layer) {
      ;(layer as L.Path).bindPopup(fencePopupHtml(fence))
      fenceLayer.addLayer(layer)
    }
  }
  syncFenceLayer()
}

const syncFenceLayer = () => {
  if (!map || !fenceLayer) return
  if (store.fenceVisible && !map.hasLayer(fenceLayer)) {
    map.addLayer(fenceLayer)
  } else if (!store.fenceVisible && map.hasLayer(fenceLayer)) {
    map.removeLayer(fenceLayer)
  }
}

const renderMarkers = () => {
  if (!map) return
  const visible = store.filteredPoints.filter(p => p.hasLocation)
  const ids = new Set(visible.map(p => p.id))

  for (const [id, marker] of markers) {
    if (!ids.has(id)) {
      clusterGroups[markerStatus.get(id) ?? -1]?.removeLayer(marker)
      markers.delete(id)
      markerStatus.delete(id)
    }
  }

  for (const point of visible) {
    const position: L.LatLngTuple = [Number(point.lastLat), Number(point.lastLng)]
    const existing = markers.get(point.id)
    if (existing) {
      existing.setLatLng(position)
      existing.setIcon(makeIcon(point.status))
      existing.setPopupContent(popupHtml(point))
      if (markerStatus.get(point.id) !== point.status) {
        clusterGroups[markerStatus.get(point.id) ?? -1]?.removeLayer(existing)
        clusterGroups[point.status]?.addLayer(existing)
        markerStatus.set(point.id, point.status)
      }
    } else {
      const marker = L.marker(position, {
        icon: makeIcon(point.status),
        title: point.deviceName || point.deviceNo
      }).bindPopup(popupHtml(point))
      clusterGroups[point.status]?.addLayer(marker)
      markers.set(point.id, marker)
      markerStatus.set(point.id, point.status)
    }
  }
}

const fitAll = () => {
  if (!map) return
  const located = store.points.filter(p => p.hasLocation)
  if (located.length === 0) {
    ElMessage.info('暂无具备位置信息的设备')
    return
  }
  if (located.length === 1) {
    const point = located[0]
    map.setView([Number(point.lastLat), Number(point.lastLng)], 14)
    return
  }
  const bounds = L.latLngBounds(
    located.map(p => [Number(p.lastLat), Number(p.lastLng)] as L.LatLngTuple)
  )
  map.fitBounds(bounds, { padding: [60, 60], maxZoom: 14 })
}

const focusDevice = (point: DeviceMapPoint) => {
  if (!map) return
  if (!point.hasLocation) {
    ElMessage.warning('该设备暂无位置数据')
    return
  }
  map.setView([Number(point.lastLat), Number(point.lastLng)], 15)
  markers.get(point.id)?.openPopup()
}

watch(
  () => store.keyword,
  () => renderMarkers()
)
watch(
  () => store.points,
  () => {
    renderMarkers()
    if (!fitted) {
      fitted = true
      fitAll()
    }
  }
)
watch(
  () => store.fences,
  () => renderFences()
)
watch(
  () => store.fenceVisible,
  () => syncFenceLayer()
)
watch(
  () => ({ ...store.statusVisible }),
  visible => {
    if (!map) return
    for (const status of STATUS_VALUES) {
      const group = clusterGroups[status]
      if (!group) continue
      if (visible[status] && !map.hasLayer(group)) {
        map.addLayer(group)
      } else if (!visible[status] && map.hasLayer(group)) {
        map.removeLayer(group)
      }
    }
  }
)

onMounted(() => {
  if (!mapEl.value) return
  map = createMap(mapEl.value, { zoomControl: false })
  const clusterOptions: MarkerClusterGroupOptions = {
    showCoverageOnHover: false,
    maxClusterRadius: 60,
    spiderfyOnMaxZoom: true
  }
  for (const status of STATUS_VALUES) {
    const group = new MarkerClusterGroup(clusterOptions)
    clusterGroups[status] = group
    if (store.statusVisible[status]) map.addLayer(group)
  }
  fenceLayer = L.layerGroup().addTo(map)
  renderFences()
  requestAnimationFrame(() => map?.invalidateSize())
})

onUnmounted(() => {
  markers.forEach(marker => marker.remove())
  markers.clear()
  markerStatus.clear()
  fenceLayer?.clearLayers()
  fenceLayer = null
  map?.remove()
  map = null
})

defineExpose({ fitAll, focusDevice })
</script>
