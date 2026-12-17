<template>
  <div
    class="flex min-h-0 w-full flex-1 flex-col overflow-hidden bg-[radial-gradient(900px_420px_at_50%_-10%,rgba(37,99,235,0.35),transparent_65%),radial-gradient(700px_420px_at_100%_100%,rgba(6,182,212,0.18),transparent_60%),#06111f] px-5 pt-4 pb-5 text-[#cfe6ff]"
  >
    <header
      class="flex items-center justify-between gap-4 border-b border-[rgba(56,189,248,0.16)] pb-3.5"
    >
      <div
        class="flex w-[28%] items-center gap-2 text-[11px] tracking-[0.16em] text-[#5b8fc4] max-[860px]:hidden"
      >
        <span
          class="h-[7px] w-[7px] rounded-full bg-[#38bdf8] shadow-[0_0_10px_rgba(56,189,248,0.9)]"
        ></span>
        <span>POSITION MONITOR SYSTEM</span>
      </div>
      <h1
        class="m-0 bg-[linear-gradient(180deg,#ffffff_10%,#7dd3fc_100%)] bg-clip-text text-[24px] font-bold tracking-[0.12em] whitespace-nowrap text-transparent max-[1200px]:text-[18px]"
      >
        设备位置监控数据大屏
      </h1>
      <div
        class="flex w-[28%] items-center justify-end gap-2 text-[13px] tracking-[0.04em] text-[#9fd0ff] max-[860px]:hidden"
      >
        <span>{{ now }}</span>
      </div>
    </header>

    <div
      class="grid min-h-0 flex-1 grid-cols-[300px_minmax(0,1fr)_300px] gap-4 pt-4 max-[1200px]:grid-cols-[220px_minmax(0,1fr)_220px] max-[860px]:grid-cols-1"
    >
      <aside class="flex min-h-0 flex-col gap-4 max-[860px]:hidden">
        <div
          v-for="panel in leftPanels"
          :key="panel"
          class="flex min-h-0 flex-1 flex-col rounded-[4px] border border-[rgba(56,189,248,0.18)] bg-[rgba(12,36,66,0.55)] px-3.5 py-3 shadow-[inset_0_0_24px_rgba(37,99,235,0.12)]"
        >
          <div
            class="border-b border-[rgba(56,189,248,0.12)] pb-2 text-[13px] font-semibold tracking-[0.06em] text-[#bfe3ff]"
          >
            {{ panel }}
          </div>
          <div
            class="flex flex-1 items-center justify-center text-xs tracking-[0.06em] text-[#4a76a8]"
          >
            待接入数据
          </div>
        </div>
      </aside>

      <section
        class="relative flex flex-col items-center justify-center gap-2 overflow-hidden rounded-[6px] border border-[rgba(56,189,248,0.18)] bg-[linear-gradient(rgba(56,189,248,0.05)_1px,transparent_1px),linear-gradient(90deg,rgba(56,189,248,0.05)_1px,transparent_1px),rgba(9,28,52,0.6)] [background-size:40px_40px]"
      >
        <div
          class="absolute h-[320px] w-[320px] animate-spin-slow rounded-full border border-dashed border-[rgba(56,189,248,0.25)]"
        ></div>
        <el-icon :size="46" class="text-[#38bdf8]!"><MapLocation /></el-icon>
        <p class="mt-1.5 text-base font-semibold text-[#bfe3ff]">地图可视化区域</p>
        <span class="text-xs text-[#5b8fc4]">接入实时位置推送后在此展示设备分布与轨迹</span>
      </section>

      <aside class="flex min-h-0 flex-col gap-4 max-[860px]:hidden">
        <div
          v-for="panel in rightPanels"
          :key="panel"
          class="flex min-h-0 flex-1 flex-col rounded-[4px] border border-[rgba(56,189,248,0.18)] bg-[rgba(12,36,66,0.55)] px-3.5 py-3 shadow-[inset_0_0_24px_rgba(37,99,235,0.12)]"
        >
          <div
            class="border-b border-[rgba(56,189,248,0.12)] pb-2 text-[13px] font-semibold tracking-[0.06em] text-[#bfe3ff]"
          >
            {{ panel }}
          </div>
          <div
            class="flex flex-1 items-center justify-center text-xs tracking-[0.06em] text-[#4a76a8]"
          >
            待接入数据
          </div>
        </div>
      </aside>
    </div>
  </div>
</template>

<script setup lang="ts">
import dayjs from '@/utils/dayjs'

const leftPanels = ['设备总览', '在线趋势', '告警统计']
const rightPanels = ['设备状态分布', '区域分布', '实时上报流水']

const now = ref(dayjs().format('YYYY-MM-DD HH:mm:ss'))
let timer: number | undefined

onMounted(() => {
  timer = window.setInterval(() => {
    now.value = dayjs().format('YYYY-MM-DD HH:mm:ss')
  }, 1000)
})

onUnmounted(() => {
  if (timer) window.clearInterval(timer)
})
</script>
