<template>
  <!-- 数据概览 -->
  <section>
    <div class="mb-3 flex items-center justify-between">
      <h3 class="font-semibold text-[#0f172a]">数据概览</h3>
      <div class="flex items-center gap-3 text-[13px] text-[#94a3b8]">
        <span v-if="statsUpdatedAt">更新于 {{ statsUpdatedAt }}</span>
        <button
          type="button"
          class="inline-flex cursor-pointer items-center gap-1 rounded-md border border-[#eef2f7] bg-white px-2.5 py-1 text-[#64748b] transition-colors hover:border-[#bfdbfe] hover:text-[#2563eb] disabled:cursor-not-allowed disabled:opacity-60"
          :disabled="statsLoading"
          @click="loadStats"
        >
          <el-icon :class="{ 'animate-spin': statsLoading }"><Refresh /></el-icon>
          刷新
        </button>
      </div>
    </div>
    <div class="grid grid-cols-4 gap-4 max-[1100px]:grid-cols-2 max-[640px]:grid-cols-1">
      <div
        v-for="item in stats"
        :key="item.label"
        class="flex items-center gap-3.5 rounded-xl border border-[#eef2f7] bg-white px-5 py-[18px] shadow-[0_2px_10px_rgba(15,23,42,0.04)]"
      >
        <div
          class="flex h-[46px] w-[46px] shrink-0 items-center justify-center rounded-xl"
          :style="{ background: item.bg, color: item.color }"
        >
          <el-icon :size="22"><component :is="item.icon" /></el-icon>
        </div>
        <div>
          <p class="text-[#64748b]">{{ item.label }}</p>
          <p class="mt-1.5 text-[24px] leading-none font-bold text-[#0f172a] tabular-nums">
            {{ item.value }}
          </p>
        </div>
      </div>
    </div>
  </section>
</template>

<script setup lang="ts">
import { homeApi } from '@/api'
import type { HomeStats } from '@/types'
import { getConfigNumber } from '@/utils/config'
import dayjs from '@/utils/dayjs'

interface StatItem {
  label: string
  value: string
  icon: string
  color: string
  bg: string
}

const statsData = ref<HomeStats | null>(null)
const statsLoading = ref(false)
const statsUpdatedAt = ref('')

const loadStats = async () => {
  if (statsLoading.value) return
  statsLoading.value = true
  try {
    statsData.value = await homeApi.stats()
    statsUpdatedAt.value = dayjs().format('HH:mm:ss')
  } catch {
    // 错误提示由请求拦截器处理；失败时保留已有数据，首次加载失败显示 --
  } finally {
    statsLoading.value = false
  }
}

/** 自动刷新间隔配置键（秒），0 表示不自动刷新，可在「系统管理 → 配置管理」实时调整 */
const REFRESH_SECONDS_CONFIG_KEY = 'home.stats.refresh-seconds'
const DEFAULT_REFRESH_SECONDS = 60

let refreshTimer: ReturnType<typeof setInterval> | null = null
let disposed = false

const stopAutoRefresh = () => {
  if (refreshTimer) {
    clearInterval(refreshTimer)
    refreshTimer = null
  }
}

/** 定时刷新统计：间隔实时读取配置项，配置为 0 时不启动自动刷新 */
const startAutoRefresh = async () => {
  const seconds = await getConfigNumber(REFRESH_SECONDS_CONFIG_KEY, DEFAULT_REFRESH_SECONDS)
  if (disposed || seconds <= 0) return
  stopAutoRefresh()
  refreshTimer = setInterval(loadStats, seconds * 1000)
}

const formatCount = (value?: number) => (value == null ? '--' : value.toLocaleString('zh-CN'))

const stats = computed<StatItem[]>(() => {
  const data = statsData.value
  return [
    {
      label: '设备总数',
      value: formatCount(data?.deviceTotal),
      icon: 'Cpu',
      color: '#2563eb',
      bg: 'rgba(37, 99, 235, 0.1)'
    },
    {
      label: '在线设备',
      value: formatCount(data?.onlineDevices),
      icon: 'Connection',
      color: '#10b981',
      bg: 'rgba(16, 185, 129, 0.1)'
    },
    {
      label: '今日上报',
      value: formatCount(data?.todayReports),
      icon: 'Upload',
      color: '#f59e0b',
      bg: 'rgba(245, 158, 11, 0.12)'
    },
    {
      label: '待处理告警',
      value: formatCount(data?.pendingAlerts),
      icon: 'Bell',
      color: '#ef4444',
      bg: 'rgba(239, 68, 68, 0.1)'
    }
  ]
})

onMounted(() => {
  loadStats()
  startAutoRefresh()
})

onUnmounted(() => {
  disposed = true
  stopAutoRefresh()
})
</script>
