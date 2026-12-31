<template>
  <el-dialog
    v-model="visible"
    :title="rule ? '编辑告警规则' : '新增告警规则'"
    width="560px"
    destroy-on-close
  >
    <el-form ref="formRef" :model="ruleForm" :rules="rules" label-width="100px">
      <el-form-item label="规则名称" prop="ruleName">
        <el-input v-model="ruleForm.ruleName" placeholder="请输入规则名称" maxlength="128" />
      </el-form-item>
      <el-form-item v-if="isAdmin" label="所属用户" prop="userId">
        <el-select
          v-model="ruleForm.userId"
          placeholder="请选择所属用户"
          filterable
          class="w-full!"
        >
          <el-option
            v-for="user in userOptions"
            :key="user.id"
            :label="user.label"
            :value="user.id"
          />
        </el-select>
      </el-form-item>
      <el-form-item label="告警类型" prop="alertType">
        <el-select v-model="ruleForm.alertType" class="w-full!">
          <el-option
            v-for="item in ALERT_TYPES"
            :key="item.value"
            :label="item.label"
            :value="item.value"
          />
        </el-select>
      </el-form-item>
      <el-form-item label="阈值">
        <el-input-number
          v-model="ruleForm.threshold"
          :min="0"
          :precision="2"
          :step="1"
          class="w-full!"
          controls-position="right"
        />
        <span class="ml-3 text-[#94a3b8]">{{ thresholdHint }}</span>
      </el-form-item>
      <el-form-item label="设备范围" prop="deviceScope">
        <el-radio-group v-model="ruleForm.deviceScope">
          <el-radio-button :value="1">全部设备</el-radio-button>
          <el-radio-button :value="2">指定设备</el-radio-button>
        </el-radio-group>
      </el-form-item>
      <el-form-item v-if="ruleForm.deviceScope === 2" label="指定设备" prop="deviceIds">
        <el-select
          v-model="selectedDeviceIds"
          multiple
          filterable
          collapse-tags
          collapse-tags-tooltip
          placeholder="请选择设备"
          class="w-full!"
        >
          <el-option v-for="d in deviceOptions" :key="d.id" :label="d.label" :value="d.id" />
        </el-select>
      </el-form-item>
      <el-form-item label="通知方式">
        <el-select
          v-model="selectedNoticeWays"
          multiple
          collapse-tags
          collapse-tags-tooltip
          placeholder="可留空"
          class="w-full!"
        >
          <el-option label="站内信" value="station" />
          <el-option label="短信" value="sms" />
          <el-option label="邮件" value="email" />
        </el-select>
      </el-form-item>
      <el-form-item label="状态">
        <el-switch v-model="ruleForm.status" :active-value="1" :inactive-value="0" />
        <span class="ml-3 text-[#94a3b8]">停用后该规则不生效</span>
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
import { alertRuleApi } from '@/api'
import { useUserStore } from '@/stores/user'
import type { AlertRule, AlertRuleSaveData } from '@/types'
import { ALERT_TYPES } from '../alertMeta'

const props = defineProps<{
  /** 传入规则为编辑，空为新增 */
  rule: AlertRule | null
  deviceOptions: { id: number; label: string }[]
  userOptions: { id: number; label: string }[]
}>()
const visible = defineModel<boolean>({ required: true })
const emit = defineEmits<{ success: [] }>()

const userStore = useUserStore()
const isAdmin = computed(() => userStore.isAdmin)

const submitting = ref(false)
const formRef = ref<FormInstance>()
const ruleForm = reactive<AlertRuleSaveData>({
  userId: 0,
  ruleName: '',
  alertType: 1,
  threshold: undefined,
  deviceScope: 1,
  deviceIds: undefined,
  noticeWay: undefined,
  status: 1
})
const selectedDeviceIds = ref<number[]>([])
const selectedNoticeWays = ref<string[]>([])

/** 阈值单位随告警类型变化：离线/静止超时为分钟 */
const thresholdHint = computed(() => {
  if (ruleForm.alertType === 1) return '离线时长 分钟，可留空'
  if (ruleForm.alertType === 2) return '超速 km/h，可留空'
  if (ruleForm.alertType === 4) return '连续静止时长 分钟，可留空'
  if (ruleForm.alertType === 5) return '低电量 %，可留空'
  return '按告警类型填写阈值，可留空'
})

const rules = {
  ruleName: [{ required: true, message: '请输入规则名称', trigger: 'blur' }],
  userId: [
    {
      validator: (_rule: unknown, value: number | undefined, callback: (e?: Error) => void) => {
        if (isAdmin.value && !value) {
          callback(new Error('请选择所属用户'))
        } else {
          callback()
        }
      },
      trigger: 'change'
    }
  ],
  alertType: [{ required: true, message: '请选择告警类型', trigger: 'change' }],
  deviceScope: [{ required: true, message: '请选择设备范围', trigger: 'change' }],
  deviceIds: [
    {
      validator: (_rule: unknown, _value: unknown, callback: (e?: Error) => void) => {
        if (ruleForm.deviceScope === 2 && !selectedDeviceIds.value.length) {
          callback(new Error('请至少选择一台设备'))
        } else {
          callback()
        }
      },
      trigger: 'change'
    }
  ]
}

const fillForm = (rule: AlertRule | null) => {
  ruleForm.id = rule?.id
  ruleForm.userId = rule?.userId ?? props.userOptions[0]?.id ?? userStore.userInfo.id ?? 0
  ruleForm.ruleName = rule?.ruleName ?? ''
  ruleForm.alertType = rule?.alertType ?? 1
  ruleForm.threshold = rule?.threshold ?? undefined
  ruleForm.deviceScope = rule?.deviceScope ?? 1
  ruleForm.noticeWay = rule?.noticeWay ?? undefined
  ruleForm.status = rule?.status ?? 1

  selectedDeviceIds.value = []
  if (rule?.deviceScope === 2 && rule.deviceIds) {
    try {
      const parsed = JSON.parse(rule.deviceIds)
      if (Array.isArray(parsed))
        selectedDeviceIds.value = parsed.map(v => Number(v)).filter(Boolean)
    } catch {
      selectedDeviceIds.value = []
    }
  }
  selectedNoticeWays.value = rule?.noticeWay ? rule.noticeWay.split(',').filter(Boolean) : []
}

watch(visible, val => {
  if (!val) return
  fillForm(props.rule)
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
    const payload: AlertRuleSaveData = {
      ruleName: ruleForm.ruleName.trim(),
      userId: ruleForm.userId,
      alertType: ruleForm.alertType,
      threshold: ruleForm.threshold != null ? Number(ruleForm.threshold) : undefined,
      deviceScope: ruleForm.deviceScope,
      deviceIds: ruleForm.deviceScope === 2 ? JSON.stringify(selectedDeviceIds.value) : undefined,
      noticeWay: selectedNoticeWays.value.length ? selectedNoticeWays.value.join(',') : undefined,
      status: ruleForm.status
    }
    if (props.rule) {
      await alertRuleApi.update(props.rule.id, payload)
      ElMessage.success('修改成功')
    } else {
      await alertRuleApi.create(payload)
      ElMessage.success('新增成功')
    }
    visible.value = false
    emit('success')
  } finally {
    submitting.value = false
  }
}
</script>
