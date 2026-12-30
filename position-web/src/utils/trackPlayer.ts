import L from 'leaflet'
import 'leaflet-trackplayer'

/** Leaflet.TrackPlayer 选项（插件无类型声明，此处按官方文档手工维护） */
export interface TrackPlayerOptions {
  /** 回放速度，单位 km/h */
  speed?: number
  /** 轨迹线宽 */
  weight?: number
  /** 回放点图标 */
  markerIcon?: L.Icon | L.DivIcon
  /** 已走过的轨迹颜色 */
  passedLineColor?: string
  /** 未走过的轨迹颜色 */
  notPassedLineColor?: string
  /** 是否让地图跟随回放点平移 */
  panTo?: boolean
  /** 回放点是否随行进方向旋转 */
  markerRotation?: boolean
  /** 初始进度 0-1 */
  progress?: number
}

export interface TrackPlayerInstance {
  addTo: (map: L.Map) => TrackPlayerInstance
  remove: () => void
  start: () => void
  pause: () => void
  setSpeed: (speed: number, debounceTimeout?: number) => void
  setProgress: (progress: number) => void
  on: {
    (
      type: 'progress',
      fn: (progress: number, latlng: L.LatLng, trackIndex: number) => void
    ): void
    (type: 'start' | 'pause' | 'finished', fn: () => void): void
  }
  marker?: L.Marker
  passedLine?: L.Polyline
  notPassedLine?: L.Polyline
  finished?: boolean
  isPaused?: boolean
  options: TrackPlayerOptions & { progress: number }
}

type TrackPlayerCtor = new (
  latlngs: L.LatLngTuple[],
  options?: TrackPlayerOptions
) => TrackPlayerInstance

/** 插件在运行时把 TrackPlayer 挂到 Leaflet 上，这里做一次类型收窄 */
export const createTrackPlayer = (
  latlngs: L.LatLngTuple[],
  options?: TrackPlayerOptions
): TrackPlayerInstance => {
  const Ctor = (L as unknown as { TrackPlayer: TrackPlayerCtor }).TrackPlayer
  return new Ctor(latlngs, options)
}
