<template>
  <el-dialog
    v-model="visible"
    :title="dictType ? '编辑字典类型' : '新增字典类型'"
    width="480px"
    destroy-on-close
  >
    <el-form ref="formRef" :model="form" :rules="rules" label-width="100px">
      <el-form-item label="字典名称" prop="dictName">
        <el-input v-model="form.dictName" placeholder="如：设备状态" maxlength="128" />
      </el-form-item>
      <el-form-item label="类型标识" prop="dictType">
        <el-input v-model="form.dictType" placeholder="如：device_status" maxlength="128" />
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
import { dictApi } from '@/api'
import type { DictType, DictTypeSaveData } from '@/types'

const props = defineProps<{
  /** 传入字典类型为编辑，空为新增 */
  dictType: DictType | null
}>()
const visible = defineModel<boolean>({ required: true })
const emit = defineEmits<{ success: [] }>()

const submitting = ref(false)
const formRef = ref<FormInstance>()
const form = reactive<DictTypeSaveData>({
  dictName: '',
  dictType: '',
  status: 1,
  remark: ''
})
const rules = {
  dictName: [{ required: true, message: '请输入字典名称', trigger: 'blur' }],
  dictType: [{ required: true, message: '请输入字典类型标识', trigger: 'blur' }]
}

watch(visible, val => {
  if (!val) return
  form.id = props.dictType?.id
  form.dictName = props.dictType?.dictName ?? ''
  form.dictType = props.dictType?.dictType ?? ''
  form.status = props.dictType?.status ?? 1
  form.remark = props.dictType?.remark ?? ''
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
    if (props.dictType) {
      await dictApi.updateType(props.dictType.id, form)
      ElMessage.success('修改成功')
    } else {
      await dictApi.createType(form)
      ElMessage.success('新增成功')
    }
    visible.value = false
    emit('success')
  } finally {
    submitting.value = false
  }
}
</script>
