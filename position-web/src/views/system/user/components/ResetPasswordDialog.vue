<template>
  <el-dialog v-model="visible" title="重置密码" width="440px" destroy-on-close>
    <p class="mb-3 text-[#64748b]">为用户「{{ user?.nickname || user?.username }}」设置新密码</p>
    <el-form ref="formRef" :model="form" :rules="rules" label-width="90px">
      <el-form-item label="新密码" prop="password">
        <el-input
          v-model="form.password"
          type="password"
          show-password
          placeholder="6~64 位"
          maxlength="64"
        />
      </el-form-item>
      <el-form-item label="确认密码" prop="confirmPassword">
        <el-input
          v-model="form.confirmPassword"
          type="password"
          show-password
          placeholder="再次输入新密码"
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
import type { SysUser } from '@/types'

const props = defineProps<{
  user: SysUser | null
}>()
const visible = defineModel<boolean>({ required: true })

const submitting = ref(false)
const formRef = ref<FormInstance>()
const form = reactive({ password: '', confirmPassword: '' })
const rules = {
  password: [{ required: true, min: 6, message: '密码至少 6 位', trigger: 'blur' }],
  confirmPassword: [
    { required: true, message: '请再次输入新密码', trigger: 'blur' },
    {
      validator: (_rule: unknown, value: string, callback: (e?: Error) => void) => {
        if (value !== form.password) callback(new Error('两次输入的密码不一致'))
        else callback()
      },
      trigger: 'blur'
    }
  ]
}

watch(visible, val => {
  if (!val) return
  form.password = ''
  form.confirmPassword = ''
  nextTick(() => formRef.value?.clearValidate())
})

const submit = async () => {
  try {
    await formRef.value?.validate()
  } catch {
    return
  }
  if (!props.user) return
  submitting.value = true
  try {
    await userApi.resetPassword(props.user.id, form.password)
    ElMessage.success('密码已重置')
    visible.value = false
  } finally {
    submitting.value = false
  }
}
</script>
