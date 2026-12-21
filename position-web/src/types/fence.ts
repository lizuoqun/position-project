/** 围栏 */
export interface Geofence {
  id: number
  fenceName: string
  userId: number
  userName?: string
  /** 类型：1圆形 2多边形 */
  fenceType: number
  centerLng?: number
  centerLat?: number
  radius?: number
  /** 多边形顶点坐标 JSON 数组字符串 */
  points?: string
  /** 告警：1进入 2离开 3进出都告警 */
  alertType: number
  /** 状态：1启用 0停用 */
  status: number
  /** 围栏颜色 */
  color?: string
  /** 备注 */
  remark?: string
  createdAt?: string
  updatedAt?: string
}

export interface GeofenceQuery {
  keyword?: string
  fenceType?: number
  status?: number
  userId?: number
  pageNum?: number
  pageSize?: number
}

export interface GeofenceSaveData {
  id?: number
  fenceName: string
  userId: number
  fenceType: number
  centerLng?: number
  centerLat?: number
  radius?: number
  points?: string
  alertType: number
  status?: number
  color?: string
  remark?: string
}

/** 多边形顶点 */
export interface FencePoint {
  lng: number
  lat: number
}
