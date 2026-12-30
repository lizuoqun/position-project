/** 首页统计概览（与后端 HomeStatsVO 对应） */
export interface HomeStats {
  /** 设备总数（未删除设备） */
  deviceTotal: number
  /** 在线设备数（状态为 1 在线） */
  onlineDevices: number
  /** 今日上报次数（按上报时间统计当日） */
  todayReports: number
  /** 待处理告警数（处理状态为 0 未处理） */
  pendingAlerts: number
}
