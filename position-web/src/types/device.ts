import type { StatusTag } from './ui'

/** 设备 */
export interface Device {
  id: number
  deviceNo: string
  deviceName?: string
  imei?: string
  model?: string
  simNo?: string
  firmwareVersion?: string
  ownerId?: number
  ownerName?: string
  groupId?: number
  groupName?: string
  /** 状态: 0离线 1在线 2故障 3停用 */
  status: number
  lastLng?: number
  lastLat?: number
  lastReportTime?: string
  tokenConfigured?: boolean
  createdAt?: string
  updatedAt?: string
}

/** 实时监控地图点位（设备全量，轻量字段） */
export interface DeviceMapPoint {
  id: number
  deviceNo: string
  deviceName?: string
  /** 状态: 0离线 1在线 2故障 3停用 */
  status: number
  lastLng?: number
  lastLat?: number
  lastReportTime?: string
  groupId?: number
  groupName?: string
  ownerId?: number
  ownerName?: string
  /** 是否具备有效经纬度 */
  hasLocation: boolean
}

export interface DeviceQuery {
  keyword?: string
  status?: number
  groupId?: number
  ownerId?: number
  pageNum?: number
  pageSize?: number
}

export interface DeviceSaveData {
  id?: number
  deviceNo: string
  deviceName?: string
  imei?: string
  model?: string
  simNo?: string
  firmwareVersion?: string
  /** 新增留空自动生成；修改留空表示不修改 */
  mqttToken?: string
  ownerId?: number
  groupId?: number
  status?: number
}

export interface DeviceGroup {
  id: number
  groupName: string
  ownerId?: number
  ownerName?: string
  parentId: number
  sort?: number
  deviceCount?: number
  createdAt?: string
  updatedAt?: string
}

export interface DeviceGroupSaveData {
  id?: number
  groupName: string
  ownerId?: number
  parentId: number
  sort?: number
}

export interface DeviceUser {
  userId: number
  username: string
  nickname?: string
  /** 关系: 1拥有 2被授权查看 */
  relationType: number
}

/** 前端组树后的分组节点 */
export interface GroupNode extends DeviceGroup {
  children?: GroupNode[]
}

/** 设备状态选项 */
export interface DeviceStatusOption {
  value: number
  label: string
  tag: StatusTag
}
