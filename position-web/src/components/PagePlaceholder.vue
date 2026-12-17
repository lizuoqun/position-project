<template>
  <div class="flex h-full min-h-[420px] items-center justify-center">
    <div
      class="w-[480px] max-w-full rounded-[14px] border border-[#eef2f7] bg-white px-9 py-12 text-center shadow-[0_2px_10px_rgba(15,23,42,0.04)]"
    >
      <div
        class="mx-auto mb-[18px] flex h-[68px] w-[68px] items-center justify-center rounded-[18px] bg-[linear-gradient(135deg,rgba(56,189,248,0.16)_0%,rgba(37,99,235,0.12)_100%)] text-[#2563eb]"
      >
        <el-icon :size="30"><component :is="icon" /></el-icon>
      </div>
      <h3 class="mb-2.5 text-[18px] font-semibold text-[#0f172a]">{{ title }}</h3>
      <p class="mb-[22px] text-[13px] leading-[1.7] text-[#64748b]">{{ description }}</p>
      <el-tag type="info" effect="plain" round>功能开发中 · 待接入后端数据</el-tag>
    </div>
  </div>
</template>

<script setup lang="ts">
withDefaults(
  defineProps<{
    title: string
    description: string
    icon?: string
  }>(),
  { icon: 'Box' }
)
</script>
