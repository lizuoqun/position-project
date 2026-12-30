<template>
  <el-dialog
    v-model="visible"
    :title="config ? '编辑配置' : '新增配置'"
    width="560px"
    destroy-on-close
  >
    <el-form ref="formRef" :model="form" :rules="rules" label-width="90px">
      <el-form-item label="配置键" prop="configKey">
        <el-input
          v-model="form.configKey"
          placeholder="如：login.max-fail-count"
          maxlength="128"
          :disabled="isSystemConfig"
        >
          <template #prefix>
            <span class="text-[#94a3b8]">key</span>
          </template>
        </el-input>
        <div v-if="isSystemConfig" class="mt-1 text-xs text-[#94a3b8]">
          内置配置的配置键不可修改，仅可调整配置值与其它属性
        </div>
        <div v-else class="mt-1 text-xs text-[#94a3b8]">
          小写字母开头，仅支持小写字母、数字、点(.)、下划线(_)、中划线(-)
        </div>
      </el-form-item>
      <el-form-item label="配置名称" prop="configName">
        <el-input v-model="form.configName" placeholder="如：登录失败锁定次数" maxlength="128" />
      </el-form-item>
      <el-form-item label="值类型" prop="valueType">
        <el-radio-group v-model="form.valueType">
          <el-radio-button v-for="item in VALUE_TYPE_OPTIONS" :key="item.value" :value="item.value">
            {{ item.label }}
          </el-radio-button>
        </el-radio-group>
      </el-form-item>
      <el-form-item label="配置值" prop="configValue">
        <el-select
          v-if="form.valueType === 'BOOLEAN'"
          v-model="form.configValue"
          class="w-full!"
          placeholder="请选择"
        >
          <el-option label="true（是 / 开启）" value="true" />
          <el-option label="false（否 / 关闭）" value="false" />
        </el-select>
        <el-input
          v-else-if="form.valueType === 'JSON'"
          v-model="form.configValue"
          type="textarea"
          :rows="3"
          maxlength="512"
          show-word-limit
          placeholder='请输入合法 JSON，如：{"a":1}'
        />
        <el-input
          v-else
          v-model="form.configValue"
          :placeholder="form.valueType === 'NUMBER' ? '请输入数字，如：30' : '请输入字符串值'"
          maxlength="512"
          clearable
        />
      </el-form-item>
      <el-form-item label="配置分组" prop="configGroup">
        <el-select
          v-model="form.configGroup"
          class="w-full!"
          filterable
          allow-create
          default-first-option
          placeholder="选择或输入分组"
        >
          <el-option v-for="group in CONFIG_GROUPS" :key="group" :label="group" :value="group" />
        </el-select>
      </el-form-item>
      <el-form-item label="状态">
        <el-select v-model="form.status" class="w-full!">
          <el-option label="启用" :value="1" />
          <el-option label="停用（代码读取走默认值）" :value="0" />
        </el-select>
      </el-form-item>
      <el-form-item label="备注">
        <el-input
          v-model="form.remark"
          type="textarea"
          :rows="2"
          maxlength="255"
          placeholder="选填，说明配置的含义与取值范围"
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
import type { FormInstance, FormRules } from 'element-plus'
import { configApi } from '@/api'
import type { ConfigSaveData, ConfigValueType, SysConfig } from '@/types'
import { CONFIG_GROUPS, VALUE_TYPE_OPTIONS } from '../configMeta'

const props = defineProps<{
  /** 传入配置为编辑，空为新增 */
  config: SysConfig | null
}>()
const visible = defineModel<boolean>({ required: true })
const emit = defineEmits<{ success: [] }>()

const submitting = ref(false)
const formRef = ref<FormInstance>()
const form = reactive<ConfigSaveData>({
  configKey: '',
  configName: '',
  configValue: '',
  valueType: 'STRING',
  configGroup: '系统',
  status: 1,
  remark: ''
})

const isSystemConfig = computed(() => !!props.config?.isSystem)

const validateValue = (_rule: unknown, value: string, callback: (error?: Error) => void) => {
  const raw = (value ?? '').trim()
  if (!raw) {
    callback(new Error('请输入配置值'))
    return
  }
  if (form.valueType === 'NUMBER' && !/^-?\d+(\.\d+)?$/.test(raw)) {
    callback(new Error('配置值必须为数字'))
    return
  }
  if (form.valueType === 'BOOLEAN' && raw !== 'true' && raw !== 'false') {
    callback(new Error('配置值必须为 true 或 false'))
    return
  }
  if (form.valueType === 'JSON') {
    try {
      JSON.parse(raw)
    } catch {
      callback(new Error('配置值必须为合法的 JSON'))
      return
    }
  }
  callback()
}

const rules: FormRules = {
  configKey: [
    { required: true, message: '请输入配置键', trigger: 'blur' },
    {
      pattern: /^[a-z][a-z0-9._-]{1,127}$/,
      message: '小写字母开头，仅支持小写字母、数字、点、下划线、中划线，长度 2-128 位',
      trigger: 'blur'
    }
  ],
  configName: [{ required: true, message: '请输入配置名称', trigger: 'blur' }],
  valueType: [{ required: true, message: '请选择值类型', trigger: 'change' }],
  configValue: [{ validator: validateValue, trigger: ['blur', 'change'] }]
}

watch(
  () => form.valueType,
  (type: ConfigValueType) => {
    if (type === 'BOOLEAN' && form.configValue !== 'true' && form.configValue !== 'false') {
      form.configValue = 'true'
    }
    nextTick(() => formRef.value?.clearValidate('configValue'))
  }
)

watch(visible, val => {
  if (!val) return
  const row = props.config
  form.id = row?.id
  form.configKey = row?.configKey ?? ''
  form.configName = row?.configName ?? ''
  form.configValue = row?.configValue ?? ''
  form.valueType = row?.valueType ?? 'STRING'
  form.configGroup = row?.configGroup ?? '系统'
  form.status = row?.status ?? 1
  form.remark = row?.remark ?? ''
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
    if (props.config) {
      await configApi.update(props.config.id, form)
      ElMessage.success('修改成功')
    } else {
      await configApi.create(form)
      ElMessage.success('新增成功')
    }
    visible.value = false
    emit('success')
  } finally {
    submitting.value = false
  }
}
</script>
