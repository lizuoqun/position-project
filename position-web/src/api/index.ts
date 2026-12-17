import request from './request'
import type {
  Device,
  DeviceQuery,
  DeviceSaveData,
  DeviceGroup,
  DeviceGroupSaveData,
  DeviceUser,
  DictData,
  DictDataQuery,
  DictDataSaveData,
  DictType,
  DictTypeQuery,
  DictTypeSaveData,
  SysUser,
  UserQuery,
  UserSaveData,
  ProfileSaveData,
  Role,
  RoleQuery,
  RoleSaveData,
  PermissionNode,
  SysPermission,
  PermissionSaveData,
  PageResult,
  LoginLog,
  LoginLogQuery,
  OperLog,
  OperLogQuery
} from '@/types'

export type * from '@/types'

/** 认证 */
export const authApi = {
  login: (data: { username: string; password: string }) => request.post('/auth/login', data),
  logout: () => request.post('/auth/logout'),
  sessionCheck: () => request.get('/auth/session-check')
}

/** 设备管理 */
export const deviceApi = {
  /** 分页查询设备 */
  page: (params: DeviceQuery) =>
    request.get('/device', { params }) as unknown as Promise<PageResult<Device>>,
  /** 设备详情 */
  detail: (id: number) => request.get(`/device/${id}`) as unknown as Promise<Device>,
  /** 新增设备 */
  create: (data: DeviceSaveData) => request.post('/device', data),
  /** 修改设备 */
  update: (id: number, data: DeviceSaveData) => request.put(`/device/${id}`, data),
  /** 删除设备 */
  remove: (id: number) => request.delete(`/device/${id}`),
  /** 修改设备状态 */
  changeStatus: (id: number, status: number) =>
    request.put(`/device/${id}/status`, null, { params: { status } }),
  /** 重置 MQTT 上报令牌 */
  resetToken: (id: number) => request.put(`/device/${id}/token`) as unknown as Promise<string>,
  /** 设备绑定用户（含所有者） */
  listUsers: (id: number) => request.get(`/device/${id}/users`) as unknown as Promise<DeviceUser[]>,
  /** 分配被授权查看的用户（全量覆盖） */
  assignUsers: (id: number, userIds: number[]) => request.put(`/device/${id}/users`, { userIds }),
  latest: (id: number) => request.get(`/device/${id}/latest`),
  track: (id: number, start: string, end: string) =>
    request.get(`/device/${id}/track`, { params: { start, end } })
}

export const deviceGroupApi = {
  /** 全部分组（扁平列表，前端组树） */
  listAll: () => request.get('/device-group') as unknown as Promise<DeviceGroup[]>,
  /** 新增分组 */
  create: (data: DeviceGroupSaveData) => request.post('/device-group', data),
  /** 修改分组 */
  update: (id: number, data: DeviceGroupSaveData) => request.put(`/device-group/${id}`, data),
  /** 删除分组 */
  remove: (id: number) => request.delete(`/device-group/${id}`)
}

/** 数据字典 */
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
export const userApi = {
  /** 当前登录用户个人信息 */
  getProfile: () => request.get('/user/profile') as unknown as Promise<SysUser>,
  /** 修改当前登录用户个人信息 */
  updateProfile: (data: ProfileSaveData) =>
    request.put('/user/profile', data) as unknown as Promise<SysUser>,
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

/** 权限管理 */
export const permissionApi = {
  /** 全部权限（含停用，前端自行组树） */
  listAll: () => request.get('/permission') as unknown as Promise<SysPermission[]>,
  /** 权限详情 */
  detail: (id: number) => request.get(`/permission/${id}`) as unknown as Promise<SysPermission>,
  /** 新增权限 */
  create: (data: PermissionSaveData) => request.post('/permission', data),
  /** 修改权限 */
  update: (id: number, data: PermissionSaveData) => request.put(`/permission/${id}`, data),
  /** 删除权限 */
  remove: (id: number) => request.delete(`/permission/${id}`),
  /** 启用 / 停用权限 */
  changeStatus: (id: number, status: number) =>
    request.put(`/permission/${id}/status`, null, { params: { status } })
}

/** 文件存储 */
export const fileApi = {
  upload: (formData: FormData) =>
    request.post('/file/upload', formData, { headers: { 'Content-Type': 'multipart/form-data' } })
}

/** 登录日志 */
export const loginLogApi = {
  list: (params: LoginLogQuery) =>
    request.get('/login-log', { params }) as unknown as Promise<PageResult<LoginLog>>
}

/** 操作日志 */
export const operLogApi = {
  list: (params: OperLogQuery) =>
    request.get('/oper-log', { params }) as unknown as Promise<PageResult<OperLog>>
}
