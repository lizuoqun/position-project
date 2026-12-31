/** 设备轨迹点（来自 TDengine） */
export interface DeviceTrackPoint {
  /** 上报时间 yyyy-MM-dd HH:mm:ss */
  ts: string
  lng: number
  lat: number
  /** 速度（km/h） */
  speed?: number
  /** 方向角（0-359 度） */
  direction?: number
  /** 海拔（米） */
  altitude?: number
  /** 定位精度（米） */
  accuracy?: number
  /** 电量（0-100） */
  battery?: number
}

/** 轨迹查询参数 */
export interface TrackQuery {
  startTime: string
  endTime: string
  /** 是否对轨迹点做异常去噪，默认 true */
  denoise?: boolean
  /** 是否对轨迹点做抽稀，默认 true */
  simplify?: boolean
}
