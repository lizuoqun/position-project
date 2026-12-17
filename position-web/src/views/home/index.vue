<template>
  <div class="flex flex-col gap-4">
    <!-- 欢迎横幅 -->
    <section
      class="flex items-center justify-between gap-5 rounded-[14px] bg-[radial-gradient(520px_240px_at_88%_10%,rgba(56,189,248,0.35),transparent_65%),linear-gradient(120deg,#0b2a4a_0%,#123f6e_55%,#0d5c8c_100%)] px-7 py-6 text-[#e8f1ff] shadow-[0_10px_24px_rgba(11,42,74,0.18)] max-[640px]:flex-col max-[640px]:items-start"
    >
      <div>
        <p class="mb-1.5 text-[13px] tracking-[0.02em] text-[#9ec5ea]">
          {{ greeting }}，{{ displayName }}
        </p>
        <h2 class="mb-2 text-[22px] font-bold tracking-[0.02em] text-white">
          欢迎使用设备位置实时监控平台
        </h2>
        <p class="text-[13px] text-[#b6d4ee]">
          实时掌握设备位置动态，轨迹查询、设备管理、越界告警一站搞定
        </p>
      </div>
      <div class="flex flex-col items-end gap-1 whitespace-nowrap max-[640px]:items-start">
        <span class="text-[18px] font-semibold text-white">{{ today }}</span>
        <span class="text-xs text-[#9ec5ea]">{{ week }}</span>
      </div>
    </section>

    <!-- 数据概览（后端接口接入后替换为实时统计） -->
    <section class="grid grid-cols-4 gap-4 max-[1100px]:grid-cols-2 max-[640px]:grid-cols-1">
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
          <p class="text-[13px] text-[#64748b]">{{ item.label }}</p>
          <p class="mt-1.5 text-[24px] leading-none font-bold text-[#0f172a]">{{ item.value }}</p>
        </div>
      </div>
    </section>

    <section class="grid grid-cols-[1.4fr_1fr] gap-4 max-[1100px]:grid-cols-1">
      <!-- 快捷入口 -->
      <div
        class="rounded-xl border border-[#eef2f7] bg-white px-5 py-[18px] shadow-[0_2px_10px_rgba(15,23,42,0.04)]"
      >
        <div class="mb-4 flex items-baseline justify-between">
          <h3 class="text-[15px] font-semibold text-[#0f172a]">快捷入口</h3>
          <span class="text-xs text-[#94a3b8]">常用功能一键直达</span>
        </div>
        <div class="grid grid-cols-2 gap-3">
          <button
            v-for="entry in entries"
            :key="entry.path"
            type="button"
            class="flex cursor-pointer flex-col items-start gap-1.5 rounded-[10px] border border-[#eef2f7] bg-[#fafcff] px-4 py-3.5 text-left transition-[border-color,box-shadow,transform] duration-[0.18s] hover:-translate-y-0.5 hover:border-[#bfdbfe] hover:bg-white hover:shadow-[0_6px_16px_rgba(37,99,235,0.1)]"
            @click="router.push(entry.path)"
          >
            <span
              class="mb-0.5 flex h-[38px] w-[38px] items-center justify-center rounded-[10px]"
              :style="{ background: entry.bg, color: entry.color }"
            >
              <el-icon :size="20"><component :is="entry.icon" /></el-icon>
            </span>
            <span class="text-sm font-semibold text-[#1e293b]">{{ entry.title }}</span>
            <span class="text-xs text-[#94a3b8]">{{ entry.desc }}</span>
          </button>
        </div>
      </div>

      <!-- 平台能力 -->
      <div
        class="rounded-xl border border-[#eef2f7] bg-white px-5 py-[18px] shadow-[0_2px_10px_rgba(15,23,42,0.04)]"
      >
        <div class="mb-4 flex items-baseline justify-between">
          <h3 class="text-[15px] font-semibold text-[#0f172a]">平台能力</h3>
          <span class="text-xs text-[#94a3b8]">核心特性</span>
        </div>
        <ul class="m-0 flex list-none flex-col gap-3.5 p-0">
          <li v-for="feat in features" :key="feat.title" class="flex items-start gap-2.5">
            <span
              class="mt-1.5 h-2 w-2 shrink-0 rounded-full bg-[linear-gradient(135deg,#38bdf8,#2563eb)] shadow-[0_0_0_3px_rgba(56,189,248,0.15)]"
            ></span>
            <div>
              <p class="text-[13px] font-semibold text-[#1e293b]">{{ feat.title }}</p>
              <p class="mt-[3px] text-xs leading-[1.6] text-[#64748b]">{{ feat.desc }}</p>
            </div>
          </li>
        </ul>
      </div>
    </section>
  </div>
