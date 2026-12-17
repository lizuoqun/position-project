<template>
  <div class="placeholder-page">
    <div class="placeholder-card">
      <div class="ph-icon">
        <el-icon :size="30"><component :is="icon" /></el-icon>
      </div>
      <h3 class="ph-title">{{ title }}</h3>
      <p class="ph-desc">{{ description }}</p>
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

<style scoped>
.placeholder-page {
  height: 100%;
  min-height: 420px;
  display: flex;
  align-items: center;
  justify-content: center;
}
.placeholder-card {
  width: 480px;
  max-width: 100%;
  padding: 48px 36px;
  border-radius: 14px;
  border: 1px solid #eef2f7;
  background: #fff;
  box-shadow: 0 2px 10px rgba(15, 23, 42, 0.04);
  text-align: center;
}
.ph-icon {
  width: 68px;
  height: 68px;
  margin: 0 auto 18px;
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: 18px;
  color: #2563eb;
  background: linear-gradient(135deg, rgba(56, 189, 248, 0.16) 0%, rgba(37, 99, 235, 0.12) 100%);
}
.ph-title {
  margin: 0 0 10px;
  font-size: 18px;
  font-weight: 600;
  color: #0f172a;
}
.ph-desc {
  margin: 0 0 22px;
  font-size: 13px;
  line-height: 1.7;
  color: #64748b;
}
</style>
