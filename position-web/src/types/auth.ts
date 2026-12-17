/** 登录表单 */
export interface LoginForm {
  username: string
  password: string
}

/** 登录接口返回 */
export interface LoginResponse {
  token: string
  username?: string
  nickname?: string
  avatar?: string
}
