<template>
  <div class="panel feed-wrap">
    <div class="panel-header">
      <span class="panel-title">实时上报流水</span>
      <span class="panel-sub">LIVE ●</span>
    </div>

    <div class="panel-body feed-body">
      <div class="feed-list" :style="{ animationDuration: `${feeds.length * 2}s` }">
        <div
          v-for="(item, idx) in [...feeds, ...feeds]"
          :key="`${idx}-${item.time}-${item.device}`"
          class="feed-row"
        >
          <span class="feed-dot" :class="`dot-${item.level}`"></span>
          <span class="feed-time">{{ item.time }}</span>
          <span class="feed-device">{{ item.device }}</span>
          <span class="feed-content">{{ item.content }}</span>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
defineProps<{
  feeds: Array<{ time: string; device: string; content: string; level: 'info' | 'warn' | 'error' }>
}>()
</script>

<style scoped>
.feed-wrap {
  flex: 1 1 0;
  min-height: 0;
}

.feed-body {
  padding: 6px 8px;
  overflow: hidden;
  position: relative;
}

/* 渐隐遮罩 */
.feed-body::before,
.feed-body::after {
  content: '';
  position: absolute;
  left: 0;
  right: 0;
  height: 20px;
  pointer-events: none;
  z-index: 2;
}
.feed-body::before {
  top: 0;
  background: linear-gradient(to bottom, rgba(6, 25, 50, 0.95), transparent);
}
.feed-body::after {
  bottom: 0;
  background: linear-gradient(to top, rgba(6, 25, 50, 0.95), transparent);
}

.feed-list {
  display: flex;
  flex-direction: column;
  gap: 4px;
  animation: feed-scroll linear infinite;
}

@keyframes feed-scroll {
  from {
    transform: translateY(0);
  }
  to {
    transform: translateY(-50%);
  }
}

.feed-row {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 12px;
  line-height: 1.5;
  padding: 5px 8px;
  border-radius: 2px;
  background: rgba(8, 28, 54, 0.4);
  border-left: 2px solid transparent;
}

.feed-dot {
  width: 5px;
  height: 5px;
  border-radius: 50%;
  flex-shrink: 0;
}
.feed-dot.dot-info {
  background: #38bdf8;
  box-shadow: 0 0 6px #38bdf8;
}
.feed-dot.dot-warn {
  background: #e6a23c;
  box-shadow: 0 0 6px #e6a23c;
}
.feed-dot.dot-error {
  background: #f56c6c;
  box-shadow: 0 0 6px #f56c6c;
}

.feed-time {
  color: #5b8fc4;
  font-family: 'Consolas', monospace;
  flex-shrink: 0;
  font-size: 11px;
}

.feed-device {
  color: #bfe3ff;
  font-weight: 600;
  font-family: 'Consolas', monospace;
  flex-shrink: 0;
  font-size: 11px;
}

.feed-content {
  color: #7aa8cc;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  flex: 1;
  min-width: 0;
}
</style>
