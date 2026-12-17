/** 本地缓存的登录用户信息 */
export interface UserInfo {
  id?: number
  username?: string
  nickname?: string
  avatar?: string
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
