<template>
  <el-dialog
    v-model="visible"
    :title="group ? '编辑分组' : '新增分组'"
    width="480px"
    destroy-on-close
  >
    <el-form ref="formRef" :model="form" :rules="rules" label-width="90px">
      <el-form-item label="分组名称" prop="groupName">
        <el-input v-model="form.groupName" placeholder="如：华东车队" maxlength="128" />
      </el-form-item>
      <el-form-item label="上级分组" prop="parentId">
        <el-tree-select
          v-model="form.parentId"
          :data="groupParentOptions"
          :props="{ value: 'id', label: 'groupName', children: 'children' }"
          check-strictly
          default-expand-all
          :render-after-expand="false"
          class="w-full!"
        />
      </el-form-item>
      <el-form-item v-if="userStore.isAdmin" label="所属用户" prop="ownerId">
        <el-select v-model="form.ownerId" placeholder="选填" clearable filterable class="w-full!">
          <el-option
            v-for="user in allUsers"
            :key="user.id"
            :label="userLabel(user)"
            :value="user.id"
          />
        </el-select>
      </el-form-item>
      <el-form-item label="排序" prop="sort">
        <el-input-number v-model="form.sort" :min="0" :max="9999" />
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
import { deviceGroupApi } from '@/api'
import { useDeviceStore } from '@/stores/device'
import { useUserStore } from '@/stores/user'
import type { DeviceGroup, DeviceGroupSaveData, GroupNode } from '@/types'

const props = defineProps<{
  /** 传入分组为编辑，空为新增 */
  group: DeviceGroup | null
}>()
const visible = defineModel<boolean>({ required: true })
const emit = defineEmits<{ success: [] }>()

const store = useDeviceStore()
const userStore = useUserStore()
const { allUsers, groupTree } = storeToRefs(store)
const { userLabel } = store

const submitting = ref(false)
const formRef = ref<FormInstance>()
const form = reactive<DeviceGroupSaveData>({
  groupName: '',
  parentId: 0,
  ownerId: undefined,
  sort: 0
})
const rules = {
  groupName: [{ required: true, message: '请输入分组名称', trigger: 'blur' }]
}

const removeSubtree = (nodes: GroupNode[], id: number): GroupNode[] =>
  nodes
    .filter(n => n.id !== id)
    .map(n => ({
      ...n,
      children: n.children ? removeSubtree(n.children, id) : undefined
    }))

const groupParentOptions = computed(() => {
  let nodes = groupTree.value
  if (props.group?.id != null) {
    nodes = removeSubtree(nodes, props.group.id)
  }
  return [{ id: 0, groupName: '顶级（无分组）', children: nodes }]
})

watch(visible, val => {
  if (!val) return
  form.id = props.group?.id
  form.groupName = props.group?.groupName ?? ''
  form.parentId = props.group?.parentId ?? 0
  form.ownerId = props.group?.ownerId ?? undefined
  form.sort = props.group?.sort ?? 0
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
    const payload: DeviceGroupSaveData = {
      groupName: form.groupName.trim(),
      parentId: form.parentId ?? 0,
      ownerId: form.ownerId || undefined,
      sort: form.sort ?? 0
    }
    if (props.group) {
      await deviceGroupApi.update(props.group.id, payload)
      ElMessage.success('修改成功')
    } else {
      await deviceGroupApi.create(payload)
      ElMessage.success('新增成功')
    }
    visible.value = false
    emit('success')
  } finally {
    submitting.value = false
  }
}
</script>
