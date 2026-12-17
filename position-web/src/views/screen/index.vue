<template>
  <div class="screen-page">
    <header class="screen-header">
      <div class="screen-header-side">
        <span class="screen-dot"></span>
        <span>POSITION MONITOR SYSTEM</span>
      </div>
      <h1 class="screen-title">设备位置监控数据大屏</h1>
      <div class="screen-header-side is-right">
        <span class="screen-clock">{{ now }}</span>
      </div>
    </header>

    <div class="screen-body">
      <aside class="screen-col">
        <div v-for="panel in leftPanels" :key="panel" class="screen-panel">
          <div class="panel-title">{{ panel }}</div>
          <div class="panel-empty">待接入数据</div>
        </div>
      </aside>

      <section class="screen-center">
        <div class="center-ring"></div>
        <el-icon :size="46"><MapLocation /></el-icon>
        <p>地图可视化区域</p>
        <span>接入实时位置推送后在此展示设备分布与轨迹</span>
      </section>

      <aside class="screen-col">
        <div v-for="panel in rightPanels" :key="panel" class="screen-panel">
          <div class="panel-title">{{ panel }}</div>
          <div class="panel-empty">待接入数据</div>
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

<style scoped>
.screen-page {
  flex: 1;
  min-height: 0;
  width: 100%;
  display: flex;
  flex-direction: column;
  padding: 16px 20px 20px;
  overflow: hidden;
  color: #cfe6ff;
  background:
    radial-gradient(900px 420px at 50% -10%, rgba(37, 99, 235, 0.35), transparent 65%),
    radial-gradient(700px 420px at 100% 100%, rgba(6, 182, 212, 0.18), transparent 60%), #06111f;
}
.screen-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  padding-bottom: 14px;
  border-bottom: 1px solid rgba(56, 189, 248, 0.16);
}
.screen-header-side {
  width: 28%;
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 11px;
  letter-spacing: 0.16em;
  color: #5b8fc4;
}
.screen-header-side.is-right {
  justify-content: flex-end;
  letter-spacing: 0.04em;
  font-size: 13px;
  color: #9fd0ff;
}
.screen-dot {
  width: 7px;
  height: 7px;
  border-radius: 50%;
  background: #38bdf8;
  box-shadow: 0 0 10px rgba(56, 189, 248, 0.9);
}
.screen-title {
  margin: 0;
  font-size: 24px;
  font-weight: 700;
  letter-spacing: 0.12em;
  white-space: nowrap;
  background: linear-gradient(180deg, #ffffff 10%, #7dd3fc 100%);
  -webkit-background-clip: text;
  background-clip: text;
  color: transparent;
}
.screen-body {
  flex: 1;
  min-height: 0;
  display: grid;
  grid-template-columns: 300px minmax(0, 1fr) 300px;
  gap: 16px;
  padding-top: 16px;
}
.screen-col {
  display: flex;
  flex-direction: column;
  gap: 16px;
  min-height: 0;
}
.screen-panel {
  flex: 1;
  min-height: 0;
  display: flex;
  flex-direction: column;
  padding: 12px 14px;
  border: 1px solid rgba(56, 189, 248, 0.18);
  border-radius: 4px;
  background: rgba(12, 36, 66, 0.55);
  box-shadow: inset 0 0 24px rgba(37, 99, 235, 0.12);
}
.panel-title {
  padding-bottom: 8px;
  border-bottom: 1px solid rgba(56, 189, 248, 0.12);
  font-size: 13px;
  font-weight: 600;
  letter-spacing: 0.06em;
  color: #bfe3ff;
}
.panel-empty {
  flex: 1;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 12px;
  letter-spacing: 0.06em;
  color: #4a76a8;
}
.screen-center {
  position: relative;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 8px;
  border: 1px solid rgba(56, 189, 248, 0.18);
  border-radius: 6px;
  background:
    linear-gradient(rgba(56, 189, 248, 0.05) 1px, transparent 1px),
    linear-gradient(90deg, rgba(56, 189, 248, 0.05) 1px, transparent 1px), rgba(9, 28, 52, 0.6);
  background-size: 40px 40px;
  overflow: hidden;
}
.screen-center .el-icon {
  color: #38bdf8;
}
.screen-center p {
  margin: 6px 0 0;
  font-size: 16px;
  font-weight: 600;
  color: #bfe3ff;
}
.screen-center span {
  font-size: 12px;
  color: #5b8fc4;
}
.center-ring {
  position: absolute;
  width: 320px;
  height: 320px;
  border-radius: 50%;
  border: 1px dashed rgba(56, 189, 248, 0.25);
  animation: spin 24s linear infinite;
}
@keyframes spin {
  to {
    transform: rotate(360deg);
  }
}
@media (max-width: 1200px) {
  .screen-body {
    grid-template-columns: 220px minmax(0, 1fr) 220px;
  }
  .screen-title {
    font-size: 18px;
  }
}
@media (max-width: 860px) {
  .screen-header-side {
    display: none;
  }
  .screen-body {
    grid-template-columns: 1fr;
  }
  .screen-col {
    display: none;
  }
}
</style>
