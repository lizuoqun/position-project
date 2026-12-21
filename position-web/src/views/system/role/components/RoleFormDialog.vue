<template>
  <el-dialog
    v-model="visible"
    :title="role ? '编辑角色' : '新增角色'"
    width="500px"
    destroy-on-close
  >
    <el-form ref="formRef" :model="form" :rules="rules" label-width="90px">
      <el-form-item label="角色名称" prop="roleName">
        <el-input v-model="form.roleName" placeholder="如：运维人员" maxlength="64" />
      </el-form-item>
      <el-form-item label="角色标识" prop="roleCode">
        <el-input
          v-model="form.roleCode"
          placeholder="如：OPERATOR（大写字母/数字/下划线）"
          maxlength="64"
          :disabled="form.roleCode === 'SUPER_ADMIN'"
        />
      </el-form-item>
      <el-form-item label="排序">
        <el-input-number v-model="form.sort" :min="0" :max="9999" />
      </el-form-item>
      <el-form-item label="状态">
        <el-select v-model="form.status" class="w-full!">
          <el-option label="正常" :value="1" />
          <el-option label="停用" :value="0" />
        </el-select>
      </el-form-item>
      <el-form-item label="备注">
        <el-input
          v-model="form.remark"
          type="textarea"
          :rows="2"
          maxlength="255"
          placeholder="选填"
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
import { roleApi } from '@/api'
import type { Role, RoleSaveData } from '@/types'

const props = defineProps<{
  /** 传入角色为编辑，空为新增 */
  role: Role | null
}>()
const visible = defineModel<boolean>({ required: true })
const emit = defineEmits<{ success: [] }>()

const submitting = ref(false)
const formRef = ref<FormInstance>()
const form = reactive<RoleSaveData>({ roleName: '', roleCode: '', sort: 0, status: 1, remark: '' })
const rules = {
  roleName: [{ required: true, message: '请输入角色名称', trigger: 'blur' }],
  roleCode: [
    { required: true, message: '请输入角色标识', trigger: 'blur' },
    { pattern: /^[A-Za-z0-9_]+$/, message: '只能字母、数字、下划线（自动转大写）', trigger: 'blur' }
  ]
}

watch(visible, val => {
  if (!val) return
  form.id = props.role?.id
  form.roleName = props.role?.roleName ?? ''
  form.roleCode = props.role?.roleCode ?? ''
  form.sort = props.role?.sort ?? 0
  form.status = props.role?.status ?? 1
  form.remark = props.role?.remark ?? ''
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
    if (props.role) {
      await roleApi.update(props.role.id, form)
      ElMessage.success('修改成功')
    } else {
      await roleApi.create(form)
      ElMessage.success('新增成功')
    }
    visible.value = false
    emit('success')
  } finally {
    submitting.value = false
  }
}
</script>
