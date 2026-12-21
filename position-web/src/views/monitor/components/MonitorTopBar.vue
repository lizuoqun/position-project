<template>
  <div class="pointer-events-none flex flex-col items-end gap-3">
    <div
      class="pointer-events-auto flex items-center gap-2 rounded-xl border border-white/80 bg-white/95 px-3 py-2 shadow-[0_4px_20px_rgba(15,46,80,0.12)] backdrop-blur"
    >
      <span class="text-[#94a3b8]">自动刷新</span>
      <el-switch v-model="autoRefresh" style="--el-switch-on-color: #2563eb" />
      <span class="ml-2 border-l border-[#e2e8f0] pl-3 text-[#94a3b8]">显示围栏</span>
      <el-switch v-model="fenceVisible" style="--el-switch-on-color: #2563eb" />
      <el-tooltip content="立即刷新设备点位" placement="bottom">
        <el-button :icon="Refresh" :loading="loading" @click="loadPoints()" />
      </el-tooltip>
      <el-tooltip content="缩放至全部设备" placement="bottom">
        <el-button :icon="Aim" @click="emit('fit')" />
      </el-tooltip>
    </div>
  </div>
</template>

<script setup lang="ts">
import { Aim, Refresh } from '@element-plus/icons-vue'
import { useMonitorStore } from '@/stores/monitor'

const emit = defineEmits<{ fit: [] }>()
const store = useMonitorStore()
const { loading, autoRefresh, fenceVisible } = storeToRefs(store)
const { loadPoints } = store
</script>
