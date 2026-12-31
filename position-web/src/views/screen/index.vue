<template>
  <div class="screen-root">
    <ScreenHeader :now="now" />

    <div class="screen-body">
      <!-- 左栏：3 块，比例 1:2:2 -->
      <aside class="screen-col">
        <StatCard :stats="stats" class="col-grow-1" />
        <OnlineTrend :trend="onlineTrend" class="col-grow-2" />
        <AlertStats :alerts="alertList" class="col-grow-2" />
      </aside>

      <!-- 中央地图 -->
      <MapPanel class="screen-map" />

      <!-- 右栏：3 块，比例 1:2:1.5 -->
      <aside class="screen-col">
        <StatusPie :stats="statusStats" class="col-grow-1" />
        <RegionBar :regions="regionList" class="col-grow-2" />
        <RealtimeFeed :feeds="feedList" class="col-grow-15" />
      </aside>
    </div>
  </div>
</template>

<script setup lang="ts">
import dayjs from '@/utils/dayjs'
import ScreenHeader from './components/ScreenHeader.vue'
import StatCard from './components/StatCard.vue'
import OnlineTrend from './components/OnlineTrend.vue'
import AlertStats from './components/AlertStats.vue'
import MapPanel from './components/MapPanel.vue'
import StatusPie from './components/StatusPie.vue'
import RegionBar from './components/RegionBar.vue'
import RealtimeFeed from './components/RealtimeFeed.vue'

// ---------- 静态数据 ----------

/** 顶部指标卡 */
const stats = [
  { label: '设备总数', value: 1286, unit: '台', accent: '#38bdf8', delta: '+12' },
  { label: '在线', value: 1042, unit: '台', accent: '#67c23a', delta: '+8' },
  { label: '离线', value: 198, unit: '台', accent: '#909399', delta: '-3' },
  { label: '故障', value: 36, unit: '台', accent: '#f56c6c', delta: '+2' }
]

/** 在线趋势（24 小时，整点） */
const onlineTrend = Array.from({ length: 24 }, (_, i) => ({
  time: `${String(i).padStart(2, '0')}:00`,
  value: 980 + Math.round(Math.sin(i / 3) * 40 + (i > 6 && i < 22 ? 50 : 0) + Math.random() * 20)
}))

/** 告警统计 */
const alertList = [
  { name: '设备离线', value: 48, color: '#909399' },
  { name: '低电量', value: 27, color: '#e6a23c' },
  { name: '超速告警', value: 18, color: '#f56c6c' },
  { name: '围栏越界', value: 12, color: '#c678dd' },
  { name: '信号丢失', value: 9, color: '#63b3ed' }
]

/** 状态分布（饼图） */
const statusStats = [
  { name: '在线', value: 1042, color: '#67c23a' },
  { name: '离线', value: 198, color: '#909399' },
  { name: '故障', value: 36, color: '#f56c6c' },
  { name: '停用', value: 10, color: '#e6a23c' }
]

/** 区域分布（横向柱状图） */
const regionList = [
  { name: '华东区', value: 342 },
  { name: '华南区', value: 286 },
  { name: '华北区', value: 258 },
  { name: '西南区', value: 174 },
  { name: '西北区', value: 112 },
  { name: '东北区', value: 86 }
]

/** 实时上报流水 */
const feedList = [
  { time: '14:23:18', device: 'GPS-A0128', content: '上报位置 121.47°E, 31.23°N', level: 'info' },
  { time: '14:23:12', device: 'GPS-B0064', content: '围栏越界告警', level: 'warn' },
  { time: '14:23:05', device: 'GPS-C0231', content: '设备离线超时', level: 'error' },
  { time: '14:22:58', device: 'GPS-A0087', content: '上报位置 116.40°E, 39.90°N', level: 'info' },
  { time: '14:22:51', device: 'GPS-D0015', content: '低电量告警 18%', level: 'warn' },
  { time: '14:22:44', device: 'GPS-B0199', content: '上报位置 113.26°E, 23.13°N', level: 'info' },
  { time: '14:22:36', device: 'GPS-A0205', content: '信号丢失 3 分钟', level: 'warn' },
  { time: '14:22:29', device: 'GPS-C0078', content: '上报位置 104.06°E, 30.67°N', level: 'info' },
  { time: '14:22:22', device: 'GPS-B0312', content: '超速告警 128km/h', level: 'error' },
  { time: '14:22:15', device: 'GPS-A0156', content: '上报位置 120.15°E, 30.28°N', level: 'info' }
]

