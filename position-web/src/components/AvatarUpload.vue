<template>
  <div class="flex items-center gap-4">
    <el-upload
      action="#"
      class="avatar-uploader"
      :show-file-list="false"
      accept="image/jpeg,image/png,image/gif,image/webp,image/bmp"
      :disabled="uploading || disabled"
      :before-upload="beforeUpload"
      :http-request="handleUpload"
    >
      <div
        class="group relative cursor-pointer overflow-hidden rounded-full bg-[#f1f5f9] shadow-[0_4px_14px_rgba(37,99,235,0.16)] ring-2 ring-white"
        :style="{ width: `${size}px`, height: `${size}px` }"
      >
        <el-avatar
          :size="size"
          :src="modelValue || undefined"
          class="bg-[linear-gradient(135deg,#38bdf8_0%,#2563eb_100%)]! font-semibold text-white"
        >
          <el-icon :size="Math.round(size * 0.42)"><UserFilled /></el-icon>
        </el-avatar>
        <div
          class="absolute inset-0 flex flex-col items-center justify-center gap-1 bg-black/50 text-[11px] text-white opacity-0 transition-opacity duration-200 group-hover:opacity-100"
        >
          <el-icon :size="18"><Upload /></el-icon>
          <span>点击上传</span>
        </div>
        <div
          v-if="uploading"
          class="absolute inset-0 flex items-center justify-center bg-black/55 text-white"
        >
          <el-icon :size="22" class="is-loading"><Loading /></el-icon>
        </div>
      </div>
    </el-upload>
    <div class="text-xs leading-5 text-[#64748b]">
      <div>支持 JPG / PNG / GIF / WEBP / BMP</div>
      <div>图片大小不超过 5MB，上传后保存至对象存储</div>
      <el-button
        v-if="modelValue && !disabled"
        link
        type="danger"
        size="small"
        :disabled="uploading"
        @click="clear"
      >
        移除头像
      </el-button>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ElMessage } from 'element-plus'
import type { UploadRequestOptions } from 'element-plus'
import { fileApi } from '@/api'

withDefaults(defineProps<{ modelValue?: string; size?: number; disabled?: boolean }>(), {
  modelValue: '',
  size: 72,
  disabled: false
})
const emit = defineEmits<{ 'update:modelValue': [value: string] }>()

const MAX_SIZE = 5 * 1024 * 1024
const ALLOWED_TYPES = ['image/jpeg', 'image/png', 'image/gif', 'image/webp', 'image/bmp']
const EXT_PATTERN = /\.(jpe?g|png|gif|webp|bmp)$/i

const uploading = ref(false)

const beforeUpload = (rawFile: File) => {
  if (!ALLOWED_TYPES.includes(rawFile.type) && !EXT_PATTERN.test(rawFile.name)) {
    ElMessage.error('仅支持 JPG / PNG / GIF / WEBP / BMP 格式图片')
    return false
  }
  if (rawFile.size > MAX_SIZE) {
    ElMessage.error('图片大小不能超过 5MB')
    return false
  }
  return true
}

const handleUpload = async (options: UploadRequestOptions) => {
  uploading.value = true
  try {
    const data = await fileApi.upload(options.file as File, 'avatar')
    emit('update:modelValue', data.fileUrl)
    ElMessage.success('头像上传成功')
  } catch {
    // 上传失败提示由请求拦截器统一处理
  } finally {
    uploading.value = false
  }
}

const clear = () => {
  emit('update:modelValue', '')
}
</script>
