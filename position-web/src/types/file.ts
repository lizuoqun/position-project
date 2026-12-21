/** 上传后的文件信息（MinIO 存储 + sys_file 元数据） */
export interface UploadedFile {
  id: number
  fileName: string
  objectName: string
  bucket: string
  /** 文件访问地址（后端代理读取 MinIO），如 /api/file/1 */
  fileUrl: string
  fileSize?: number
  contentType?: string
  bizType?: string
  bizId?: number
  uploadUser?: number
  createdAt?: string
}
