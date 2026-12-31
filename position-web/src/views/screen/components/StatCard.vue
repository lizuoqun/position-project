<template>
  <div class="panel stat-card">
    <div class="panel-header">
      <span class="panel-title">设备总览</span>
      <span class="panel-sub">实时 · 全租户</span>
    </div>

    <div class="panel-body stat-body">
      <div v-for="item in stats" :key="item.label" class="stat-item">
        <div class="stat-top">
          <span class="stat-label">{{ item.label }}</span>
          <span class="stat-delta" :class="deltaClass(item.delta)">
            {{ item.delta.startsWith('-') ? '' : '+' }}{{ item.delta }}
          </span>
        </div>
        <div
          class="stat-value"
          :style="{ color: item.accent, textShadow: `0 0 16px ${item.accent}55` }"
        >
          {{ item.value.toLocaleString() }}
        </div>
        <div class="stat-unit">{{ item.unit }}</div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
defineProps<{
  stats: Array<{
    label: string
    value: number
    unit: string
    accent: string
    delta: string
  }>
}>()

const deltaClass = (delta: string) => {
  const d = Number(delta)
  if (d > 0) return 'up'
  if (d < 0) return 'down'
  return 'flat'
}
</script>

<style scoped>
.stat-body {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 10px;
}

.stat-item {
  position: relative;
  padding: 10px 12px;
  background: linear-gradient(135deg, rgba(8, 28, 54, 0.7) 0%, rgba(6, 20, 42, 0.8) 100%);
  border: 1px solid rgba(56, 189, 248, 0.12);
  border-radius: 2px;
  overflow: hidden;
}
.stat-item::after {
  content: '';
  position: absolute;
  top: 0;
  right: 0;
  width: 40px;
  height: 40px;
  background: radial-gradient(circle at top right, rgba(56, 189, 248, 0.15), transparent 70%);
  pointer-events: none;
}

.stat-top {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.stat-label {
  font-size: 12px;
  color: #7a9ec4;
  letter-spacing: 0.04em;
}

.stat-delta {
  font-size: 11px;
  padding: 1px 5px;
  border-radius: 2px;
  font-family: 'Consolas', monospace;
}
.stat-delta.up {
  color: #67c23a;
  background: rgba(103, 194, 58, 0.15);
}
.stat-delta.down {
  color: #f56c6c;
  background: rgba(245, 108, 108, 0.15);
}
.stat-delta.flat {
  color: #909399;
  background: rgba(144, 147, 153, 0.15);
}

.stat-value {
  font-size: 28px;
  font-weight: 700;
  font-family: 'DIN Alternate', 'Impact', sans-serif;
  line-height: 1.1;
  margin-top: 6px;
}

.stat-unit {
  font-size: 11px;
  color: #5b8fc4;
  margin-top: 2px;
}
</style>
