<template>
  <header class="app-header">
    <div class="header-left">
      <button
        class="collapse-btn"
        type="button"
        :title="collapsed ? '展开菜单' : '收起菜单'"
        @click="emit('toggle')"
      >
        <el-icon :size="18">
          <Expand v-if="collapsed" />
          <Fold v-else />
        </el-icon>
      </button>

      <div class="brand">
        <div class="brand-logo">
          <el-icon :size="20"><MapLocation /></el-icon>
        </div>
        <div class="brand-text">
          <span class="brand-title">设备位置实时监控平台</span>
          <span class="brand-sub">DEVICE POSITION MONITOR</span>
        </div>
      </div>

      <el-breadcrumb class="breadcrumb" separator="/">
        <el-breadcrumb-item :to="{ path: '/home' }">首页</el-breadcrumb-item>
        <el-breadcrumb-item v-if="currentTitle && currentTitle !== '首页'">
          {{ currentTitle }}
        </el-breadcrumb-item>
      </el-breadcrumb>
    </div>

    <div class="header-right">
      <el-dropdown trigger="click" @command="handleCommand">
        <div class="user-box">
          <el-avatar :size="32" :src="userStore.userInfo.avatar" class="user-avatar">
            {{ avatarText }}
          </el-avatar>
          <div class="user-meta">
            <span class="user-name">{{ displayName }}</span>
            <span class="user-role">在线</span>
          </div>
          <el-icon class="user-arrow"><ArrowDown /></el-icon>
        </div>
        <template #dropdown>
          <el-dropdown-menu>
            <el-dropdown-item disabled>
              <el-icon><User /></el-icon>个人中心
            </el-dropdown-item>
            <el-dropdown-item divided command="logout">
              <el-icon><SwitchButton /></el-icon>退出登录
            </el-dropdown-item>
          </el-dropdown-menu>
        </template>
      </el-dropdown>
    </div>
  </header>
</template>

<script setup lang="ts">
import { ElMessageBox } from 'element-plus'
import { useUserStore } from '@/stores/user'

defineProps<{ collapsed: boolean }>()
const emit = defineEmits<{ toggle: [] }>()

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

const currentTitle = computed(() => route.meta.title || '')
const displayName = computed(
  () => userStore.userInfo.nickname || userStore.userInfo.username || '管理员'
)
const avatarText = computed(() => displayName.value.slice(0, 1).toUpperCase())

function handleCommand(command: string) {
  if (command !== 'logout') return
  ElMessageBox.confirm('确定要退出登录吗？', '退出登录', {
    confirmButtonText: '退出',
    cancelButtonText: '取消',
    type: 'warning'
  })
    .then(() => {
      // 后续接入后端后可先调用 authApi.logout() 清理服务端会话
      userStore.logout()
      router.replace('/login')
    })
    .catch(() => {
      // 取消退出
    })
}
</script>

<style scoped>
.app-header {
  position: relative;
  z-index: 10;
  height: 60px;
  flex-shrink: 0;
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 20px 0 12px;
  background: #fff;
  box-shadow: 0 1px 4px rgba(15, 23, 42, 0.08);
}
.header-left {
  display: flex;
  align-items: center;
  min-width: 0;
}
.collapse-btn {
  width: 36px;
  height: 36px;
  display: flex;
  align-items: center;
  justify-content: center;
  border: none;
  border-radius: 8px;
  background: transparent;
  color: #64748b;
  cursor: pointer;
  transition: background 0.18s;
}
.collapse-btn:hover {
  background: #f1f5f9;
  color: #2563eb;
}
.brand {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 0 20px 0 6px;
  border-right: 1px solid #e2e8f0;
}
.brand-logo {
  width: 34px;
  height: 34px;
  flex-shrink: 0;
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: 10px;
  color: #fff;
  background: linear-gradient(135deg, #38bdf8 0%, #2563eb 100%);
  box-shadow: 0 4px 12px rgba(37, 99, 235, 0.35);
}
.brand-text {
  display: flex;
  flex-direction: column;
  line-height: 1.25;
  white-space: nowrap;
}
.brand-title {
  font-size: 16px;
  font-weight: 700;
  color: #0f172a;
  letter-spacing: 0.02em;
}
.brand-sub {
  font-size: 10px;
  color: #94a3b8;
  letter-spacing: 0.18em;
}
.breadcrumb {
  margin-left: 20px;
}
.header-right {
  display: flex;
  align-items: center;
}
.user-box {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 6px 10px;
  border-radius: 10px;
  cursor: pointer;
  transition: background 0.18s;
}
.user-box:hover {
  background: #f1f5f9;
}
.user-avatar {
  flex-shrink: 0;
  font-weight: 600;
  color: #fff;
  background: linear-gradient(135deg, #38bdf8 0%, #2563eb 100%);
}
.user-meta {
  display: flex;
  flex-direction: column;
  line-height: 1.25;
}
.user-name {
  font-size: 13px;
  font-weight: 600;
  color: #1e293b;
}
.user-role {
  font-size: 11px;
  color: #10b981;
}
.user-role::before {
  content: '';
  display: inline-block;
  width: 6px;
  height: 6px;
  margin-right: 4px;
  border-radius: 50%;
  background: #10b981;
  vertical-align: 1px;
}
.user-arrow {
  font-size: 12px;
  color: #94a3b8;
}

@media (max-width: 960px) {
  .breadcrumb {
    display: none;
  }
}
@media (max-width: 640px) {
  .brand-sub {
    display: none;
  }
  .brand-title {
    font-size: 14px;
  }
  .user-meta {
    display: none;
  }
}
</style>
