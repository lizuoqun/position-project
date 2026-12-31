import request from './request'
import type {
  Device,
  DeviceMapPoint,
  DeviceQuery,
  DeviceSaveData,
  DeviceImportResult,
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
  PushTicket,
  PageResult,
  LoginLog,
  LoginLogQuery,
  OperLog,
  OperLogQuery,
  Geofence,
  GeofenceQuery,
  GeofenceSaveData,
  AlertRule,
  AlertRuleQuery,
  AlertRuleSaveData,
  AlertRecord,
  AlertRecordQuery,
  AlertHandleData,
  RegisterForm,
  CaptchaResponse,
  SessionInfo,
  LoginForm,
  LoginResponse,
  DeviceReport,
  DeviceReportPoint,
  DeviceReportQuery,
  DeviceReportSubmitData,
  DeviceTrackPoint,
  TrackQuery,
  UploadedFile,
  HomeStats,
  SysConfig,
  ConfigQuery,
  ConfigSaveData,
  ConfigValueVO
} from '@/types'

export type * from '@/types'

/** 首页 */
export const homeApi = {
  /** 首页统计概览（设备总数、在线设备、今日上报、待处理告警） */
  stats: () => request.get('/home/stats') as unknown as Promise<HomeStats>
}

/** 认证 */
export const authApi = {
  /** 获取登录图形验证码 */
  captcha: () => request.get('/auth/captcha') as unknown as Promise<CaptchaResponse>,
  /** 账号密码 + 图形验证码登录 */
  login: (data: LoginForm) =>
    request.post('/auth/login', data) as unknown as Promise<LoginResponse>,
  register: (data: RegisterForm) => request.post('/auth/register', data),
  logout: () => request.post('/auth/logout'),
  /** 会话校验（返回实时用户信息与管理员标识） */
  sessionCheck: () => request.get('/auth/session-check') as unknown as Promise<SessionInfo>
}

/** 设备位置模拟上报 */
export const deviceReportApi = {
  /** 提交一次位置上报（入库并刷新设备最新位置） */
  submit: (data: DeviceReportSubmitData) => request.post('/device-report', data),
  /** 分页查询上报记录 */
  page: (params: DeviceReportQuery) =>
    request.get('/device-report', { params }) as unknown as Promise<PageResult<DeviceReport>>,
  /** 分页查询上报点位（TDengine 轨迹库，含 MQTT 与手动模拟上报） */
  pagePoints: (params: DeviceReportQuery) =>
    request.get('/device-report/points', { params }) as unknown as Promise<
      PageResult<DeviceReportPoint>
    >
}

/** 单设备实时监控（SSE 推送） */
export const pushApi = {
  /** 申请一次性推送票据（EventSource 无法携带 Authorization 头，先换票再建连） */
  createTicket: (deviceIds: number[]) =>
    request.post('/push/ticket', { deviceIds }) as unknown as Promise<PushTicket>
}

/** SSE 位置推送地址：EventSource 不走 axios，需要裸路径（baseURL 同 axios） */
export const pushStreamUrl = (ticket: string) =>
  `/api/push/stream?ticket=${encodeURIComponent(ticket)}`

/** 设备管理 */
export const deviceApi = {
  /** 分页查询设备 */
  page: (params: DeviceQuery) =>
    request.get('/device', { params }) as unknown as Promise<PageResult<Device>>,
  /** 实时监控：全量设备地图点位 */
  mapPoints: () => request.get('/device/map-points') as unknown as Promise<DeviceMapPoint[]>,
  /** 导出设备列表 Excel（按查询条件全量导出） */
  exportExcel: (params: DeviceQuery) =>
    request.get('/device/export', { params, responseType: 'blob' }) as unknown as Promise<Blob>,
  /** 导入设备 Excel（逐行入库，返回成功/失败条数与失败原因） */
  importExcel: (file: File) => {
    const formData = new FormData()
    formData.append('file', file)
    return request.post('/device/import', formData, {
      timeout: 120000
    }) as unknown as Promise<DeviceImportResult>
  },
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
  /** 查询设备历史轨迹（TDengine，按时间升序） */
  track: (id: number, params: TrackQuery) =>
    request.get(`/device/${id}/track`, { params }) as unknown as Promise<DeviceTrackPoint[]>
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
  /** 查询全部字典项（不分页） */
  listDatas: (params: DictDataQuery) =>
    request.get('/dict/data', { params }) as unknown as Promise<DictData[]>,
  /** 字典项详情 */
  getData: (id: number) => request.get(`/dict/data/${id}`) as unknown as Promise<DictData>,
  /** 新增字典项 */
  createData: (data: DictDataSaveData) => request.post('/dict/data', data),
  /** 修改字典项 */
  updateData: (id: number, data: DictDataSaveData) => request.put(`/dict/data/${id}`, data),
  /** 删除字典项 */
  deleteData: (id: number) => request.delete(`/dict/data/${id}`)
}

