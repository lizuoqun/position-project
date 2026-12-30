/** 本地缓存的登录用户信息 */
export interface UserInfo {
  id?: number
  username?: string
  nickname?: string
  avatar?: string
  /** 是否超级管理员（管理员可看全部数据，普通用户仅看本人数据） */
  admin?: boolean
  /** 当前用户拥有的权限标识（接口级鉴权与按钮级控制；超级管理员为全部启用标识） */
  permCodes?: string[]
}

/** 系统用户 */
export interface SysUser {
  id: number
  username: string
  nickname?: string
  phone?: string
  email?: string
  avatar?: string
  status?: number
  /** 是否超级管理员 */
  admin?: boolean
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

export interface ProfileSaveData {
  nickname?: string
  phone?: string
  email?: string
  avatar?: string
}
