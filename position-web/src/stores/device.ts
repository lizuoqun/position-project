import { defineStore } from 'pinia'
import { computed, nextTick, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import type { ElTree } from 'element-plus'
import { deviceApi, deviceGroupApi, userApi } from '@/api'
import type {
  Device,
  DeviceGroup,
  DeviceQuery,
  DeviceStatusOption,
  GroupNode,
  SysUser
} from '@/types'

export const useDeviceStore = defineStore('device', () => {
  const STATUS_OPTIONS: DeviceStatusOption[] = [
    { value: 0, label: '离线', tag: 'info' },
    { value: 1, label: '在线', tag: 'success' },
    { value: 2, label: '故障', tag: 'danger' },
    { value: 3, label: '停用', tag: 'warning' }
  ]

  const statusOption = (status: number) =>
    STATUS_OPTIONS.find(item => item.value === status) ?? {
      value: status,
      label: '未知',
      tag: 'info' as const
    }

  // ---------- 基础数据 ----------
  const allUsers = ref<SysUser[]>([])
  const groups = ref<DeviceGroup[]>([])
  const groupsLoading = ref(false)
  const groupTreeRef = ref<InstanceType<typeof ElTree>>()
  const activeGroupId = ref<number>()

  const buildGroupTree = (list: DeviceGroup[]): GroupNode[] => {
    const map = new Map<number, GroupNode>()
    list.forEach(item => map.set(item.id, { ...item }))
    const roots: GroupNode[] = []
    list.forEach(item => {
      const node = map.get(item.id)!
      const parent = item.parentId ? map.get(item.parentId) : undefined
      if (parent) {
        ;(parent.children ||= []).push(node)
      } else {
        roots.push(node)
      }
    })
    return roots
  }

  const groupTree = computed<GroupNode[]>(() => buildGroupTree(groups.value))

  const userLabel = (user: SysUser) =>
    `${user.username}${user.nickname ? `（${user.nickname}）` : ''}`

  const fetchUsers = async () => {
    try {
      const res = await userApi.page({ pageNum: 1, pageSize: 100 })
      allUsers.value = res.records || []
    } catch {
      allUsers.value = []
    }
  }

  const fetchGroups = async () => {
    groupsLoading.value = true
    try {
      groups.value = await deviceGroupApi.listAll()
      await nextTick()
      groupTreeRef.value?.setCurrentKey(activeGroupId.value ?? null)
    } catch {
      groups.value = []
    } finally {
      groupsLoading.value = false
    }
  }

  // ---------- 设备列表 ----------
  const query = reactive<DeviceQuery>({ keyword: '', status: undefined })
  const list = ref<Device[]>([])
  const loading = ref(false)
  const pageNum = ref(1)
  const pageSize = ref(20)
  const total = ref(0)

  const buildQuery = (): DeviceQuery => ({
    keyword: query.keyword?.trim() || undefined,
    status: query.status ?? undefined,
    groupId: activeGroupId.value,
    pageNum: pageNum.value,
    pageSize: pageSize.value
  })

  const fetchList = async () => {
    loading.value = true
    try {
      const res = await deviceApi.page(buildQuery())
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
    query.keyword = ''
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

  const selectGroup = (id?: number) => {
    activeGroupId.value = id
    groupTreeRef.value?.setCurrentKey(id ?? null)
    pageNum.value = 1
    fetchList()
  }

  const groupClick = (data: GroupNode) => {
    activeGroupId.value = data.id
    pageNum.value = 1
    fetchList()
  }

  const remove = async (row: Device) => {
    try {
      await deviceApi.remove(row.id)
      ElMessage.success('删除成功')
      if (list.value.length === 1 && pageNum.value > 1) {
        pageNum.value -= 1
      }
      await Promise.all([fetchList(), fetchGroups()])
    } catch {
      // 业务错误已由请求拦截器提示
    }
  }

  const deleteGroup = async (id: number) => {
    try {
      await deviceGroupApi.remove(id)
      ElMessage.success('删除成功')
      if (activeGroupId.value === id) {
        activeGroupId.value = undefined
        pageNum.value = 1
      }
      await Promise.all([fetchGroups(), fetchList()])
    } catch {
      // 业务错误已由请求拦截器提示
    }
  }

  // ---------- MQTT 令牌 ----------
  const tokenDialogVisible = ref(false)
  const tokenTarget = ref<Device | null>(null)
  const tokenValue = ref('')

  const resetToken = async (row: Device) => {
    try {
      tokenValue.value = await deviceApi.resetToken(row.id)
      tokenTarget.value = row
      tokenDialogVisible.value = true
      ElMessage.success('令牌已重置')
    } catch {
      // 业务错误已由请求拦截器提示
    }
  }

  return {
    STATUS_OPTIONS,
    statusOption,
    allUsers,
    groupsLoading,
    groupTreeRef,
    activeGroupId,
    groupTree,
    userLabel,
    fetchUsers,
    fetchGroups,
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
    selectGroup,
    groupClick,
    remove,
    deleteGroup,
    tokenDialogVisible,
    tokenTarget,
    tokenValue,
    resetToken
  }
})
