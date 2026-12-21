<template>
  <el-dialog
    v-model="visible"
    :title="dictData ? '编辑字典项' : '新增字典项'"
    width="520px"
    destroy-on-close
  >
    <el-form ref="formRef" :model="form" :rules="rules" label-width="100px">
      <el-form-item label="字典类型" prop="dictType">
        <el-select v-model="form.dictType" class="w-full!" filterable>
          <el-option
            v-for="item in allTypes"
            :key="item.id"
            :label="`${item.dictName}（${item.dictType}）`"
            :value="item.dictType"
          />
        </el-select>
      </el-form-item>
      <el-form-item label="字典值" prop="dictValue">
        <el-input v-model="form.dictValue" placeholder="如：1" maxlength="64" />
      </el-form-item>
      <el-form-item label="显示文本" prop="dictLabel">
        <el-input v-model="form.dictLabel" placeholder="如：在线" maxlength="128" />
      </el-form-item>
      <el-form-item label="排序">
        <el-input-number v-model="form.dictSort" :min="0" :max="9999" />
      </el-form-item>
      <el-form-item label="样式类">
        <el-select v-model="form.cssClass" placeholder="默认（无着色）" clearable class="w-full!">
          <el-option label="success（成功/绿）" value="success" />
          <el-option label="danger（危险/红）" value="danger" />
          <el-option label="warning（警告/橙）" value="warning" />
          <el-option label="info（信息/灰）" value="info" />
          <el-option label="primary（主色/蓝）" value="primary" />
        </el-select>
      </el-form-item>
      <el-form-item label="设为默认">
        <el-switch v-model="form.isDefault" :active-value="1" :inactive-value="0" />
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
import type { DictData, DictDataSaveData, DictType } from '@/types'

const props = defineProps<{
  /** 传入字典项为编辑，空为新增 */
  dictData: DictData | null
  /** 新增时默认归属的字典类型 */
  defaultDictType?: string
  allTypes: DictType[]
}>()
const visible = defineModel<boolean>({ required: true })
const emit = defineEmits<{ success: [] }>()

const submitting = ref(false)
const formRef = ref<FormInstance>()
const form = reactive<DictDataSaveData>({
  dictType: '',
  dictValue: '',
  dictLabel: '',
  dictSort: 0,
  cssClass: '',
  isDefault: 0,
  status: 1,
  remark: ''
})
const rules = {
  dictType: [{ required: true, message: '请选择字典类型', trigger: 'change' }],
  dictValue: [{ required: true, message: '请输入字典值', trigger: 'blur' }],
  dictLabel: [{ required: true, message: '请输入显示文本', trigger: 'blur' }]
}

watch(visible, val => {
  if (!val) return
  form.id = props.dictData?.id
  form.dictType = props.dictData?.dictType ?? props.defaultDictType ?? ''
  form.dictValue = props.dictData?.dictValue ?? ''
  form.dictLabel = props.dictData?.dictLabel ?? ''
  form.dictSort = props.dictData?.dictSort ?? 0
  form.cssClass = props.dictData?.cssClass ?? ''
  form.isDefault = props.dictData?.isDefault ?? 0
  form.status = props.dictData?.status ?? 1
  form.remark = props.dictData?.remark ?? ''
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
    if (props.dictData) {
      await dictApi.updateData(props.dictData.id, form)
      ElMessage.success('修改成功')
    } else {
      await dictApi.createData(form)
      ElMessage.success('新增成功')
    }
    visible.value = false
    emit('success')
  } finally {
    submitting.value = false
  }
}
</script>
