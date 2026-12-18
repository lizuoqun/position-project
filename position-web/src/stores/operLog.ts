import { defineStore } from 'pinia'
import { reactive, ref } from 'vue'
import dayjs from '@/utils/dayjs'
import { operLogApi } from '@/api'
import type { OperLog, OperLogQuery, TagType } from '@/types'

export const useOperLogStore = defineStore('operLog', () => {
  const query = reactive<{
    username: string
    module: string
    type: string
    status?: number
  }>({
    username: '',
    module: '',
    type: '',
    status: undefined
  })

  const dateRange = ref<[string, string] | null>(null)
  const pageNum = ref(1)
  const pageSize = ref(20)
  const total = ref(0)
  const list = ref<OperLog[]>([])
  const loading = ref(false)

  const formatTime = (value?: string) => (value ? dayjs(value).format('YYYY-MM-DD HH:mm:ss') : '-')

  const statusLabel = (status?: number) => {
    if (status === 1) return '成功'
    if (status === 0) return '失败'
    return '-'
  }

  const statusTagType = (status?: number): TagType => {
    if (status === 1) return 'success'
    if (status === 0) return 'danger'
    return 'info'
  }

  const formatJson = (value?: string) => {
    if (!value) return '-'
    try {
      return JSON.stringify(JSON.parse(value), null, 2)
    } catch {
      return value
    }
  }

  const buildQuery = (): OperLogQuery => ({
    username: query.username.trim() || undefined,
    module: query.module.trim() || undefined,
    type: query.type.trim() || undefined,
    status: query.status ?? undefined,
    startTime: dateRange.value?.[0],
    endTime: dateRange.value?.[1],
    pageNum: pageNum.value,
    pageSize: pageSize.value
  })

  const fetchList = async () => {
    loading.value = true
    try {
      const res = await operLogApi.list(buildQuery())
      list.value = res.records || []
      total.value = res.total || 0
    } catch {
      list.value = []
      total.value = 0
    } finally {
      loading.value = false
    }
  }

  const search = () => {
    pageNum.value = 1
    fetchList()
  }

  const reset = () => {
    query.username = ''
    query.module = ''
    query.type = ''
    query.status = undefined
    dateRange.value = null
    search()
  }

  const changePageSize = (size: number) => {
    pageSize.value = size
    pageNum.value = 1
    fetchList()
  }

  const changePage = (page: number) => {
    pageNum.value = page
    fetchList()
  }

  return {
    query,
    dateRange,
    pageNum,
    pageSize,
    total,
    list,
    loading,
    formatTime,
    statusLabel,
    statusTagType,
    formatJson,
    fetchList,
    search,
    reset,
    changePageSize,
    changePage
  }
})
