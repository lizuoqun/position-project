import axios, { type InternalAxiosRequestConfig, type AxiosResponse } from 'axios'
import { ElMessage } from 'element-plus'
import router from '@/router'
import type { ApiResult } from '@/types'

const request = axios.create({
  baseURL: '/api',
  timeout: 15000
})

request.interceptors.request.use(
  (config: InternalAxiosRequestConfig) => {
    const token = localStorage.getItem('token')
    if (token) {
      config.headers.Authorization = `Bearer ${token}`
    }
    return config
  },
  error => Promise.reject(error)
)

request.interceptors.response.use(
  (response: AxiosResponse<ApiResult>) => {
    // 二进制文件流（导出等）直接返回 Blob，不走业务码解包
    if (response.config.responseType === 'blob') {
      return response.data as never
    }
    const res = response.data
    if (res.code === 200) {
      return res.data as never
    }
    // 未登录 / 登录过期 / 被顶下线
    if (res.code === 401 || res.code === 401001) {
      const hadToken = Boolean(localStorage.getItem('token'))
      localStorage.removeItem('token')
      localStorage.removeItem('userInfo')
      // 主动退出后本地令牌已清空，此时在途请求返回 401 不再重复提示
      if (hadToken) {
        ElMessage.warning(res.message || '登录已失效，请重新登录')
        if (router.currentRoute.value.name !== 'Login') {
          router.push('/login')
        }
      }
      return Promise.reject(res)
    }
    if (!response.config.silent) {
      ElMessage.error(res.message || '请求失败')
    }
    return Promise.reject(res)
  },
  error => Promise.reject(error)
)

export default request
