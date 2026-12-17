import { defineStore } from 'pinia'
import { computed, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { permissionApi } from '@/api'
import type { PermTreeNode, SysPermission } from '@/types'

export const useSystemPermissionStore = defineStore('systemPermission', () => {
  const query = reactive<{ permName?: string; permType?: number; status?: number }>({})
  const applied = reactive<{ permName?: string; permType?: number; status?: number }>({})

  const loading = ref(false)
  const tree = ref<PermTreeNode[]>([])
  const tableKey = ref(0)

  const buildTree = (list: SysPermission[]): PermTreeNode[] => {
    const map = new Map<number, PermTreeNode>()
    list.forEach(item => map.set(item.id, { ...item }))
    const roots: PermTreeNode[] = []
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

  const filterTree = (
    nodes: PermTreeNode[],
    keyword: string,
    permType?: number,
    status?: number
  ): PermTreeNode[] => {
    const result: PermTreeNode[] = []
    for (const node of nodes) {
      const children = node.children ? filterTree(node.children, keyword, permType, status) : []
      const hit =
        (!keyword || node.permName.includes(keyword) || (node.permCode || '').includes(keyword)) &&
        (permType == null || node.permType === permType) &&
        (status == null || node.status === status)
      if (hit || children.length > 0) {
        result.push({ ...node, children: children.length > 0 ? children : undefined })
      }
    }
    return result
  }

  const displayTree = computed<PermTreeNode[]>(() =>
    filterTree(tree.value, applied.permName?.trim() || '', applied.permType, applied.status)
  )

  const fetchList = async () => {
    loading.value = true
    try {
      const list = await permissionApi.listAll()
      tree.value = buildTree(list || [])
      tableKey.value++
    } catch {
      tree.value = []
    } finally {
      loading.value = false
    }
  }

  const search = () => {
    applied.permName = query.permName
    applied.permType = query.permType
    applied.status = query.status
    tableKey.value++
  }

  const reset = () => {
    query.permName = ''
    query.permType = undefined
    query.status = undefined
    applied.permName = ''
    applied.permType = undefined
    applied.status = undefined
    tableKey.value++
  }

  const typeLabel = (type: number) => (type === 1 ? '目录' : type === 2 ? '菜单' : '按钮')

  const typeTag = (type: number): 'warning' | 'success' | 'info' =>
    type === 1 ? 'warning' : type === 2 ? 'success' : 'info'

  const remove = async (id: number) => {
    await permissionApi.remove(id)
    ElMessage.success('删除成功')
    await fetchList()
  }

  const toggleStatus = async (row: SysPermission, val: boolean) => {
    const target = val ? 1 : 0
    try {
      await permissionApi.changeStatus(row.id, target)
      row.status = target
      ElMessage.success(target === 1 ? '已启用' : '已停用')
    } catch {
      await fetchList()
    }
  }

  return {
    query,
    loading,
    tree,
    tableKey,
    displayTree,
    fetchList,
    search,
    reset,
    typeLabel,
    typeTag,
    remove,
    toggleStatus
  }
})