// ---------- 时钟 ----------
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
.screen-root {
  display: flex;
  flex-direction: column;
  min-height: 0;
  flex: 1;
  overflow: hidden;
  background:
    radial-gradient(900px 420px at 50% -10%, rgba(37, 99, 235, 0.35), transparent 65%),
    radial-gradient(700px 420px at 100% 100%, rgba(6, 182, 212, 0.18), transparent 60%), #06111f;
  padding: 12px 16px 16px;
  color: #cfe6ff;
}

.screen-body {
  display: grid;
  grid-template-columns: 300px minmax(0, 1fr) 300px;
  gap: 12px;
  min-height: 0;
  flex: 1;
  padding-top: 10px;
}

.screen-col {
  display: flex;
  flex-direction: column;
  gap: 10px;
  min-height: 0;
}

/* flex-grow 比例类 — 控制同一列内组件高度分配 */
.col-grow-1 {
  flex: 1 1 0;
  min-height: 0;
}
.col-grow-15 {
  flex: 1.5 1 0;
  min-height: 0;
}
.col-grow-2 {
  flex: 2 1 0;
  min-height: 0;
}

.screen-map {
  min-height: 0;
}

@media (max-width: 1200px) {
  .screen-body {
    grid-template-columns: 240px minmax(0, 1fr) 240px;
  }
}
@media (max-width: 860px) {
  .screen-body {
    grid-template-columns: 1fr;
    overflow-y: auto;
  }
  .screen-col {
    flex: 0 0 auto;
  }
}
</style>

<!-- 全局面板样式，穿透到子组件 -->
<style>
.screen-root .panel {
  display: flex;
  flex-direction: column;
  min-height: 0;
  background: linear-gradient(180deg, rgba(12, 42, 78, 0.8) 0%, rgba(6, 25, 50, 0.7) 100%);
  border: 1px solid rgba(56, 189, 248, 0.2);
  border-radius: 2px;
  position: relative;
  overflow: hidden;
}

/* 四角装饰 */
.screen-root .panel::before,
.screen-root .panel::after {
  content: '';
  position: absolute;
  width: 12px;
  height: 12px;
  border-color: #38bdf8;
  border-style: solid;
  pointer-events: none;
  z-index: 3;
}
.screen-root .panel::before {
  top: -1px;
  left: -1px;
  border-width: 1px 0 0 1px;
}
.screen-root .panel::after {
  bottom: -1px;
  right: -1px;
  border-width: 0 1px 1px 0;
}

.panel-header {
  flex: 0 0 30px;
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 0 12px;
  background: linear-gradient(90deg, rgba(56, 189, 248, 0.15) 0%, rgba(56, 189, 248, 0) 100%);
  border-bottom: 1px solid rgba(56, 189, 248, 0.18);
  position: relative;
}
.panel-header::before {
  content: '';
  position: absolute;
  left: 0;
  top: 50%;
  width: 3px;
  height: 14px;
  transform: translateY(-50%);
  background: linear-gradient(180deg, #38bdf8, #0ea5e9);
  border-radius: 0 2px 2px 0;
  box-shadow: 0 0 6px rgba(56, 189, 248, 0.6);
}
.panel-title {
  font-size: 13px;
  font-weight: 600;
  letter-spacing: 0.08em;
  color: #bfe3ff;
}
.panel-sub {
  font-size: 11px;
  color: #5b8fc4;
  margin-left: auto;
}

.panel-body {
  flex: 1 1 auto;
  min-height: 0;
  padding: 8px 10px;
  position: relative;
}
</style>
