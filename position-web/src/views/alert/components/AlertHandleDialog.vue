<template>
  <el-dialog v-model="visible" title="处理告警" width="480px" destroy-on-close>
    <div v-if="record" class="mb-3 rounded-lg bg-[#f8fafc] px-3 py-2">
      <div class="font-medium text-[#0f172a]">
        {{ record.deviceName || record.deviceNo || '-' }}
      </div>
      <div class="mt-1 text-[#64748b]">{{ record.alertContent || '-' }}</div>
      <div class="mt-1 text-[#94a3b8]">告警时间：{{ formatTime(record.alertTime) }}</div>
    </div>
    <div v-else class="mb-3 rounded-lg bg-[#f8fafc] px-3 py-2 text-[#475569]">
      已选 {{ count }} 条告警，将统一标记为已处理
    </div>
    <el-input
      v-model="remark"
      type="textarea"
      :rows="4"
      maxlength="200"
      show-word-limit
      placeholder="请输入处理信息，例如：已联系司机确认，车辆恢复正常行驶"
    />
    <template #footer>
      <el-button @click="visible = false">取消</el-button>
      <el-button type="primary" @click="submit">确定</el-button>
    </template>
  </el-dialog>
</template>

<script setup lang="ts">
import { ElMessage } from 'element-plus'
import type { AlertRecord } from '@/types'
import { formatTime } from '../alertMeta'

const props = defineProps<{
  /** 单条处理时传入该记录；批量处理传 null */
  record: AlertRecord | null
  /** 批量处理的条数 */
  count?: number
}>()
const visible = defineModel<boolean>({ required: true })
const emit = defineEmits<{ submit: [remark: string] }>()

const remark = ref('')

watch(visible, value => {
  if (value) remark.value = props.record?.handleRemark ?? ''
})

const submit = () => {
  const text = remark.value.trim()
  if (!text) {
    ElMessage.warning('请输入处理信息')
    return
  }
  emit('submit', text)
}
</script>
