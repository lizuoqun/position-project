<template>
  <div
    class="pointer-events-auto flex items-center gap-3 rounded-xl border border-white/80 bg-white/95 px-4 py-2.5 shadow-[0_8px_30px_rgba(15,46,80,0.16)] backdrop-blur"
  >
    <el-tooltip :content="buttonLabel" placement="top">
      <el-icon
        :size="26"
        class="shrink-0 cursor-pointer text-[#2563eb] transition-colors hover:text-[#1d4ed8]"
        @click="emit('toggle')"
      >
        <component :is="toggleIcon" />
      </el-icon>
    </el-tooltip>

    <el-slider
      class="min-w-0 flex-1!"
      :model-value="progress"
      :show-tooltip="false"
      @input="handleSeek"
    />

    <div class="flex shrink-0 items-center gap-1.5 text-xs tabular-nums text-[#64748b]">
      <span class="font-medium text-[#1e293b]">{{ currentTime }}</span>
    </div>

    <el-select :model-value="speedRate" class="w-[80px]! shrink-0" @change="handleSpeedChange">
      <el-option
        v-for="item in speedOptions"
        :key="item"
        :label="`${item.toFixed(1)}x`"
        :value="item"
      />
    </el-select>
  </div>
</template>

<script setup lang="ts">
import { RefreshRight, VideoPause, VideoPlay } from '@element-plus/icons-vue'

const props = defineProps<{
  /** 回放进度 0-100 */
  progress: number
  /** 是否正在播放 */
  playing: boolean
  /** 是否已播放完 */
  finished: boolean
  /** 当前回放倍速 */
  speedRate: number
  /** 可选倍速列表 */
  speedOptions: number[]
  /** 当前回放点时间 */
  currentTime: string
  /** 当前回放点下标 */
  currentIndex: number
  /** 轨迹点总数 */
  total: number
}>()

const emit = defineEmits<{
  toggle: []
  seek: [progress: number]
  speedChange: [speedRate: number]
}>()

const buttonLabel = computed(() => {
  if (props.playing) return '暂停'
  return props.finished ? '重播' : '播放'
})

const toggleIcon = computed(() => {
  if (props.playing) return VideoPause
  return props.finished ? RefreshRight : VideoPlay
})

const handleSeek = (val: number | number[]) => {
  emit('seek', Array.isArray(val) ? val[0] : val)
}

const handleSpeedChange = (val: number) => {
  emit('speedChange', val)
}
</script>
