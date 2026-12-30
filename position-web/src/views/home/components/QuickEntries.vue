<template>
  <!-- 快捷入口 -->
  <div
    class="rounded-xl border border-[#eef2f7] bg-white px-5 py-[18px] shadow-[0_2px_10px_rgba(15,23,42,0.04)]"
  >
    <div class="mb-4 flex items-baseline justify-between">
      <h3 class="font-semibold text-[#0f172a]">快捷入口</h3>
      <span class="text-[#94a3b8]">常用功能一键直达</span>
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
        <span class="font-semibold text-[#1e293b]">{{ entry.title }}</span>
        <span class="text-[#94a3b8]">{{ entry.desc }}</span>
      </button>
    </div>
  </div>
</template>

<script setup lang="ts">
interface EntryItem {
  title: string
  desc: string
  path: string
  icon: string
  color: string
  bg: string
}

const router = useRouter()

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
</script>
