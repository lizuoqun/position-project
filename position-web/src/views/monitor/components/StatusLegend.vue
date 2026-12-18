<template>
  <div
    class="pointer-events-auto rounded-xl border border-white/80 bg-white/95 px-4 py-3 shadow-[0_8px_30px_rgba(15,46,80,0.16)] backdrop-blur"
  >
    <p class="mb-2 font-semibold text-[#475569]">状态图例</p>
    <div class="flex gap-3">
      <button
        v-for="s in legend"
        :key="s.value"
        type="button"
        :title="statusVisible[s.value] ? '点击隐藏该状态图层' : '点击显示该状态图层'"
        class="flex cursor-pointer items-center gap-1.5 transition"
        :class="statusVisible[s.value] ? '' : 'opacity-35 grayscale'"
        @click="toggleStatusVisible(s.value)"
      >
        <img :src="iconUri(s.value)" class="h-4 w-4" alt="" />
        <span class="text-[14px] text-[#64748b]">{{ s.label }}</span>
      </button>
    </div>
  </div>
</template>

<script setup lang="ts">
import { useMonitorStore } from '@/stores/monitor'

const { legend, iconUri, statusVisible, toggleStatusVisible } = useMonitorStore()
</script>
