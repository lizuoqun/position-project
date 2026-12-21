/** 登录表单 */
export interface LoginForm {
  username: string
  password: string
  /** 图形验证码标识（GET /auth/captcha 返回） */
  captchaId: string
  /** 图形验证码内容（4 位字母数字，忽略大小写） */
  captchaCode: string
}

/** 图形验证码 */
export interface CaptchaResponse {
  /** 验证码标识，登录时一并提交 */
  captchaId: string
  /** 验证码图片（data:image/png;base64,...） */
  image: string
  /** 有效期（秒） */
  expireSeconds: number
}

/** 登录接口返回 */
export interface LoginResponse {
  token: string
  username?: string
  nickname?: string
  avatar?: string
  /** 是否超级管理员 */
  admin?: boolean
}

/** 注册表单 */
export interface RegisterForm {
  username: string
  password: string
  confirmPassword: string
  nickname?: string
  phone?: string
  email?: string
}
