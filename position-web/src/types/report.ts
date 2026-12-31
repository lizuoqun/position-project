/** 设备位置上报表记录 */
export interface DeviceReport {
  id: number
  deviceId: number
  deviceNo: string
  deviceName?: string
  lng: number
  lat: number
  /** 海拔（米） */
  altitude?: number
  /** 速度（km/h） */
  speed?: number
  /** 方向角（0-359 度） */
  direction?: number
  /** 定位精度（米） */
  accuracy?: number
  /** 电量（0-100） */
  battery?: number
  reportTime: string
  createdAt?: string
}

/** 上报记录查询参数 */
export interface DeviceReportQuery {
  keyword?: string
  deviceId?: number
  startTime?: string
  endTime?: string
  pageNum?: number
  pageSize?: number
}

/** 上报点位记录（来自 TDengine 轨迹库） */
export interface DeviceReportPoint {
  deviceNo: string
  deviceName?: string
  lng: number
  lat: number
  /** 海拔（米） */
  altitude?: number
  /** 速度（km/h） */
  speed?: number
  /** 方向角（0-359 度） */
  direction?: number
  /** 定位精度（米） */
  accuracy?: number
  /** 电量（0-100） */
  battery?: number
  reportTime: string
}

/** 模拟位置上报提交数据 */
export interface DeviceReportSubmitData {
  deviceId: number
  lng: number
  lat: number
  altitude?: number
  speed?: number
  direction?: number
  accuracy?: number
  battery?: number
  /** 上报时间，留空由后端取当前时间 */
  reportTime?: string
}
