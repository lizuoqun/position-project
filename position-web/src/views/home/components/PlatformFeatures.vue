<template>
  <!-- 平台能力 -->
  <div
    class="rounded-xl border border-[#eef2f7] bg-white px-5 py-[18px] shadow-[0_2px_10px_rgba(15,23,42,0.04)]"
  >
    <div class="mb-4 flex items-baseline justify-between">
      <h3 class="font-semibold text-[#0f172a]">平台能力</h3>
      <span class="text-[#94a3b8]">核心特性</span>
    </div>
    <ul class="m-0 flex list-none flex-col gap-3.5 p-0">
      <li v-for="feat in features" :key="feat.title" class="flex items-start gap-2.5">
        <span
          class="mt-1.5 h-2 w-2 shrink-0 rounded-full bg-[linear-gradient(135deg,#38bdf8,#2563eb)] shadow-[0_0_0_3px_rgba(56,189,248,0.15)]"
        ></span>
        <div>
          <p class="font-semibold text-[#1e293b]">{{ feat.title }}</p>
          <p class="mt-[3px] leading-[1.6] text-[#64748b]">{{ feat.desc }}</p>
        </div>
      </li>
    </ul>
  </div>
</template>

<script setup lang="ts">
interface FeatureItem {
  title: string
  desc: string
}

const features: FeatureItem[] = [
  { title: '高并发接入', desc: 'MQTT 接入 + Kafka 削峰，支持海量设备实时上报' },
  { title: '实时位置推送', desc: 'SSE 服务端推送，秒级更新设备最新位置' },
  { title: '时序轨迹存储', desc: 'TDengine 存储轨迹点，支持历史轨迹回放' },
  { title: '权限与安全', desc: 'RBAC 权限控制、单点登录与全量操作日志审计' }
]
</script>