</template>

<script setup lang="ts">
import dayjs from '@/utils/dayjs'
import { useUserStore } from '@/stores/user'

interface StatItem {
  label: string
  value: string
  icon: string
  color: string
  bg: string
}

interface EntryItem {
  title: string
  desc: string
  path: string
  icon: string
  color: string
  bg: string
}

interface FeatureItem {
  title: string
  desc: string
}

const router = useRouter()
const userStore = useUserStore()

const displayName = computed(
  () => userStore.userInfo.nickname || userStore.userInfo.username || '管理员'
)

const greeting = computed(() => {
  const hour = new Date().getHours()
  if (hour < 6) return '凌晨好'
  if (hour < 9) return '早上好'
  if (hour < 12) return '上午好'
  if (hour < 14) return '中午好'
  if (hour < 18) return '下午好'
  return '晚上好'
})

const today = dayjs().format('YYYY年MM月DD日')
const week = dayjs().format('dddd')

const stats: StatItem[] = [
  { label: '设备总数', value: '--', icon: 'Cpu', color: '#2563eb', bg: 'rgba(37, 99, 235, 0.1)' },
  {
    label: '在线设备',
    value: '--',
    icon: 'Connection',
    color: '#10b981',
    bg: 'rgba(16, 185, 129, 0.1)'
  },
  {
    label: '今日上报',
    value: '--',
    icon: 'Upload',
    color: '#f59e0b',
    bg: 'rgba(245, 158, 11, 0.12)'
  },
  { label: '待处理告警', value: '--', icon: 'Bell', color: '#ef4444', bg: 'rgba(239, 68, 68, 0.1)' }
]

const entries: EntryItem[] = [
  {
    title: '实时监控',
    desc: '查看设备实时位置',
    path: '/monitor',
    icon: 'Location',
    color: '#2563eb',
    bg: 'rgba(37, 99, 235, 0.1)'
  },
  {
    title: '轨迹回放',
    desc: '历史轨迹查询与回放',
    path: '/track',
    icon: 'Route',
    color: '#0ea5e9',
    bg: 'rgba(14, 165, 233, 0.1)'
  },
  {
    title: '设备管理',
    desc: '设备接入与分组维护',
    path: '/device',
    icon: 'Cpu',
    color: '#8b5cf6',
    bg: 'rgba(139, 92, 246, 0.1)'
  },
  {
    title: '数据大屏',
    desc: '大屏可视化展示',
    path: '/screen',
    icon: 'DataBoard',
    color: '#f59e0b',
    bg: 'rgba(245, 158, 11, 0.12)'
  }
]

const features: FeatureItem[] = [
  { title: '高并发接入', desc: 'MQTT 接入 + Kafka 削峰，支持海量设备实时上报' },
  { title: '实时位置推送', desc: 'SSE 服务端推送，秒级更新设备最新位置' },
  { title: '时序轨迹存储', desc: 'TDengine 存储轨迹点，支持历史轨迹回放' },
  { title: '权限与安全', desc: 'RBAC 权限控制、单点登录与全量操作日志审计' }
]
</script>
