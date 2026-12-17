import { defineStore } from 'pinia'
import { reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { roleApi } from '@/api'
import type { Role, RoleQuery } from '@/types'

export const useSystemRoleStore = defineStore('systemRole', () => {
  const query = reactive<RoleQuery>({ roleName: '', roleCode: '', status: undefined })
  const list = ref<Role[]>([])
  const loading = ref(false)
  const pageNum = ref(1)
  const pageSize = ref(10)
  const total = ref(0)

  const buildQuery = (): RoleQuery => ({
    roleName: query.roleName?.trim() || undefined,
    roleCode: query.roleCode?.trim() || undefined,
    status: query.status ?? undefined,
    pageNum: pageNum.value,
    pageSize: pageSize.value
  })

  const fetchList = async () => {
    loading.value = true
    try {
      const res = await roleApi.page(buildQuery())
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
    query.roleName = ''
    query.roleCode = ''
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

  const toggleStatus = async (row: Role, val: boolean) => {
    const target = val ? 1 : 0
    try {
      await roleApi.changeStatus(row.id, target)
      row.status = target
      ElMessage.success(target === 1 ? '已启用' : '已停用')
    } catch {
      await fetchList()
    }
  }

  const remove = async (id: number) => {
    await roleApi.remove(id)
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
