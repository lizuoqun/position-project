<template>
  <el-drawer v-model="visible" :title="`分配权限 - ${role?.roleName ?? ''}`" size="420px">
    <div class="mb-3 flex items-center justify-between">
      <span class="text-[#64748b]">勾选该角色可访问的菜单与操作权限</span>
      <el-button link type="primary" @click="toggleCheckAll">全选/取消</el-button>
    </div>
    <el-tree
      ref="permTreeRef"
      :data="permTree"
      :props="treeProps"
      show-checkbox
      node-key="id"
      :default-expand-all="true"
      :check-strictly="false"
      class="mb-4"
    />
    <div class="flex justify-end gap-2">
      <el-button @click="visible = false">取消</el-button>
      <el-button type="primary" :loading="submitting" @click="submit">保存权限</el-button>
    </div>
  </el-drawer>
</template>

<script setup lang="ts">
import { ElMessage } from 'element-plus'
import { roleApi } from '@/api'
import type { PermissionNode, Role, TreeNode } from '@/types'

const props = defineProps<{
  role: Role | null
}>()
const visible = defineModel<boolean>({ required: true })

const submitting = ref(false)
const permTreeRef = ref()
const permTree = ref<TreeNode[]>([])
const allPermIds = ref<number[]>([])
const treeProps = { children: 'children', label: 'label' }

const buildTree = (nodes: PermissionNode[]): TreeNode[] => {
  const map = new Map<number, TreeNode>()
  nodes.forEach(n => map.set(n.id, { id: n.id, label: n.permName }))
  const roots: TreeNode[] = []
  nodes.forEach(n => {
    const node = map.get(n.id)!
    if (n.parentId && n.parentId !== 0 && map.has(n.parentId)) {
      const parent = map.get(n.parentId)!
      ;(parent.children ||= []).push(node)
    } else {
      roots.push(node)
    }
  })
  return roots
}

const loadPermissions = async () => {
  if (!props.role) return
  permTree.value = []
  try {
    const nodes = await roleApi.listPermissions()
    permTree.value = buildTree(nodes)
    allPermIds.value = nodes.map(n => n.id)
    const checked = await roleApi.getPermissionIds(props.role.id)
    await nextTick()
    permTreeRef.value?.setCheckedKeys(checked)
  } catch {
    permTree.value = []
  }
}

watch(visible, val => {
  if (val) loadPermissions()
})

const toggleCheckAll = () => {
  const tree = permTreeRef.value
  if (!tree) return
  const currentlyChecked = tree.getCheckedKeys().length
  tree.setCheckedKeys(currentlyChecked ? [] : allPermIds.value)
}

const submit = async () => {
  if (!props.role || !permTreeRef.value) return
  submitting.value = true
  try {
    // 提交全选 + 半选的父节点，保证父菜单权限也写入（后端按全量覆盖）
    const ids = [
      ...(permTreeRef.value.getCheckedKeys() as number[]),
      ...(permTreeRef.value.getHalfCheckedKeys() as number[])
    ]
    await roleApi.assignPermissions(props.role.id, { ids })
    ElMessage.success('权限已保存')
    visible.value = false
  } finally {
    submitting.value = false
  }
}
</script>
