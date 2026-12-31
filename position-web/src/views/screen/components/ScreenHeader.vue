<template>
  <header class="screen-header">
    <div class="header-side header-left">
      <span class="header-dot"></span>
      <span class="header-text">POSITION MONITOR SYSTEM</span>
    </div>

    <h1 class="header-title">
      <span class="title-deco left">◆</span>
      设备位置监控数据大屏
      <span class="title-deco right">◆</span>
    </h1>

    <div class="header-side header-right">
      <span class="header-text">{{ now }}</span>
      <span class="header-live">LIVE</span>
    </div>

    <!-- 装饰线 -->
    <div class="header-line"></div>
  </header>
</template>

<script setup lang="ts">
defineProps<{ now: string }>()
</script>

<style scoped>
.screen-header {
  position: relative;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  padding-bottom: 10px;
}

.header-side {
  display: flex;
  align-items: center;
  gap: 10px;
  width: 28%;
}
.header-left {
  font-size: 11px;
  letter-spacing: 0.2em;
  color: #5b8fc4;
}
.header-right {
  justify-content: flex-end;
  font-size: 13px;
  letter-spacing: 0.06em;
  color: #9fd0ff;
  font-family: 'Consolas', monospace;
}

.header-dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  background: #38bdf8;
  box-shadow: 0 0 12px rgba(56, 189, 248, 0.9);
  animation: blink 2s ease-in-out infinite;
}
@keyframes blink {
  0%,
  100% {
    opacity: 1;
  }
  50% {
    opacity: 0.4;
  }
}

.header-live {
  display: inline-block;
  font-size: 10px;
  letter-spacing: 0.1em;
  color: #f56c6c;
  padding: 1px 6px;
  border: 1px solid rgba(245, 108, 108, 0.5);
  border-radius: 2px;
  font-family: sans-serif;
  animation: live-pulse 1.5s ease-in-out infinite;
}
@keyframes live-pulse {
  0%,
  100% {
    box-shadow: 0 0 0 0 rgba(245, 108, 108, 0.5);
  }
  50% {
    box-shadow: 0 0 0 4px rgba(245, 108, 108, 0);
  }
}

.header-title {
  margin: 0;
  display: flex;
  align-items: center;
  gap: 12px;
  background: linear-gradient(180deg, #ffffff 10%, #7dd3fc 100%);
  -webkit-background-clip: text;
  background-clip: text;
  color: transparent;
  font-size: 24px;
  font-weight: 700;
  letter-spacing: 0.12em;
  white-space: nowrap;
  text-shadow: 0 0 24px rgba(56, 189, 248, 0.3);
}
.title-deco {
  color: #38bdf8;
  font-size: 14px;
  -webkit-text-fill-color: #38bdf8;
}

.header-line {
  position: absolute;
  bottom: 0;
  left: 0;
  right: 0;
  height: 1px;
  background: linear-gradient(
    90deg,
    transparent 0%,
    rgba(56, 189, 248, 0.4) 20%,
    rgba(56, 189, 248, 0.6) 50%,
    rgba(56, 189, 248, 0.4) 80%,
    transparent 100%
  );
}
.header-line::after {
  content: '';
  position: absolute;
  top: -2px;
  left: 50%;
  transform: translateX(-50%);
  width: 60px;
  height: 2px;
  background: linear-gradient(90deg, transparent, #38bdf8, transparent);
  box-shadow: 0 0 8px rgba(56, 189, 248, 0.8);
}

@media (max-width: 1200px) {
  .header-title {
    font-size: 18px;
  }
}
@media (max-width: 860px) {
  .header-side {
    display: none;
  }
}
</style>
