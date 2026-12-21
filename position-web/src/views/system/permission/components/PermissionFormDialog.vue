<template>
  <el-dialog
    v-model="visible"
    :title="formMode === 'create' ? '新增权限' : '编辑权限'"
    width="560px"
    destroy-on-close
  >
    <el-form ref="formRef" :model="form" :rules="rules" label-width="90px">
      <el-form-item label="上级权限">
        <el-tree-select
          v-model="form.parentId"
          :data="parentOptions"
          :props="{ value: 'id', label: 'permName', children: 'children' }"
          check-strictly
          default-expand-all
          :render-after-expand="false"
          placeholder="顶级（无上级）"
          class="w-full!"
        />
      </el-form-item>
      <el-form-item label="权限名称" prop="permName">
        <el-input v-model="form.permName" placeholder="如：设备列表" maxlength="64" />
      </el-form-item>
      <el-form-item label="权限类型" prop="permType">
        <el-radio-group v-model="form.permType">
          <el-radio-button :value="1">目录</el-radio-button>
          <el-radio-button :value="2">菜单</el-radio-button>
          <el-radio-button :value="3">按钮</el-radio-button>
        </el-radio-group>
      </el-form-item>
      <el-form-item label="权限标识">
        <el-input
          v-model="form.permCode"
          placeholder="如：device:add（菜单/按钮填写）"
          maxlength="128"
        />
      </el-form-item>
      <el-form-item label="路由路径">
        <el-input v-model="form.path" placeholder="如：/device/list（目录/菜单填写）" />
      </el-form-item>
      <el-form-item label="组件路径">
        <el-input v-model="form.component" placeholder="选填，前端组件路径" />
      </el-form-item>
      <el-form-item label="菜单图标">
        <el-input v-model="form.icon" placeholder="选填，如：device" maxlength="64" />
      </el-form-item>
      <el-form-item label="排序">
        <el-input-number v-model="form.sort" :min="0" :max="9999" />
      </el-form-item>
      <el-form-item label="是否显示">
        <el-switch v-model="form.visible" :active-value="1" :inactive-value="0" />
      </el-form-item>
      <el-form-item label="状态">
        <el-select v-model="form.status" class="w-full!">
          <el-option label="正常" :value="1" />
          <el-option label="停用" :value="0" />
        </el-select>
      </el-form-item>
    </el-form>
    <template #footer>
      <el-button @click="visible = false">取消</el-button>
      <el-button type="primary" :loading="submitting" @click="submit">确定</el-button>
    </template>
  </el-dialog>
</template>

<script setup lang="ts">
import { ElMessage } from 'element-plus'
import type { FormInstance } from 'element-plus'
import { permissionApi } from '@/api'
import { useSystemPermissionStore } from '@/stores/systemPermission'
import type { PermissionSaveData, PermTreeNode, SysPermission } from '@/types'

const props = defineProps<{
  /** 传入权限为编辑，空为新增 */
  permission: SysPermission | null
  /** 新增子级时的上级权限 */
  parent: PermTreeNode | null
}>()
const visible = defineModel<boolean>({ required: true })
const emit = defineEmits<{ success: [] }>()

const store = useSystemPermissionStore()
const { tree } = storeToRefs(store)

const formMode = ref<'create' | 'edit'>('create')
const submitting = ref(false)
const formRef = ref<FormInstance>()
const form = reactive<PermissionSaveData>({
  parentId: 0,
  permName: '',
  permType: 1,
  permCode: '',
  path: '',
  component: '',
  icon: '',
  sort: 0,
  visible: 1,
  status: 1
})

const rules = {
  permName: [{ required: true, message: '请输入权限名称', trigger: 'blur' }],
  permType: [{ required: true, message: '请选择权限类型', trigger: 'change' }]
}

const removeSubtree = (nodes: PermTreeNode[], id: number): PermTreeNode[] =>
  nodes
    .filter(n => n.id !== id)
    .map(n => ({
      ...n,
      children: n.children ? removeSubtree(n.children, id) : undefined
    }))

/** 上级权限选项：顶级节点 + 整棵权限树（编辑时排除自身及子孙，避免成环） */
const parentOptions = computed(() => {
  let nodes = tree.value
  if (formMode.value === 'edit' && form.id != null) {
    nodes = removeSubtree(nodes, form.id)
  }
  return [{ id: 0, permName: '顶级（无上级）', children: nodes }]
})

const resetForm = () => {
  form.id = undefined
  form.parentId = 0
  form.permName = ''
  form.permType = 1
  form.permCode = ''
  form.path = ''
  form.component = ''
  form.icon = ''
  form.sort = 0
  form.visible = 1
  form.status = 1
}

watch(visible, val => {
  if (!val) return
  const row = props.permission
  const parent = props.parent
  resetForm()
  if (row) {
    formMode.value = 'edit'
    form.id = row.id
    form.parentId = row.parentId ?? 0
    form.permName = row.permName
    form.permType = row.permType
    form.permCode = row.permCode ?? ''
    form.path = row.path ?? ''
    form.component = row.component ?? ''
    form.icon = row.icon ?? ''
    form.sort = row.sort ?? 0
    form.visible = row.visible ?? 1
    form.status = row.status ?? 1
  } else {
    formMode.value = 'create'
    if (parent) {
      form.parentId = parent.id
      // 目录下默认建菜单，菜单下默认建按钮，方便连续录入
      form.permType = parent.permType === 1 ? 2 : 3
    }
  }
  nextTick(() => formRef.value?.clearValidate())
})

const submit = async () => {
  try {
    await formRef.value?.validate()
  } catch {
    return
  }
  submitting.value = true
  try {
    if (formMode.value === 'create') {
      await permissionApi.create(form)
      ElMessage.success('新增成功')
    } else {
      await permissionApi.update(form.id!, form)
      ElMessage.success('修改成功')
    }
    visible.value = false
    emit('success')
  } finally {
    submitting.value = false
  }
}
</script>
