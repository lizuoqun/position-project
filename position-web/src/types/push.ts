/** 单设备实时监控：SSE 推送票据（EventSource 无法携带 Authorization 头） */
export interface PushTicket {
  ticket: string
  /** 票据有效期（秒） */
  expiresIn: number
  /** 本次订阅的设备ID */
  deviceIds: number[]
}

/** 单设备实时监控：位置数据（快照/增量/离线事件共用） */
export interface PushLocation {
  deviceId: number
  deviceNo?: string
  lng?: number
  lat?: number
  speed?: number
  direction?: number
  altitude?: number
  accuracy?: number
  battery?: number
  /** 上报时间（毫秒时间戳） */
  ts?: number
  /** 是否在线（快照与离线事件使用，增量位置恒为 true） */
  online?: boolean
}
