import 'axios'

declare module 'axios' {
  export interface AxiosRequestConfig {
    /** 业务失败时不弹全局错误提示（用于配置读取等允许降级为默认值的场景） */
    silent?: boolean
  }
}
