import { configApi } from '@/api'

/** 配置值内存缓存（configKey -> 配置值），避免同一配置项重复请求 */
const valueCache = new Map<string, string>()
/** 在途请求（configKey -> Promise），避免同一配置项被并发重复请求 */
const pendingRequests = new Map<string, Promise<string | undefined>>()

/**
 * 读取启用状态的配置值，带内存缓存与并发去重。
 * 配置项不存在、已停用或请求失败时返回 undefined，且不会弹出全局错误提示。
 */
export const getConfigValue = (configKey: string): Promise<string | undefined> => {
  const cached = valueCache.get(configKey)
  if (cached !== undefined) {
    return Promise.resolve(cached)
  }
  const pending = pendingRequests.get(configKey)
  if (pending) {
    return pending
  }
  const request = configApi
    .getValue(configKey, true)
    .then(res => {
      valueCache.set(configKey, res.configValue)
      return res.configValue
    })
    .catch(() => undefined)
    .finally(() => pendingRequests.delete(configKey))
  pendingRequests.set(configKey, request)
  return request
}

/** 读取字符串配置，缺失时返回默认值 */
export const getConfigString = async (configKey: string, defaultValue: string): Promise<string> => {
  const value = await getConfigValue(configKey)
  return value == null || value.trim() === '' ? defaultValue : value
}

/** 读取数字配置，缺失或无法解析时返回默认值 */
export const getConfigNumber = async (configKey: string, defaultValue: number): Promise<number> => {
  const value = await getConfigValue(configKey)
  if (value == null || value.trim() === '') {
    return defaultValue
  }
  const parsed = Number(value)
  return Number.isFinite(parsed) ? parsed : defaultValue
}

/** 读取布尔配置，缺失或无法解析时返回默认值 */
export const getConfigBoolean = async (
  configKey: string,
  defaultValue: boolean
): Promise<boolean> => {
  const value = await getConfigValue(configKey)
  if (value == null) {
    return defaultValue
  }
  const normalized = value.trim().toLowerCase()
  if (normalized === 'true') {
    return true
  }
  if (normalized === 'false') {
    return false
  }
  return defaultValue
}

/** 清空配置缓存，配置管理页保存/删除配置后调用，使下次读取重新拉取 */
export const clearConfigCache = (): void => {
  valueCache.clear()
  pendingRequests.clear()
}
