<template>
  <el-dialog v-model="visible" :title="`MQTT 令牌 - ${device?.deviceNo ?? ''}`" width="520px">
    <p class="mb-3 text-[#64748b]">令牌仅本次展示，请及时保存；设备上报位置时需携带该令牌鉴权。</p>
    <div class="flex items-center gap-2 rounded-lg bg-[#f8fafc] px-3 py-2.5">
      <code class="min-w-0 flex-1 break-all text-[#334155]">{{ token }}</code>
      <el-button type="primary" @click="copyToken">复制</el-button>
    </div>
    <template #footer>
      <el-button type="primary" @click="visible = false">知道了</el-button>
    </template>
  </el-dialog>
</template>

<script setup lang="ts">
import { ElMessage } from 'element-plus'
import type { Device } from '@/types'

const props = defineProps<{
  device: Device | null
  token: string
}>()
const visible = defineModel<boolean>({ required: true })

const copyToken = async () => {
  try {
    await navigator.clipboard.writeText(props.token)
    ElMessage.success('已复制到剪贴板')
  } catch {
    ElMessage.warning('复制失败，请手动选择复制')
  }
}
</script>
