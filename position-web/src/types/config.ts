/** 配置值类型 */
export type ConfigValueType = 'STRING' | 'NUMBER' | 'BOOLEAN' | 'JSON'

/** 系统参数配置（对应 sys_config） */
export interface SysConfig {
  id: number
  /** 配置键（唯一，如 login.max-fail-count） */
  configKey: string
  /** 配置名称 */
  configName: string
  /** 配置值（统一按字符串存储） */
  configValue: string
  /** 值类型 */
  valueType: ConfigValueType
  /** 配置分组 */
  configGroup: string
  /** 是否内置配置: 1是(配置键不可改、不可删) 0否 */
  isSystem?: number
  /** 状态: 1启用 0停用 */
  status?: number
  remark?: string
  createdAt?: string
  updatedAt?: string
}

export interface ConfigQuery {
  configKey?: string
  configName?: string
  configGroup?: string
  status?: number
  pageNum?: number
  pageSize?: number
}

export interface ConfigSaveData {
  id?: number
  configKey: string
  configName: string
  configValue: string
  valueType: ConfigValueType
  configGroup: string
  status?: number
  remark?: string
}

/** 按配置键读取到的配置值 */
export interface ConfigValueVO {
  configKey: string
  configValue: string
  valueType: ConfigValueType
}
