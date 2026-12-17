<template>
  <div class="home-page">
    <!-- 欢迎横幅 -->
    <section class="welcome">
      <div class="welcome-text">
        <p class="welcome-hello">{{ greeting }}，{{ displayName }}</p>
        <h2 class="welcome-title">欢迎使用设备位置实时监控平台</h2>
        <p class="welcome-sub">实时掌握设备位置动态，轨迹查询、设备管理、越界告警一站搞定</p>
      </div>
      <div class="welcome-date">
        <span class="date-day">{{ today }}</span>
        <span class="date-week">{{ week }}</span>
      </div>
    </section>

    <!-- 数据概览（后端接口接入后替换为实时统计） -->
    <section class="stat-grid">
      <div v-for="item in stats" :key="item.label" class="stat-card">
        <div class="stat-icon" :style="{ background: item.bg, color: item.color }">
          <el-icon :size="22"><component :is="item.icon" /></el-icon>
        </div>
        <div class="stat-info">
          <p class="stat-label">{{ item.label }}</p>
          <p class="stat-value">{{ item.value }}</p>
        </div>
      </div>
    </section>

    <section class="home-grid">
      <!-- 快捷入口 -->
      <div class="panel">
        <div class="panel-head">
          <h3>快捷入口</h3>
          <span>常用功能一键直达</span>
        </div>
        <div class="entry-grid">
          <button
            v-for="entry in entries"
            :key="entry.path"
            type="button"
            class="entry"
            @click="router.push(entry.path)"
          >
            <span class="entry-icon" :style="{ background: entry.bg, color: entry.color }">
              <el-icon :size="20"><component :is="entry.icon" /></el-icon>
            </span>
            <span class="entry-title">{{ entry.title }}</span>
            <span class="entry-desc">{{ entry.desc }}</span>
          </button>
        </div>
      </div>

      <!-- 平台能力 -->
      <div class="panel">
        <div class="panel-head">
          <h3>平台能力</h3>
          <span>核心特性</span>
        </div>
        <ul class="feature-list">
          <li v-for="feat in features" :key="feat.title">
            <span class="feat-dot"></span>
            <div class="feat-body">
              <p class="feat-title">{{ feat.title }}</p>
              <p class="feat-desc">{{ feat.desc }}</p>
            </div>
          </li>
        </ul>
      </div>
    </section>
  </div>
</template>

<script setup lang="ts">
import dayjs from '@/utils/dayjs'
import { useUserStore } from '@/stores/user'

interface StatItem {
  label: string
  value: string
  icon: string
  color: string
  bg: string
}

interface EntryItem {
  title: string
  desc: string
  path: string
  icon: string
  color: string
  bg: string
}

interface FeatureItem {
  title: string
  desc: string
}

const router = useRouter()
const userStore = useUserStore()

const displayName = computed(
  () => userStore.userInfo.nickname || userStore.userInfo.username || '管理员'
)

const greeting = computed(() => {
  const hour = new Date().getHours()
  if (hour < 6) return '凌晨好'
  if (hour < 9) return '早上好'
  if (hour < 12) return '上午好'
  if (hour < 14) return '中午好'
  if (hour < 18) return '下午好'
  return '晚上好'
})

const today = dayjs().format('YYYY年MM月DD日')
const week = dayjs().format('dddd')

const stats: StatItem[] = [
  { label: '设备总数', value: '--', icon: 'Cpu', color: '#2563eb', bg: 'rgba(37, 99, 235, 0.1)' },
  {
    label: '在线设备',
    value: '--',
    icon: 'Connection',
    color: '#10b981',
    bg: 'rgba(16, 185, 129, 0.1)'
  },
  {
    label: '今日上报',
    value: '--',
    icon: 'Upload',
    color: '#f59e0b',
    bg: 'rgba(245, 158, 11, 0.12)'
  },
  { label: '待处理告警', value: '--', icon: 'Bell', color: '#ef4444', bg: 'rgba(239, 68, 68, 0.1)' }
]

const entries: EntryItem[] = [
  {
    title: '实时监控',
    desc: '查看设备实时位置',
    path: '/monitor',
    icon: 'Location',
    color: '#2563eb',
    bg: 'rgba(37, 99, 235, 0.1)'
  },
  {
    title: '轨迹回放',
    desc: '历史轨迹查询与回放',
    path: '/track',
    icon: 'Route',
    color: '#0ea5e9',
    bg: 'rgba(14, 165, 233, 0.1)'
  },
  {
    title: '设备管理',
    desc: '设备接入与分组维护',
    path: '/device',
    icon: 'Cpu',
    color: '#8b5cf6',
    bg: 'rgba(139, 92, 246, 0.1)'
  },
  {
    title: '数据大屏',
    desc: '大屏可视化展示',
    path: '/screen',
    icon: 'DataBoard',
    color: '#f59e0b',
    bg: 'rgba(245, 158, 11, 0.12)'
  }
]

