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
export interface DictType {
  id: number
  dictName: string
  dictType: string
  status?: number
  remark?: string
  createdAt?: string
  updatedAt?: string
}

export interface DictData {
  id: number
  dictType: string
  dictValue: string
  dictLabel: string
  dictSort?: number
  cssClass?: string
  isDefault?: number
  status?: number
  remark?: string
  createdAt?: string
  updatedAt?: string
}

export interface DictTypeQuery {
  dictName?: string
  dictType?: string
  status?: number
  pageNum?: number
  pageSize?: number
}

export interface DictDataQuery {
  dictType?: string
  dictLabel?: string
  dictValue?: string
  status?: number
  pageNum?: number
  pageSize?: number
}

export interface DictTypeSaveData {
  id?: number
  dictName: string
  dictType: string
  status?: number
  remark?: string
}

export interface DictDataSaveData {
  id?: number
  dictType: string
  dictValue: string
  dictLabel: string
  dictSort?: number
  cssClass?: string
  isDefault?: number
  status?: number
  remark?: string
}

export const dictApi = {
  /** 按类型获取启用的字典项（业务回调用） */
  getByType: (dictType: string) =>
    request.get(`/dict/${dictType}`) as unknown as Promise<DictData[]>,
  /** 分页查询字典类型 */
  pageTypes: (params: DictTypeQuery) =>
    request.get('/dict/type', { params }) as unknown as Promise<PageResult<DictType>>,
  /** 全部字典类型（含停用） */
  listAllTypes: () => request.get('/dict/type/all') as unknown as Promise<DictType[]>,
  /** 字典类型详情 */
  getType: (id: number) => request.get(`/dict/type/${id}`) as unknown as Promise<DictType>,
  /** 新增字典类型 */
  createType: (data: DictTypeSaveData) => request.post('/dict/type', data),
  /** 修改字典类型 */
  updateType: (id: number, data: DictTypeSaveData) => request.put(`/dict/type/${id}`, data),
  /** 删除字典类型 */
  deleteType: (id: number) => request.delete(`/dict/type/${id}`),
  /** 分页查询字典项 */
  pageDatas: (params: DictDataQuery) =>
    request.get('/dict/data', { params }) as unknown as Promise<PageResult<DictData>>,
  /** 字典项详情 */
  getData: (id: number) => request.get(`/dict/data/${id}`) as unknown as Promise<DictData>,
  /** 新增字典项 */
  createData: (data: DictDataSaveData) => request.post('/dict/data', data),
  /** 修改字典项 */
  updateData: (id: number, data: DictDataSaveData) => request.put(`/dict/data/${id}`, data),
  /** 删除字典项 */
  deleteData: (id: number) => request.delete(`/dict/data/${id}`)
}

/** 用户管理 */
export interface SysUser {
  id: number
  username: string
  nickname?: string
  phone?: string
  email?: string
  avatar?: string
  status?: number
  lastLoginIp?: string
  lastLoginTime?: string
  createdAt?: string
  updatedAt?: string
}

export interface UserQuery {
  username?: string
  nickname?: string
  phone?: string
  status?: number
  pageNum?: number
  pageSize?: number
}

export interface UserSaveData {
  id?: number
  username: string
  nickname?: string
  phone?: string
  email?: string
  avatar?: string
  status?: number
  /** 新增时必填，修改时留空表示不改动 */
  password?: string
}

export const userApi = {
  /** 分页查询用户 */
  page: (params: UserQuery) =>
    request.get('/user', { params }) as unknown as Promise<PageResult<SysUser>>,
  /** 用户详情 */
  detail: (id: number) => request.get(`/user/${id}`) as unknown as Promise<SysUser>,
  /** 新增用户 */
  create: (data: UserSaveData) => request.post('/user', data),
  /** 修改用户 */
  update: (id: number, data: UserSaveData) => request.put(`/user/${id}`, data),
  /** 删除用户 */
  remove: (id: number) => request.delete(`/user/${id}`),
  /** 启用 / 禁用用户 */
  changeStatus: (id: number, status: number) =>
    request.put(`/user/${id}/status`, null, { params: { status } }),
  /** 重置密码 */
  resetPassword: (id: number, password: string) => request.put(`/user/${id}/password`, { password })
}

/** 角色管理 */
export interface Role {
  id: number
  roleName: string
  roleCode: string
  sort?: number
  status?: number
  remark?: string
  createdAt?: string
  updatedAt?: string
}

export interface RoleQuery {
  roleName?: string
  roleCode?: string
  status?: number
  pageNum?: number
  pageSize?: number
}

export interface RoleSaveData {
  id?: number
  roleName: string
  roleCode: string
  sort?: number
  status?: number
  remark?: string
}

/** 权限树节点（对应 sys_permission） */
export interface PermissionNode {
  id: number
  parentId: number
  permName: string
  permType: number
  permCode?: string
  path?: string
  icon?: string
  sort?: number
  visible?: number
  status?: number
}

export const roleApi = {
  /** 分页查询角色 */
  page: (params: RoleQuery) =>
    request.get('/role', { params }) as unknown as Promise<PageResult<Role>>,
  /** 全部启用角色（下拉框） */
  listAll: () => request.get('/role/all') as unknown as Promise<Role[]>,
  /** 角色详情 */
  detail: (id: number) => request.get(`/role/${id}`) as unknown as Promise<Role>,
  /** 新增角色 */
  create: (data: RoleSaveData) => request.post('/role', data),
  /** 修改角色 */
  update: (id: number, data: RoleSaveData) => request.put(`/role/${id}`, data),
  /** 删除角色 */
  remove: (id: number) => request.delete(`/role/${id}`),
  /** 启用 / 停用角色 */
  changeStatus: (id: number, status: number) =>
    request.put(`/role/${id}/status`, null, { params: { status } }),
  /** 权限树节点 */
  listPermissions: () => request.get('/role/perm-tree') as unknown as Promise<PermissionNode[]>,
  /** 角色已分配权限ID */
  getPermissionIds: (id: number) =>
    request.get(`/role/${id}/permissions`) as unknown as Promise<number[]>,
  /** 分配权限 */
  assignPermissions: (id: number, ids: number[]) => request.put(`/role/${id}/permissions`, { ids }),
  /** 角色已分配用户ID */
  getUserIds: (id: number) => request.get(`/role/${id}/users`) as unknown as Promise<number[]>,
  /** 分配用户 */
  assignUsers: (id: number, ids: number[]) => request.put(`/role/${id}/users`, { ids })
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
