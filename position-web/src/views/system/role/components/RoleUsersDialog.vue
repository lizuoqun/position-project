<template>
  <el-dialog
    v-model="visible"
    :title="`分配用户 - ${role?.roleName ?? ''}`"
    width="1020px"
    destroy-on-close
  >
    <el-transfer
      v-model="selectedUserIds"
      :data="userOptions"
      :titles="['可选用户', '已选用户']"
      :props="{ key: 'id', label: 'label' }"
      filterable
      filter-placeholder="搜索用户"
    />
    <template #footer>
      <el-button @click="visible = false">取消</el-button>
      <el-button type="primary" :loading="submitting" @click="submit">保存用户</el-button>
    </template>
  </el-dialog>
</template>

<script setup lang="ts">
import { ElMessage } from 'element-plus'
import { roleApi, userApi } from '@/api'
import type { Role, UserOption } from '@/types'

const props = defineProps<{
  role: Role | null
}>()
const visible = defineModel<boolean>({ required: true })

const submitting = ref(false)
const userOptions = ref<UserOption[]>([])
const selectedUserIds = ref<number[]>([])

const loadUsers = async () => {
  if (!props.role) return
  userOptions.value = []
  selectedUserIds.value = []
  try {
    const [userPage, assigned] = await Promise.all([
      userApi.page({ pageNum: 1, pageSize: 100 }),
      roleApi.getUserIds(props.role.id)
    ])
    userOptions.value = (userPage.records || []).map(u => ({
      id: u.id,
      label: `${u.username}${u.nickname ? `（${u.nickname}）` : ''}`
    }))
    selectedUserIds.value = assigned
  } catch {
    userOptions.value = []
    selectedUserIds.value = []
  }
}

watch(visible, val => {
  if (val) loadUsers()
})

const submit = async () => {
  if (!props.role) return
  submitting.value = true
  try {
    await roleApi.assignUsers(props.role.id, selectedUserIds.value)
    ElMessage.success('用户已保存')
    visible.value = false
  } finally {
    submitting.value = false
  }
}
</script>
