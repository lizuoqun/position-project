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

/** 操作日志 */
export const operLogApi = {
  list: (params: Record<string, unknown>) => request.get('/oper-log', { params })
}
