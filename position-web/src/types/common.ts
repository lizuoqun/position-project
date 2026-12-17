/** 后端统一响应结构 */
export interface ApiResult<T = unknown> {
  code: number
  message: string
  data: T
}

/** 分页响应结构（与后端 PageResult 对应） */
export interface PageResult<T> {
  records: T[]
  total: number
  pageNum: number
  pageSize: number
}
