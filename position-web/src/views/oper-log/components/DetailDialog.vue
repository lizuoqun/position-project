<template>
  <el-dialog
    :model-value="modelValue"
    title="操作日志详情"
    width="75%"
    destroy-on-close
    @update:model-value="val => emit('update:modelValue', val)"
  >
    <template v-if="row">
      <el-descriptions :column="1" border>
        <el-descriptions-item label="日志 ID">{{ row.id }}</el-descriptions-item>
        <el-descriptions-item label="操作时间">
          {{ formatTime(row.operTime) }}
        </el-descriptions-item>
        <el-descriptions-item label="操作人">
          {{ row.username || '-' }}
          <span v-if="row.userId != null" class="ml-2 text-[#94a3b8]">
            （用户 ID：{{ row.userId }}）
          </span>
        </el-descriptions-item>
        <el-descriptions-item label="模块 / 类型">
          {{ row.module || '-' }} / {{ row.type || '-' }}
        </el-descriptions-item>
        <el-descriptions-item label="描述">
          {{ row.description || '-' }}
        </el-descriptions-item>
        <el-descriptions-item label="请求方法">
          {{ row.method || '-' }}
        </el-descriptions-item>
        <el-descriptions-item label="请求地址">
          <span class="break-all">{{ row.requestUrl || '-' }}</span>
        </el-descriptions-item>
        <el-descriptions-item label="IP 地址">{{ row.ip || '-' }}</el-descriptions-item>
        <el-descriptions-item label="User-Agent">
          <span class="break-all">{{ row.userAgent || '-' }}</span>
        </el-descriptions-item>
        <el-descriptions-item label="结果 / 耗时">
          <el-tag :type="statusTagType(row.status)" effect="light">
            {{ statusLabel(row.status) }}
          </el-tag>
          <span class="ml-2 text-[#94a3b8]">
            {{ row.costMs != null ? `${row.costMs} ms` : '-' }}
          </span>
        </el-descriptions-item>
        <el-descriptions-item label="请求参数">
          <pre
            class="m-0 max-h-[220px] overflow-auto rounded-lg border border-[#eef2f7] bg-[#f8fafc] px-3 py-2.5 leading-[1.6] break-all whitespace-pre-wrap text-[#334155]"
            >{{ formatJson(row.requestParam) }}</pre
          >
        </el-descriptions-item>
        <el-descriptions-item label="错误信息">
          <pre
            class="m-0 max-h-[220px] overflow-auto rounded-lg border border-[#fee2e2] bg-[#fef2f2] px-3 py-2.5 leading-[1.6] break-all whitespace-pre-wrap text-[#dc2626]"
            >{{ row.errorMsg || '-' }}</pre
          >
        </el-descriptions-item>
      </el-descriptions>
    </template>
  </el-dialog>
</template>

<script setup lang="ts">
import type { OperLog } from '@/api'
import { useOperLogStore } from '@/stores/operLog'

defineProps<{
  modelValue: boolean
  row: OperLog | null
}>()

const emit = defineEmits<{
  (e: 'update:modelValue', val: boolean): void
}>()

const store = useOperLogStore()
const { formatTime, statusLabel, statusTagType, formatJson } = store
</script>
