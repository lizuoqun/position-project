<template>
  <div class="flex min-h-[200px] flex-1 flex-col border-t border-[#eef2f7] bg-[#fbfcfe]">
    <div class="flex shrink-0 items-center justify-between gap-2 px-4 py-2.5">
      <div class="flex min-w-0 items-center gap-1.5">
        <span class="h-3.5 w-1 shrink-0 rounded-full bg-[#409EFF]"></span>
        <span class="truncate text-[13px] font-semibold text-[#1e293b]">轨迹点明细</span>
        <span class="shrink-0 text-[12px] text-[#94a3b8]">共 {{ points.length }} 个</span>
      </div>
      <el-button link type="primary" size="small" class="shrink-0!" @click="toggleSort">
        {{ sortOrder === 'asc' ? '时间正序' : '时间倒序' }}
        <el-icon class="ml-0.5">
          <component :is="sortOrder === 'asc' ? ArrowUp : ArrowDown" />
        </el-icon>
      </el-button>
    </div>

    <div
      ref="listWrapRef"
      class="min-h-0 flex-1 overflow-y-auto px-2 pb-2 [scrollbar-width:thin]"
      @scroll="handleListScroll"
    >
      <div
        class="relative w-full"
        :style="{ height: `${displayPoints.length * POINT_ROW_HEIGHT}px` }"
      >
        <div
          v-for="(item, idx) in visiblePoints"
          :key="item.originIndex"
          class="absolute inset-x-0 cursor-pointer px-1"
          :style="{
            top: `${(visibleStart + idx) * POINT_ROW_HEIGHT}px`,
            height: `${POINT_ROW_HEIGHT}px`
          }"
          @click="selectPoint(item.originIndex)"
        >
          <div
            class="flex h-full flex-col justify-center gap-0.5 overflow-hidden rounded-lg border px-2.5 py-1.5 transition-colors"
            :class="
              activeIndex === item.originIndex
                ? 'border-[#b3d8ff] bg-[#ecf5ff]'
                : 'border-transparent bg-white hover:border-[#e2e8f0] hover:bg-[#f8fbff]'
            "
          >
            <div class="flex items-center gap-2">
              <span
                class="flex h-[20px] min-w-[20px] shrink-0 items-center justify-center rounded-full px-1 text-[10px] font-semibold leading-none"
                :class="pointBadgeClass(item.originIndex)"
              >
                {{ pointBadgeText(item.originIndex) }}
              </span>
              <span class="truncate text-[12px] font-medium tabular-nums text-[#1e293b]">
                {{ item.point.ts }}
              </span>
              <span class="ml-auto shrink-0 text-[12px] tabular-nums text-[#475569]">
                {{ formatSpeed(item.point.speed) }}
              </span>
            </div>
            <div class="truncate pl-[28px] text-[12px] tabular-nums text-[#64748b]">
              {{ Number(item.point.lng).toFixed(6) }},
              {{ Number(item.point.lat).toFixed(6) }}
            </div>
            <div
              class="flex gap-x-2 overflow-hidden whitespace-nowrap pl-[28px] text-[10px] leading-4 text-[#94a3b8]"
            >
              <span>海拔 {{ formatAltitude(item.point.altitude) }}</span>
              <span>方向 {{ formatDirection(item.point.direction) }}</span>
              <span>精度 {{ formatAccuracy(item.point.accuracy) }}</span>
              <span>电量 {{ formatBattery(item.point.battery) }}</span>
            </div>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ArrowDown, ArrowUp } from '@element-plus/icons-vue'
import type { DeviceTrackPoint } from '@/types'

const props = defineProps<{
  points: DeviceTrackPoint[]
  activeIndex: number | null
}>()
const emit = defineEmits<{ select: [originIndex: number] }>()

const POINT_ROW_HEIGHT = 72
interface TrackPointItem {
  point: DeviceTrackPoint
  originIndex: number
}

