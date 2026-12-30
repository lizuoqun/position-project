<template>
  <!-- 欢迎横幅 -->
  <section
    class="flex items-center justify-between gap-5 rounded-[14px] bg-[radial-gradient(520px_240px_at_88%_10%,rgba(56,189,248,0.35),transparent_65%),linear-gradient(120deg,#0b2a4a_0%,#123f6e_55%,#0d5c8c_100%)] px-7 py-6 text-[#e8f1ff] shadow-[0_10px_24px_rgba(11,42,74,0.18)] max-[640px]:flex-col max-[640px]:items-start"
  >
    <div>
      <p class="mb-1.5 tracking-[0.02em] text-[#9ec5ea]">{{ greeting }}，{{ displayName }}</p>
      <h2 class="mb-2 text-[22px] font-bold tracking-[0.02em] text-white">
        欢迎使用设备位置实时监控平台
      </h2>
      <p class="text-[#b6d4ee]">实时掌握设备位置动态，轨迹查询、设备管理、越界告警一站搞定</p>
    </div>
    <div class="flex flex-col items-end gap-1 whitespace-nowrap max-[640px]:items-start">
      <span class="text-[18px] font-semibold text-white">{{ today }}</span>
      <span class="text-[#9ec5ea]">{{ week }}</span>
    </div>
  </section>
</template>

<script setup lang="ts">
import dayjs from '@/utils/dayjs'
import { useUserStore } from '@/stores/user'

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
</script>
