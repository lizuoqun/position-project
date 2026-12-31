<template>
  <el-dialog v-model="visible" title="导入设备" width="760px" destroy-on-close>
    <div class="rounded-lg bg-[#f8fafc] px-4 py-3.5">
      <p class="m-0 leading-relaxed text-[#334155]">
        请按样例模板整理设备数据后上传，仅支持 .xlsx / .xls 文件，单次最多导入 1000
        行，单个文件不超过
        {{ maxSizeMb }} MB。导入完成后会返回成功、失败条数以及每条失败数据的失败原因。
      </p>
      <el-button type="primary" plain class="mt-3" @click="downloadTemplate">
        下载样例模板
      </el-button>
    </div>

    <el-upload
      ref="uploadRef"
      class="mt-4"
      drag
      accept=".xlsx,.xls"
      :auto-upload="false"
      :limit="1"
      :on-change="handleFileChange"
      :on-remove="handleFileRemove"
      :on-exceed="handleExceed"
    >
      <div class="py-4 text-[#64748b]">
        <p class="m-0">将 Excel 文件拖到此处，或<span class="text-[#2563eb]">点击选择文件</span></p>
      </div>
    </el-upload>

    <div v-if="result" class="mt-4">
      <div class="flex flex-wrap items-center gap-x-6 gap-y-2 rounded-lg bg-[#f8fafc] px-4 py-3">
        <span class="text-[#334155]">共解析 {{ result.totalRows }} 行</span>
        <span class="text-[#16a34a]">成功 {{ result.successCount }} 条</span>
        <span :class="result.failCount ? 'text-[#dc2626]' : 'text-[#64748b]'">
          失败 {{ result.failCount }} 条
        </span>
      </div>
      <el-table
        v-if="result.failures.length"
        :data="result.failures"
        max-height="280"
        stripe
        class="mt-3"
        empty-text="暂无失败数据"
      >
        <el-table-column prop="rowNum" label="行号" width="80" align="center" />
        <el-table-column prop="deviceNo" label="设备编号" width="170" show-overflow-tooltip />
        <el-table-column prop="reason" label="失败原因" min-width="260" show-overflow-tooltip />
      </el-table>
    </div>

    <template #footer>
      <el-button @click="visible = false">关闭</el-button>
      <el-button
        type="primary"
        :loading="importing"
        :disabled="!selectedFile"
        @click="submitImport"
      >
        开始导入
      </el-button>
    </template>
  </el-dialog>
</template>

<script setup lang="ts">
import { ElMessage, genFileId } from 'element-plus'
import type { UploadInstance, UploadProps, UploadRawFile } from 'element-plus'
import { deviceApi } from '@/api'
import type { DeviceImportResult } from '@/types'
import { getConfigNumber } from '@/utils/config'

const visible = defineModel<boolean>({ required: true })
const emit = defineEmits<{ success: [] }>()

/** 文件大小上限配置键（单位 MB），可在「系统管理 → 配置管理」实时调整 */
const MAX_SIZE_MB_CONFIG_KEY = 'system.upload.max-size-mb'
const DEFAULT_MAX_SIZE_MB = 20

const uploadRef = ref<UploadInstance>()
const selectedFile = ref<File | null>(null)
const importing = ref(false)
const result = ref<DeviceImportResult | null>(null)
const maxSizeMb = ref(DEFAULT_MAX_SIZE_MB)

/** 打开弹框时实时读取大小上限，保证配置改完重新打开即生效 */
const loadMaxSizeMb = async () => {
  maxSizeMb.value = await getConfigNumber(MAX_SIZE_MB_CONFIG_KEY, DEFAULT_MAX_SIZE_MB)
}

const isExcel = (file: File) => /\.(xlsx|xls)$/i.test(file.name)

const downloadTemplate = () => {
  const link = document.createElement('a')
  link.href = `${import.meta.env.BASE_URL}device-import-template.xlsx`
  link.download = '设备导入样例.xlsx'
  document.body.appendChild(link)
  link.click()
  document.body.removeChild(link)
}

const handleFileChange: UploadProps['onChange'] = uploadFile => {
  const file = uploadFile.raw
  if (!file || !isExcel(file)) {
    ElMessage.warning('仅支持 .xlsx 或 .xls 格式的 Excel 文件')
    uploadRef.value?.clearFiles()
    selectedFile.value = null
    return
  }
  if (file.size > maxSizeMb.value * 1024 * 1024) {
    ElMessage.warning(`文件大小不能超过 ${maxSizeMb.value} MB`)
    uploadRef.value?.clearFiles()
    selectedFile.value = null
    return
  }
  selectedFile.value = file
  result.value = null
}

const handleFileRemove = () => {
  selectedFile.value = null
  result.value = null
}

const handleExceed: UploadProps['onExceed'] = files => {
  uploadRef.value?.clearFiles()
  const file = files[0] as UploadRawFile
  file.uid = genFileId()
  uploadRef.value?.handleStart(file)
}

const submitImport = async () => {
  if (!selectedFile.value || importing.value) return
  importing.value = true
  try {
    result.value = await deviceApi.importExcel(selectedFile.value)
    if (result.value.successCount > 0) emit('success')
    if (result.value.failCount === 0) {
      ElMessage.success(`导入成功，共 ${result.value.successCount} 条`)
    } else {
      ElMessage.warning(
        `导入完成：成功 ${result.value.successCount} 条，失败 ${result.value.failCount} 条`
      )
    }
  } catch {
    // 错误提示由请求拦截器处理
  } finally {
    importing.value = false
  }
}

watch(visible, val => {
  if (val) {
    loadMaxSizeMb()
    return
  }
  selectedFile.value = null
  result.value = null
  uploadRef.value?.clearFiles()
})
</script>
