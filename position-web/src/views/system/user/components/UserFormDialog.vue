<template>
  <el-dialog
    v-model="visible"
    :title="user ? '编辑用户' : '新增用户'"
    width="520px"
    destroy-on-close
  >
    <el-form ref="formRef" :model="form" :rules="rules" label-width="90px">
      <el-form-item label="登录账号" prop="username">
        <el-input
          v-model="form.username"
          placeholder="字母、数字、下划线、连字符"
          maxlength="64"
          :disabled="!!user"
        />
      </el-form-item>
      <el-form-item label="昵称" prop="nickname">
        <el-input v-model="form.nickname" placeholder="显示名称" maxlength="64" />
      </el-form-item>
      <el-form-item label="手机号" prop="phone">
        <el-input v-model="form.phone" placeholder="选填" maxlength="20" />
      </el-form-item>
      <el-form-item label="邮箱" prop="email">
        <el-input v-model="form.email" placeholder="选填" maxlength="128" />
      </el-form-item>
      <el-form-item label="头像" prop="avatar">
        <AvatarUpload v-model="form.avatar" :size="64" />
      </el-form-item>
      <el-form-item label="状态">
        <el-select v-model="form.status" class="w-full!">
          <el-option label="正常" :value="1" />
          <el-option label="禁用" :value="0" />
        </el-select>
      </el-form-item>
      <el-form-item v-if="!user" label="初始密码" prop="password">
        <el-input
          v-model="form.password"
          type="password"
          show-password
          placeholder="至少 6 位"
          maxlength="64"
        />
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
import { userApi } from '@/api'
import AvatarUpload from '@/components/AvatarUpload.vue'
import type { SysUser, UserSaveData } from '@/types'

const props = defineProps<{
  /** 传入用户为编辑，空为新增 */
  user: SysUser | null
}>()
const visible = defineModel<boolean>({ required: true })
const emit = defineEmits<{ success: [] }>()

const submitting = ref(false)
const formRef = ref<FormInstance>()
const form = reactive<UserSaveData>({
  username: '',
  nickname: '',
  phone: '',
  email: '',
  avatar: '',
  status: 1,
  password: ''
})
const rules = {
  username: [
    { required: true, message: '请输入登录账号', trigger: 'blur' },
    { pattern: /^[A-Za-z0-9_.-]+$/, message: '仅支持字母、数字、_ . -', trigger: 'blur' }
  ],
  password: [{ required: true, message: '请输入初始密码', trigger: 'blur' }]
}

watch(visible, val => {
  if (!val) return
  form.id = props.user?.id
  form.username = props.user?.username ?? ''
  form.nickname = props.user?.nickname ?? ''
  form.phone = props.user?.phone ?? ''
  form.email = props.user?.email ?? ''
  form.avatar = props.user?.avatar ?? ''
  form.status = props.user?.status ?? 1
  form.password = ''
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
    if (props.user) {
      await userApi.update(props.user.id, form)
      ElMessage.success('修改成功')
    } else {
      await userApi.create(form)
      ElMessage.success('新增成功')
    }
    visible.value = false
    emit('success')
  } finally {
    submitting.value = false
  }
}
</script>
