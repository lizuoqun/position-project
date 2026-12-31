import type { TagType } from './ui'

/** 登录日志 */
export interface LoginLog {
  id: number
  userId?: number
  username?: string
  ip?: string
  userAgent?: string
  /** 事件: 1登录 2登出 3被顶下线 */
  eventType?: number
  /** 结果: 1成功 0失败 */
  status?: number
  msg?: string
  /** 登录接口耗时(毫秒)，仅登录事件有值 */
  costMs?: number
  loginTime?: string
}

export interface LoginLogQuery {
  username?: string
  ip?: string
  eventType?: number
  status?: number
  startTime?: string
  endTime?: string
  pageNum?: number
  pageSize?: number
}

/** 操作日志 */
export interface OperLog {
  id: number
  module?: string
  type?: string
  description?: string
  method?: string
  requestUrl?: string
  userId?: number
  username?: string
  ip?: string
  userAgent?: string
  requestParam?: string
  /** 结果: 1成功 0失败 */
  status?: number
  errorMsg?: string
  costMs?: number
  operTime?: string
}

export interface OperLogQuery {
  username?: string
  module?: string
  type?: string
  status?: number
  startTime?: string
  endTime?: string
  pageNum?: number
  pageSize?: number
}

/** 登录日志事件元信息 */
export interface EventMeta {
  label: string
  type: TagType
}
