/** 字典类型 */
export interface DictType {
  id: number
  dictName: string
  dictType: string
  status?: number
  remark?: string
  createdAt?: string
  updatedAt?: string
}

/** 字典项 */
export interface DictData {
  id: number
  dictType: string
  dictValue: string
  dictLabel: string
  dictSort?: number
  cssClass?: string
  isDefault?: number
  status?: number
  remark?: string
  createdAt?: string
  updatedAt?: string
}

export interface DictTypeQuery {
  dictName?: string
  dictType?: string
  status?: number
  pageNum?: number
  pageSize?: number
}

export interface DictDataQuery {
  dictType?: string
  dictLabel?: string
  dictValue?: string
  status?: number
  pageNum?: number
  pageSize?: number
}

export interface DictTypeSaveData {
  id?: number
  dictName: string
  dictType: string
  status?: number
  remark?: string
}

export interface DictDataSaveData {
  id?: number
  dictType: string
  dictValue: string
  dictLabel: string
  dictSort?: number
  cssClass?: string
  isDefault?: number
  status?: number
  remark?: string
}
