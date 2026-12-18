import { defineStore } from 'pinia'
import { reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { userApi } from '@/api'
import type { SysUser, UserQuery } from '@/types'

export const useSystemUserStore = defineStore('systemUser', () => {
  const query = reactive<UserQuery>({ username: '', nickname: '', phone: '', status: undefined })
  const list = ref<SysUser[]>([])
  const loading = ref(false)
  const pageNum = ref(1)
  const pageSize = ref(20)
  const total = ref(0)

  const buildQuery = (): UserQuery => ({
    username: query.username?.trim() || undefined,
    nickname: query.nickname?.trim() || undefined,
    phone: query.phone?.trim() || undefined,
    status: query.status ?? undefined,
    pageNum: pageNum.value,
    pageSize: pageSize.value
  })

  const fetchList = async () => {
    loading.value = true
    try {
      const res = await userApi.page(buildQuery())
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
    query.nickname = ''
    query.phone = ''
    query.status = undefined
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

  const toggleStatus = async (row: SysUser, val: boolean) => {
    const target = val ? 1 : 0
    try {
      await userApi.changeStatus(row.id, target)
      row.status = target
      ElMessage.success(target === 1 ? '已启用' : '已禁用')
    } catch {
      // 接口失败时 el-switch 由 :model-value 绑定回原值
      await fetchList()
    }
  }

  const remove = async (id: number) => {
    await userApi.remove(id)
    ElMessage.success('删除成功')
    await fetchList()
  }

  return {
    query,
    list,
    loading,
    pageNum,
    pageSize,
    total,
    fetchList,
    search,
    reset,
    changePageSize,
    changePage,
    toggleStatus,
    remove
  }
})