/** 系统参数配置 */
export const configApi = {
  /** 分页查询系统配置 */
  page: (params: ConfigQuery) =>
    request.get('/config', { params }) as unknown as Promise<PageResult<SysConfig>>,
  /** 配置项详情 */
  detail: (id: number) => request.get(`/config/${id}`) as unknown as Promise<SysConfig>,
  /** 新增配置项 */
  create: (data: ConfigSaveData) => request.post('/config', data),
  /** 修改配置项 */
  update: (id: number, data: ConfigSaveData) => request.put(`/config/${id}`, data),
  /** 删除配置项 */
  remove: (id: number) => request.delete(`/config/${id}`),
  /** 按配置键读取启用的配置值（登录用户即可）；silent 为 true 时失败不弹全局提示 */
  getValue: (configKey: string, silent = false) =>
    request.get(`/config/value/${encodeURIComponent(configKey)}`, {
      silent
    }) as unknown as Promise<ConfigValueVO>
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
  /** 上传文件到 MinIO（默认头像），返回文件信息与访问地址 */
  upload: (file: File, bizType = 'avatar') => {
    const formData = new FormData()
    formData.append('file', file)
    formData.append('bizType', bizType)
    return request.post('/file/upload', formData) as unknown as Promise<UploadedFile>
  }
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

/** 围栏管理 */
export const geofenceApi = {
  /** 当前登录用户的全部围栏（实时监控地图展示） */
  myList: () => request.get('/geofence/my') as unknown as Promise<Geofence[]>,
  page: (params: GeofenceQuery) =>
    request.get('/geofence', { params }) as unknown as Promise<PageResult<Geofence>>,
  detail: (id: number) => request.get(`/geofence/${id}`) as unknown as Promise<Geofence>,
  create: (data: GeofenceSaveData) => request.post('/geofence', data),
  update: (id: number, data: GeofenceSaveData) => request.put(`/geofence/${id}`, data),
  remove: (id: number) => request.delete(`/geofence/${id}`),
  changeStatus: (id: number, status: number) =>
    request.put(`/geofence/${id}/status`, null, { params: { status } })
}

/** 告警规则管理 */
export const alertRuleApi = {
  page: (params: AlertRuleQuery) =>
    request.get('/alert-rule', { params }) as unknown as Promise<PageResult<AlertRule>>,
  detail: (id: number) => request.get(`/alert-rule/${id}`) as unknown as Promise<AlertRule>,
  create: (data: AlertRuleSaveData) => request.post('/alert-rule', data),
  update: (id: number, data: AlertRuleSaveData) => request.put(`/alert-rule/${id}`, data),
  remove: (id: number) => request.delete(`/alert-rule/${id}`),
  changeStatus: (id: number, status: number) =>
    request.put(`/alert-rule/${id}/status`, null, { params: { status } })
}

/** 告警记录管理 */
export const alertRecordApi = {
  page: (params: AlertRecordQuery) =>
    request.get('/alert-record', { params }) as unknown as Promise<PageResult<AlertRecord>>,
  detail: (id: number) => request.get(`/alert-record/${id}`) as unknown as Promise<AlertRecord>,
  handle: (data: AlertHandleData) =>
    request.post('/alert-record/handle', data) as unknown as Promise<number>,
  remove: (id: number) => request.delete(`/alert-record/${id}`)
}
