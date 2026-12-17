import request from './request'

/** 认证 */
export const authApi = {
  login: (data: { username: string; password: string }) => request.post('/auth/login', data),
  logout: () => request.post('/auth/logout'),
  sessionCheck: () => request.get('/auth/session-check')
}

/** 设备管理 */
export interface DeviceQuery {
  keyword?: string
  status?: number
  pageNum?: number
  pageSize?: number
}

export const deviceApi = {
  list: (params: DeviceQuery) => request.get('/device', { params }),
  detail: (id: number) => request.get(`/device/${id}`),
  create: (data: Record<string, unknown>) => request.post('/device', data),
  update: (id: number, data: Record<string, unknown>) => request.put(`/device/${id}`, data),
  remove: (id: number) => request.delete(`/device/${id}`),
  latest: (id: number) => request.get(`/device/${id}/latest`),
  track: (id: number, start: string, end: string) =>
    request.get(`/device/${id}/track`, { params: { start, end } })
}

/** 数据字典 */
export const dictApi = {
  getByType: (dictType: string) => request.get(`/dict/${dictType}`)
}

/** 文件存储 */
export const fileApi = {
  upload: (formData: FormData) =>
    request.post('/file/upload', formData, { headers: { 'Content-Type': 'multipart/form-data' } })
}

/** 分页响应结构（与后端 PageResult 对应） */
export interface PageResult<T> {
  records: T[]
  total: number
  pageNum: number
  pageSize: number
}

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

export const loginLogApi = {
  list: (params: LoginLogQuery) =>
    request.get('/login-log', { params }) as unknown as Promise<PageResult<LoginLog>>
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

export const operLogApi = {
  list: (params: OperLogQuery) =>
    request.get('/oper-log', { params }) as unknown as Promise<PageResult<OperLog>>
}
