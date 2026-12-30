<template>
  <!-- 右上角图例与工具 -->
  <div class="pointer-events-none absolute right-4 top-4 z-[1000] flex flex-col items-end gap-2">
    <div
      class="pointer-events-auto flex items-center gap-2 rounded-xl border border-white/80 bg-white/95 px-3 py-2 shadow-[0_4px_20px_rgba(15,46,80,0.12)] backdrop-blur"
    >
      <span class="flex items-center gap-1.5 text-xs text-[#64748b]">
        <span class="inline-block h-2.5 w-2.5 rounded-full bg-[#67c23a]"></span>
        起点
      </span>
      <span class="h-3 w-px bg-[#e2e8f0]"></span>
      <span class="flex items-center gap-1.5 text-xs text-[#64748b]">
        <span class="inline-block h-2.5 w-2.5 rounded-full bg-[#f56c6c]"></span>
        终点
      </span>
      <span class="h-3 w-px bg-[#e2e8f0]"></span>
      <span class="flex items-center gap-1.5 text-xs text-[#64748b]">
        <span class="inline-block h-0.5 w-4 rounded bg-[#409EFF]"></span>
        轨迹
      </span>
      <el-tooltip content="缩放至完整轨迹" placement="bottom">
        <span>
          <el-button class="ml-1!" :disabled="!canFit" @click="emit('fit')">全览轨迹</el-button>
        </span>
      </el-tooltip>
    </div>
  </div>
</template>

<script setup lang="ts">
defineProps<{
  /** 是否有轨迹点可缩放 */
  canFit: boolean
}>()

const emit = defineEmits<{
  fit: []
}>()
</script>