const features: FeatureItem[] = [
  { title: '高并发接入', desc: 'MQTT 接入 + Kafka 削峰，支持海量设备实时上报' },
  { title: '实时位置推送', desc: 'SSE 服务端推送，秒级更新设备最新位置' },
  { title: '时序轨迹存储', desc: 'TDengine 存储轨迹点，支持历史轨迹回放' },
  { title: '权限与安全', desc: 'RBAC 权限控制、单点登录与全量操作日志审计' }
]
</script>

<style scoped>
.home-page {
  display: flex;
  flex-direction: column;
  gap: 16px;
}
.welcome {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 20px;
  padding: 24px 28px;
  border-radius: 14px;
  color: #e8f1ff;
  background:
    radial-gradient(520px 240px at 88% 10%, rgba(56, 189, 248, 0.35), transparent 65%),
    linear-gradient(120deg, #0b2a4a 0%, #123f6e 55%, #0d5c8c 100%);
  box-shadow: 0 10px 24px rgba(11, 42, 74, 0.18);
}
.welcome-hello {
  margin: 0 0 6px;
  font-size: 13px;
  color: #9ec5ea;
  letter-spacing: 0.02em;
}
.welcome-title {
  margin: 0 0 8px;
  font-size: 22px;
  font-weight: 700;
  letter-spacing: 0.02em;
  color: #fff;
}
.welcome-sub {
  margin: 0;
  font-size: 13px;
  color: #b6d4ee;
}
.welcome-date {
  display: flex;
  flex-direction: column;
  align-items: flex-end;
  gap: 4px;
  white-space: nowrap;
}
.date-day {
  font-size: 18px;
  font-weight: 600;
  color: #fff;
}
.date-week {
  font-size: 12px;
  color: #9ec5ea;
}
.stat-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 16px;
}
.stat-card {
  display: flex;
  align-items: center;
  gap: 14px;
  padding: 18px 20px;
  border-radius: 12px;
  border: 1px solid #eef2f7;
  background: #fff;
  box-shadow: 0 2px 10px rgba(15, 23, 42, 0.04);
}
.stat-icon {
  width: 46px;
  height: 46px;
  flex-shrink: 0;
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: 12px;
}
.stat-label {
  margin: 0;
  font-size: 13px;
  color: #64748b;
}
.stat-value {
  margin: 6px 0 0;
  font-size: 24px;
  font-weight: 700;
  line-height: 1;
  color: #0f172a;
}
.home-grid {
  display: grid;
  grid-template-columns: 1.4fr 1fr;
  gap: 16px;
}
.panel {
  padding: 18px 20px;
  border-radius: 12px;
  border: 1px solid #eef2f7;
  background: #fff;
  box-shadow: 0 2px 10px rgba(15, 23, 42, 0.04);
}
.panel-head {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  margin-bottom: 16px;
}
.panel-head h3 {
  margin: 0;
  font-size: 15px;
  font-weight: 600;
  color: #0f172a;
}
.panel-head span {
  font-size: 12px;
  color: #94a3b8;
}
.entry-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 12px;
}
.entry {
  display: flex;
  flex-direction: column;
  align-items: flex-start;
  gap: 6px;
  padding: 14px 16px;
  border-radius: 10px;
  border: 1px solid #eef2f7;
  background: #fafcff;
  cursor: pointer;
  text-align: left;
  font-family: inherit;
  transition:
    border-color 0.18s,
    box-shadow 0.18s,
    transform 0.18s;
}
.entry:hover {
  border-color: #bfdbfe;
  background: #fff;
  box-shadow: 0 6px 16px rgba(37, 99, 235, 0.1);
  transform: translateY(-2px);
}
.entry-icon {
  width: 38px;
  height: 38px;
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: 10px;
  margin-bottom: 2px;
}
.entry-title {
  font-size: 14px;
  font-weight: 600;
  color: #1e293b;
}
.entry-desc {
  font-size: 12px;
  color: #94a3b8;
}
.feature-list {
  list-style: none;
  margin: 0;
  padding: 0;
  display: flex;
  flex-direction: column;
  gap: 14px;
}
.feature-list li {
  display: flex;
  align-items: flex-start;
  gap: 10px;
}
.feat-dot {
  width: 8px;
  height: 8px;
  margin-top: 6px;
  flex-shrink: 0;
  border-radius: 50%;
  background: linear-gradient(135deg, #38bdf8, #2563eb);
  box-shadow: 0 0 0 3px rgba(56, 189, 248, 0.15);
}
.feat-title {
  margin: 0;
  font-size: 13px;
  font-weight: 600;
  color: #1e293b;
}
.feat-desc {
  margin: 3px 0 0;
  font-size: 12px;
  line-height: 1.6;
  color: #64748b;
}

@media (max-width: 1100px) {
  .stat-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
  .home-grid {
    grid-template-columns: 1fr;
  }
}
@media (max-width: 640px) {
  .stat-grid {
    grid-template-columns: 1fr;
  }
  .welcome {
    flex-direction: column;
    align-items: flex-start;
  }
  .welcome-date {
    align-items: flex-start;
  }
}
</style>
