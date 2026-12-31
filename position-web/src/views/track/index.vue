<template>
  <div class="relative h-full min-h-0 w-full flex-1 overflow-hidden bg-[#eef3f8]">
    <div ref="mapEl" class="absolute inset-0"></div>

    <!-- 左侧查询面板 -->
    <aside
      class="absolute bottom-4 left-4 top-4 z-[1000] flex w-[380px] max-w-[calc(100vw-2rem)] flex-col overflow-hidden rounded-xl border border-white/80 bg-white/95 shadow-[0_8px_30px_rgba(15,46,80,0.16)] backdrop-blur"
    >
      <TrackQueryForm
        :class="showPointList ? 'shrink' : 'flex-1'"
        :loading="loading"
        :queried="queried"
        :points="points"
        @query="queryTrack"
        @reset="resetTrack"
      />
      <TrackPointList
        v-if="showPointList"
        ref="pointListRef"
        :points="points"
        :active-index="activeIndex"
        @select="handlePointSelect"
      />
    </aside>

    <!-- 右上角图例与工具 -->
    <TrackMapToolbar :can-fit="points.length > 0" @fit="fitTrack" />

    <!-- 底部回放控制条（大屏时避开左侧面板，右侧留出缩放控件） -->
    <div
      v-if="canPlayback"
      class="absolute bottom-4 left-[412px] right-16 z-[1000] max-[999px]:left-4"
    >
      <TrackPlaybackBar
        class="mx-auto max-w-[760px]"
        :progress="progressPercent"
        :playing="playing"
        :finished="finished"
        :speed-rate="speedRate"
        :speed-options="PLAY_SPEED_RATES"
        :current-time="currentTime"
        :current-index="currentIndex"
        :total="points.length"
        @toggle="togglePlay"
        @seek="seekTo"
        @speed-change="changeSpeedRate"
      />
    </div>
  </div>
</template>

<script setup lang="ts">
import { ElMessage } from 'element-plus'
import L from 'leaflet'
import type { LayerGroup, Map as LeafletMap } from 'leaflet'
import { createMap } from '@/utils/leafletTdt'
import { createTrackPlayer } from '@/utils/trackPlayer'
import type { TrackPlayerInstance } from '@/utils/trackPlayer'
import { deviceApi } from '@/api'
import type { DeviceTrackPoint } from '@/types'
import TrackMapToolbar from './components/TrackMapToolbar.vue'
import TrackPlaybackBar from './components/TrackPlaybackBar.vue'
import TrackPointList from './components/TrackPointList.vue'
import TrackQueryForm from './components/TrackQueryForm.vue'

// ---------- 地图 ----------
const mapEl = ref<HTMLElement | null>(null)
let map: LeafletMap | null = null
let trackLayer: LayerGroup | null = null
let activeMarker: L.Marker | null = null

const startIcon = L.divIcon({
  className: '',
  html: '<div style="width:26px;height:26px;border-radius:50%;background:#67c23a;border:2px solid #fff;box-shadow:0 2px 6px rgba(15,23,42,.3);color:#fff;font-size:12px;font-weight:600;display:flex;align-items:center;justify-content:center">起</div>',
  iconSize: [26, 26],
  iconAnchor: [13, 13],
  popupAnchor: [0, -14]
})

const endIcon = L.divIcon({
  className: '',
  html: '<div style="width:26px;height:26px;border-radius:50%;background:#f56c6c;border:2px solid #fff;box-shadow:0 2px 6px rgba(15,23,42,.3);color:#fff;font-size:12px;font-weight:600;display:flex;align-items:center;justify-content:center">终</div>',
  iconSize: [26, 26],
  iconAnchor: [13, 13],
  popupAnchor: [0, -14]
})

// 点击列表项后高亮的轨迹点
const activeIcon = L.divIcon({
  className: '',
  html: '<div style="width:14px;height:14px;border-radius:50%;background:#409EFF;border:3px solid #fff;box-shadow:0 0 0 3px rgba(64,158,255,.35),0 2px 6px rgba(15,23,42,.3)"></div>',
  iconSize: [14, 14],
  iconAnchor: [7, 7],
  popupAnchor: [0, -10]
})

// 回放过程中沿轨迹移动的设备点
const playbackIcon = L.divIcon({
  className: '',
  html: '<div class="track-playback-marker"><span class="track-playback-marker__ring"></span><span class="track-playback-marker__dot"></span></div>',
  iconSize: [24, 24],
  iconAnchor: [12, 12]
})