const sortOrder = ref<'asc' | 'desc'>('asc')
const listWrapRef = ref<HTMLElement | null>(null)
const listScrollTop = ref(0)
const listHeight = ref(0)
let listResizeObserver: ResizeObserver | null = null

const displayPoints = computed<TrackPointItem[]>(() => {
  const list = props.points.map((point, originIndex) => ({ point, originIndex }))
  return sortOrder.value === 'asc' ? list : list.reverse()
})

const visibleStart = computed(() =>
  Math.max(0, Math.floor(listScrollTop.value / POINT_ROW_HEIGHT) - 4)
)

const visibleEnd = computed(() => {
  const viewport = listHeight.value || 320
  return Math.min(
    displayPoints.value.length,
    Math.ceil((listScrollTop.value + viewport) / POINT_ROW_HEIGHT) + 4
  )
})

const visiblePoints = computed(() =>
  displayPoints.value.slice(visibleStart.value, visibleEnd.value)
)

const handleListScroll = (event: Event) => {
  listScrollTop.value = (event.target as HTMLElement).scrollTop
}

const resetListScroll = () => {
  listScrollTop.value = 0
  if (listWrapRef.value) listWrapRef.value.scrollTop = 0
}

const toggleSort = () => {
  sortOrder.value = sortOrder.value === 'asc' ? 'desc' : 'asc'
  resetListScroll()
}

watch(
  () => props.points,
  () => {
    sortOrder.value = 'asc'
    resetListScroll()
  }
)

watch(listWrapRef, (el, oldEl) => {
  if (oldEl && listResizeObserver) listResizeObserver.unobserve(oldEl)
  if (!el) return
  if (!listResizeObserver) {
    listResizeObserver = new ResizeObserver(entries => {
      const entry = entries[0]
      if (entry) listHeight.value = entry.contentRect.height
    })
  }
  listResizeObserver.observe(el)
  listHeight.value = el.clientHeight
  resetListScroll()
})

const formatSpeed = (value?: number | null) =>
  value != null ? `${Number(value).toFixed(1)} km/h` : '-'
const formatAltitude = (value?: number | null) =>
  value != null ? `${Number(value).toFixed(1)} m` : '-'
const formatDirection = (value?: number | null) => (value != null ? `${value}°` : '-')
const formatAccuracy = (value?: number | null) =>
  value != null ? `${Number(value).toFixed(1)} m` : '-'
const formatBattery = (value?: number | null) => (value != null ? `${value}%` : '-')

const pointBadgeText = (originIndex: number) => {
  if (originIndex === 0) return '起'
  if (originIndex === props.points.length - 1) return '终'
  return String(originIndex + 1)
}

const pointBadgeClass = (originIndex: number) => {
  if (originIndex === 0) return 'bg-[#f0f9eb] text-[#67c23a]'
  if (originIndex === props.points.length - 1) return 'bg-[#fef0f0] text-[#f56c6c]'
  return 'bg-[#f1f5f9] text-[#64748b]'
}

const selectPoint = (originIndex: number) => {
  emit('select', originIndex)
}

/** 地图点击起终点时，将列表滚动到对应行 */
const scrollToPoint = (originIndex: number) => {
  const el = listWrapRef.value
  if (!el) return
  const pos = displayPoints.value.findIndex(item => item.originIndex === originIndex)
  if (pos < 0) return
  const top = pos * POINT_ROW_HEIGHT
  const viewHeight = el.clientHeight
  if (top < el.scrollTop || top + POINT_ROW_HEIGHT > el.scrollTop + viewHeight) {
    el.scrollTo({
      top: Math.max(0, top - viewHeight / 2 + POINT_ROW_HEIGHT / 2),
      behavior: 'smooth'
    })
  }
}

defineExpose({ scrollToPoint })

onUnmounted(() => {
  listResizeObserver?.disconnect()
  listResizeObserver = null
})
</script>
