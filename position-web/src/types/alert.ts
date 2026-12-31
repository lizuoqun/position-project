/** 告警规则 */
export interface AlertRule {
  id: number
  userId: number
  userName?: string
  ruleName: string
  /** 类型：1离线 2超速 3越界 4静止超时 5低电量 */
  alertType: number
  threshold?: number
  /** 范围：1全部设备 2指定设备 */
  deviceScope: number
  /** 指定设备 ID 列表 JSON 字符串 */
  deviceIds?: string
  /** 通知方式：station,sms,email */
  noticeWay?: string
  /** 状态：1启用 0停用 */
  status: number
  createdAt?: string
  updatedAt?: string
}

export interface AlertRuleQuery {
  keyword?: string
  alertType?: number
  status?: number
  userId?: number
  pageNum?: number
  pageSize?: number
}

export interface AlertRuleSaveData {
  id?: number
  userId: number
  ruleName: string
  alertType: number
  threshold?: number
  deviceScope: number
  deviceIds?: string
  noticeWay?: string
  status?: number
}

/** 告警记录 */
export interface AlertRecord {
  id: number
  ruleId?: number
  ruleName?: string
  userId?: number
  userName?: string
  deviceId: number
  deviceNo?: string
  deviceName?: string
  alertType: number
  alertContent?: string
  lng?: number
  lat?: number
  /** 处理状态：0未处理 1已处理 2已忽略 */
  handleStatus: number
  handleUser?: number
  handleUserName?: string
  /** 处理信息（处理人填写的说明） */
  handleRemark?: string
  handleTime?: string
  alertTime?: string
  /** 恢复时间，为空表示仍未恢复 */
  recoverTime?: string
}

export interface AlertRecordQuery {
  keyword?: string
  alertType?: number
  handleStatus?: number
  deviceId?: number
  userId?: number
  startTime?: string
  endTime?: string
  pageNum?: number
  pageSize?: number
}

/** 告警处理请求 */
export interface AlertHandleData {
  ids: number[]
  handleStatus: number
  /** 处理信息（处理说明） */
  handleRemark?: string
}
