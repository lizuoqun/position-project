<template>
  <el-dialog
    v-model="visible"
    :title="device ? '编辑设备' : '新增设备'"
    width="640px"
    destroy-on-close
  >
    <el-form ref="formRef" :model="form" :rules="rules" label-width="92px">
      <el-row :gutter="16">
        <el-col :span="12">
          <el-form-item label="设备编号" prop="deviceNo">
            <el-input v-model="form.deviceNo" placeholder="字母、数字、_ -" maxlength="64" />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="设备名称" prop="deviceName">
            <el-input v-model="form.deviceName" placeholder="如：1号运输车" maxlength="128" />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="设备型号" prop="model">
            <el-input v-model="form.model" placeholder="选填" maxlength="64" />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="固件版本" prop="firmwareVersion">
            <el-input v-model="form.firmwareVersion" placeholder="选填" maxlength="32" />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="IMEI" prop="imei">
            <el-input v-model="form.imei" placeholder="选填" maxlength="32" />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="SIM卡号" prop="simNo">
            <el-input v-model="form.simNo" placeholder="选填" maxlength="32" />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="所属分组" prop="groupId">
            <el-tree-select
              v-model="form.groupId"
              :data="groupTree"
              :props="{ value: 'id', label: 'groupName', children: 'children' }"
              check-strictly
              default-expand-all
              :render-after-expand="false"
              clearable
              placeholder="未分组"
              class="w-full!"
            />
          </el-form-item>
        </el-col>
        <el-col v-if="userStore.isAdmin" :span="12">
          <el-form-item label="所属用户" prop="ownerId">
            <el-select
              v-model="form.ownerId"
              placeholder="未指定"
              clearable
              filterable
              class="w-full!"
            >
              <el-option
                v-for="user in allUsers"
                :key="user.id"
                :label="userLabel(user)"
                :value="user.id"
              />
            </el-select>
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="状态" prop="status">
            <el-select v-model="form.status" class="w-full!">
              <el-option
                v-for="item in STATUS_OPTIONS"
                :key="item.value"
                :label="item.label"
                :value="item.value"
              />
            </el-select>
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="MQTT令牌" prop="mqttToken">
            <el-input
              v-model="form.mqttToken"
              :placeholder="device ? '留空表示不修改' : '留空自动生成'"
              maxlength="255"
            />
          </el-form-item>
        </el-col>
      </el-row>
      <p v-if="userStore.isAdmin" class="m-0 mt-1 leading-relaxed text-[#94a3b8]">
        所属用户将自动绑定为设备所有者；其他用户的查看权限可在保存后通过「授权」分配。
      </p>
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
import { deviceApi } from '@/api'
import { useDeviceStore } from '@/stores/device'
import { useUserStore } from '@/stores/user'
import type { Device, DeviceSaveData } from '@/types'

const props = defineProps<{
  /** 传入设备为编辑，空为新增 */
  device: Device | null
}>()
const visible = defineModel<boolean>({ required: true })
const emit = defineEmits<{ success: [] }>()

const store = useDeviceStore()
const userStore = useUserStore()
const { allUsers, activeGroupId, groupTree } = storeToRefs(store)
const { STATUS_OPTIONS, userLabel } = store

const submitting = ref(false)
const formRef = ref<FormInstance>()
const form = reactive<DeviceSaveData>({
  deviceNo: '',
  deviceName: '',
  imei: '',
  model: '',
  simNo: '',
  firmwareVersion: '',
  mqttToken: '',
  ownerId: undefined,
  groupId: undefined,
  status: 0
})
const rules = {
  deviceNo: [
    { required: true, message: '请输入设备编号', trigger: 'blur' },
    {
      pattern: /^[A-Za-z0-9_-]+$/,
      message: '仅支持字母、数字、下划线、连字符',
      trigger: 'blur'
    }
  ],
  imei: [{ pattern: /^[A-Za-z0-9]*$/, message: 'IMEI 仅支持字母、数字', trigger: 'blur' }]
}

const fillForm = (device: Device | null) => {
  form.id = device?.id
  form.deviceNo = device?.deviceNo ?? ''
  form.deviceName = device?.deviceName ?? ''
  form.imei = device?.imei ?? ''
  form.model = device?.model ?? ''
  form.simNo = device?.simNo ?? ''
  form.firmwareVersion = device?.firmwareVersion ?? ''
  form.mqttToken = ''
  form.ownerId = device?.ownerId ?? undefined
  form.groupId = device ? (device.groupId ?? undefined) : activeGroupId.value
  form.status = device?.status ?? 0
}

watch(visible, val => {
  if (!val) return
  fillForm(props.device)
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
    const payload: DeviceSaveData = {
      deviceNo: form.deviceNo.trim(),
      deviceName: form.deviceName?.trim() || undefined,
      imei: form.imei?.trim() || undefined,
      model: form.model?.trim() || undefined,
      simNo: form.simNo?.trim() || undefined,
      firmwareVersion: form.firmwareVersion?.trim() || undefined,
      mqttToken: form.mqttToken?.trim() || undefined,
      ownerId: form.ownerId || undefined,
      groupId: form.groupId || undefined,
      status: form.status
    }
    if (props.device) {
      await deviceApi.update(props.device.id, payload)
      ElMessage.success('修改成功')
    } else {
      await deviceApi.create(payload)
      ElMessage.success('新增成功')
    }
    visible.value = false
    emit('success')
  } finally {
    submitting.value = false
  }
}
</script>
