import { defineStore } from 'pinia'
import { reactive, ref } from 'vue'
import dayjs from '@/utils/dayjs'
import { loginLogApi } from '@/api'
import type { EventMeta, LoginLog, LoginLogQuery, TagType } from '@/types'

export const useLoginLogStore = defineStore('loginLog', () => {
  const eventOptions = [
    { label: '登录', value: 1 },
    { label: '登出', value: 2 },
    { label: '被顶下线', value: 3 }
  ]

  const eventMap: Record<number, EventMeta> = {
    1: { label: '登录', type: 'primary' },
    2: { label: '登出', type: 'info' },
    3: { label: '被顶下线', type: 'warning' }
  }

  const query = reactive<{
    username: string
    ip: string
    eventType?: number
    status?: number
  }>({
    username: '',
    ip: '',
    eventType: undefined,
    status: undefined
  })

  const dateRange = ref<[string, string] | null>(null)
  const pageNum = ref(1)
  const pageSize = ref(20)
  const total = ref(0)
  const list = ref<LoginLog[]>([])
  const loading = ref(false)

  const formatTime = (value?: string) => (value ? dayjs(value).format('YYYY-MM-DD HH:mm:ss') : '-')

  const formatCost = (costMs?: number) => (costMs != null ? `${costMs} ms` : '-')

  const eventLabel = (type?: number) => (type != null && eventMap[type]?.label) || '-'

  const eventTagType = (type?: number): TagType => (type != null && eventMap[type]?.type) || 'info'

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

  const buildQuery = (): LoginLogQuery => ({
    username: query.username.trim() || undefined,
    ip: query.ip.trim() || undefined,
    eventType: query.eventType ?? undefined,
    status: query.status ?? undefined,
    startTime: dateRange.value?.[0],
    endTime: dateRange.value?.[1],
    pageNum: pageNum.value,
    pageSize: pageSize.value
  })

  const fetchList = async () => {
    loading.value = true
    try {
      const res = await loginLogApi.list(buildQuery())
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
    query.ip = ''
    query.eventType = undefined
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
    eventOptions,
    query,
    dateRange,
    pageNum,
    pageSize,
    total,
    list,
    loading,
    formatTime,
    formatCost,
    eventLabel,
    eventTagType,
    statusLabel,
    statusTagType,
    fetchList,
    search,
    reset,
    changePageSize,
    changePage
  }
})