const esc = (value: unknown) =>
  String(value ?? '').replace(
    /[&<>"']/g,
    char =>
      ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' })[char] as string
  )

const pointPopupHtml = (label: string, point: DeviceTrackPoint) => {
  const row = (name: string, value: string) =>
    `<tr><td style="padding:3px 8px 3px 0;color:#94a3b8;white-space:nowrap">${name}</td><td style="color:#334155;word-break:break-all">${value}</td></tr>`
  const speed = point.speed != null ? `${Number(point.speed).toFixed(1)} km/h` : '-'
  const direction = point.direction != null ? `${point.direction}°` : '-'
  const altitude = point.altitude != null ? `${Number(point.altitude).toFixed(1)} m` : '-'
  const battery = point.battery != null ? `${point.battery}%` : '-'
  return `<div style="min-width:190px;font-family:inherit">
    <div style="font-weight:600;font-size:13px;color:#1e293b;margin-bottom:6px;padding-bottom:6px;border-bottom:1px solid #eef2f7">${label}</div>
    <table style="width:100%;font-size:12px;border-collapse:collapse">
      ${row('时间', esc(point.ts))}
      ${row('经纬度', `${Number(point.lng).toFixed(6)}, ${Number(point.lat).toFixed(6)}`)}
      ${row('速度', speed)}
      ${row('方向', direction)}
      ${row('海拔', altitude)}
      ${row('电量', battery)}
    </table>
  </div>`
}

// ---------- 查询状态 ----------
const loading = ref(false)
const queried = ref(false)
const points = ref<DeviceTrackPoint[]>([])
const activeIndex = ref<number | null>(null)
const pointListRef = ref<InstanceType<typeof TrackPointList> | null>(null)
const showPointList = computed(() => queried.value && points.value.length > 0)

// ---------- 回放状态（TrackPlayer 实例不参与响应式代理） ----------
/** 1.0x 对应的回放速度（km/h），插件按距离/速度推算播放时长 */
const BASE_SPEED = 300
const PLAY_SPEED_RATES = [0.5, 1, 1.5, 2, 3]
const player = shallowRef<TrackPlayerInstance | null>(null)
const playing = ref(false)
const finished = ref(false)
const speedRate = ref(1)
const speed = computed(() => BASE_SPEED * speedRate.value)
const progressPercent = ref(0)
const currentIndex = ref(0)
const canPlayback = computed(() => queried.value && points.value.length >= 2)
const currentTime = computed(() => points.value[currentIndex.value]?.ts ?? '-')

const removeActiveMarker = () => {
  activeMarker?.remove()
  activeMarker = null
}

const pointLabel = (originIndex: number) => {
  if (originIndex === 0) return '起点'
  if (originIndex === points.value.length - 1) return '终点'
  return `轨迹点 #${originIndex + 1}`
}

// 列表项点击：高亮并在地图上弹出详情
const handlePointSelect = (originIndex: number) => {
  activeIndex.value = originIndex
  const target = map
  const point = points.value[originIndex]
  if (!target || !trackLayer || !point) return
  removeActiveMarker()
  const latlng: L.LatLngTuple = [Number(point.lat), Number(point.lng)]
  target.setView(latlng, Math.max(target.getZoom(), 16), { animate: true })
  activeMarker = L.marker(latlng, { icon: activeIcon, zIndexOffset: 800 })
    .bindPopup(pointPopupHtml(pointLabel(originIndex), point))
    .addTo(trackLayer)
  activeMarker.openPopup()
}

// 地图上点击起终点标记时，同步高亮并滚动列表到对应行
const selectPointFromMap = (originIndex: number) => {
  activeIndex.value = originIndex
  pointListRef.value?.scrollToPoint(originIndex)
}

// ---------- 回放控制 ----------
const disposePlayer = () => {
  if (player.value) {
    player.value.remove()
    player.value = null
  }
  playing.value = false
  finished.value = false
  progressPercent.value = 0
  currentIndex.value = 0
}

const createPlayer = (latlngs: L.LatLngTuple[]) => {
  if (!map) return
  const instance = createTrackPlayer(latlngs, {
    speed: speed.value,
    weight: 5,
    markerIcon: playbackIcon,
    markerRotation: false,
    panTo: false,
    passedLineColor: '#2563eb',
    notPassedLineColor: '#93c5fd'
  })
  instance.addTo(map)
  instance.on('start', () => {
    playing.value = true
    finished.value = false
  })
  instance.on('pause', () => {
    playing.value = false
  })
  instance.on('finished', () => {
    playing.value = false
    finished.value = true
    progressPercent.value = 100
  })
  instance.on('progress', (progress, _latlng, trackIndex) => {
    progressPercent.value = Math.round(progress * 1000) / 10
    currentIndex.value = trackIndex
    activeIndex.value = trackIndex
  })
  instance.notPassedLine?.bindTooltip(`轨迹 · ${latlngs.length} 个点`, { sticky: true })
  player.value = instance
}

const togglePlay = () => {
  const instance = player.value
  if (!instance) return
  if (playing.value) instance.pause()
  else instance.start()
}

const seekTo = (progress: number) => {
  const instance = player.value
  if (!instance) return
  progressPercent.value = progress
  if (progress < 100) finished.value = false
  instance.setProgress(progress / 100)
  // setProgress 在播放结束状态下会自动续播，这里保持「暂停时拖动仍是暂停」的语义
  if (!playing.value) instance.pause()
}

const changeSpeedRate = (rate: number) => {
  speedRate.value = rate
  player.value?.setSpeed(BASE_SPEED * rate)
}

// ---------- 地图绘制 ----------
const clearTrack = () => {
  removeActiveMarker()
  disposePlayer()
  trackLayer?.clearLayers()
}

const fitTrack = () => {
  if (!map || !points.value.length) return
  const latlngs = points.value.map(p => [Number(p.lat), Number(p.lng)] as L.LatLngTuple)
  if (latlngs.length === 1) {
    map.setView(latlngs[0], 16)
    return
  }
  const bounds = L.latLngBounds(latlngs)
  const narrow = window.innerWidth < 900
  map.fitBounds(bounds, {
    paddingTopLeft: narrow ? [40, 40] : [410, 60],
    paddingBottomRight: [50, 50],
    maxZoom: 16
  })
}

const renderTrack = () => {
  clearTrack()
  if (!map || !trackLayer) return
  const list = points.value
  if (!list.length) return
  const latlngs = list.map(p => [Number(p.lat), Number(p.lng)] as L.LatLngTuple)

  if (latlngs.length >= 2) {
    // 轨迹线与回放点交给 TrackPlayer 绘制：已走过 / 未走过双色区分，并支持进度回放
    createPlayer(latlngs)
  }

  const first = list[0]
  const last = list[list.length - 1]
  L.marker(latlngs[0], { icon: startIcon, title: '起点', zIndexOffset: 500 })
    .bindPopup(pointPopupHtml('起点', first))
    .on('click', () => selectPointFromMap(0))
    .addTo(trackLayer)
  if (list.length > 1) {
    L.marker(latlngs[latlngs.length - 1], { icon: endIcon, title: '终点', zIndexOffset: 500 })
      .bindPopup(pointPopupHtml('终点', last))
      .on('click', () => selectPointFromMap(list.length - 1))
      .addTo(trackLayer)
  }

  fitTrack()
}

// ---------- 查询与重置 ----------
const queryTrack = async (params: {
  deviceId: number
  startTime: string
  endTime: string
  denoise: boolean
  simplify: boolean
}) => {
  loading.value = true
  try {
    const data = await deviceApi.track(params.deviceId, {
      startTime: params.startTime,
      endTime: params.endTime,
      denoise: params.denoise,
      simplify: params.simplify
    })
    points.value = data || []
    queried.value = true
    activeIndex.value = null
    renderTrack()
    await nextTick()
    if (points.value.length) {
      ElMessage.success(`已加载 ${points.value.length} 个轨迹点`)
    } else {
      ElMessage.info('该时间段内暂无轨迹数据')
    }
  } catch {
    // 拦截器已提示
  } finally {
    loading.value = false
  }
}

const resetTrack = () => {
  points.value = []
  queried.value = false
  activeIndex.value = null
  clearTrack()
}

onMounted(() => {
  if (mapEl.value) {
    map = createMap(mapEl.value, { zoomControl: false })
    L.control.zoom({ position: 'bottomright' }).addTo(map)
    trackLayer = L.layerGroup().addTo(map)
    requestAnimationFrame(() => map?.invalidateSize())
  }
})

onUnmounted(() => {
  clearTrack()
  trackLayer = null
  map?.remove()
  map = null
})
</script>

<style>
/* 回放移动点（由 divIcon 注入到地图容器内，需用非 scoped 样式） */
.track-playback-marker {
  position: relative;
  width: 24px;
  height: 24px;
}

.track-playback-marker__ring {
  position: absolute;
  inset: 0;
  border-radius: 50%;
  background: rgba(37, 99, 235, 0.35);
  animation: track-playback-pulse 1.6s ease-out infinite;
}

.track-playback-marker__dot {
  position: absolute;
  inset: 6px;
  border-radius: 50%;
  background: #2563eb;
  border: 2px solid #fff;
  box-shadow: 0 2px 6px rgba(37, 99, 235, 0.45);
}

@keyframes track-playback-pulse {
  0% {
    transform: scale(0.6);
    opacity: 0.9;
  }
  100% {
    transform: scale(1.8);
    opacity: 0;
  }
}
</style>
