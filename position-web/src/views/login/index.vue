<template>
  <div class="login-page">
    <!-- 背景装饰 -->
    <div class="bg-glow bg-glow-1"></div>
    <div class="bg-glow bg-glow-2"></div>
    <div class="bg-grid"></div>

    <div class="login-card">
      <!-- 左侧品牌区 -->
      <div class="brand">
        <svg class="brand-map" viewBox="0 0 320 220" fill="none" aria-hidden="true">
          <path
            d="M8 196 C 58 152, 92 174, 132 120 S 212 92, 244 50 S 292 26, 314 16"
            stroke="rgba(125, 211, 252, 0.65)"
            stroke-width="2"
            stroke-dasharray="6 7"
            stroke-linecap="round"
          />
          <circle cx="132" cy="120" r="5" fill="#38bdf8" />
          <circle cx="132" cy="120" r="11" stroke="rgba(56,189,248,0.35)" stroke-width="2" />
          <circle cx="244" cy="50" r="5" fill="#38bdf8" />
          <circle cx="244" cy="50" r="11" stroke="rgba(56,189,248,0.35)" stroke-width="2" />
          <circle cx="314" cy="16" r="7" fill="#fff" fill-opacity="0.9" />
        </svg>

        <div class="brand-head">
          <div class="brand-logo">
            <el-icon :size="22"><MapLocation /></el-icon>
          </div>
          <span class="brand-name">位置监控平台</span>
        </div>

        <h1 class="brand-title">设备位置<br />实时监控系统</h1>
        <p class="brand-desc">高并发接入 · 实时定位 · 轨迹回放 · 越界告警</p>

        <ul class="brand-features">
          <li>
            <span class="feat-icon"
              ><el-icon :size="16"><Location /></el-icon
            ></span>
            <span>实时位置推送，秒级刷新</span>
          </li>
          <li>
            <span class="feat-icon"
              ><el-icon :size="16"><Route /></el-icon
            ></span>
            <span>历史轨迹查询与回放</span>
          </li>
          <li>
            <span class="feat-icon"
              ><el-icon :size="16"><Bell /></el-icon
            ></span>
            <span>电子围栏越界告警</span>
          </li>
        </ul>

        <div class="brand-foot">© 2026 Position Platform</div>
      </div>

      <!-- 右侧登录区 -->
      <div class="panel">
        <div class="panel-head">
          <h2>欢迎登录</h2>
          <p>请输入账号密码进入监控平台</p>
        </div>

        <el-form :model="form" class="login-form" @keyup.enter="handleLogin">
          <el-form-item>
            <el-input
              v-model="form.username"
              placeholder="请输入账号"
              size="large"
              prefix-icon="User"
              autocomplete="username"
            />
          </el-form-item>
          <el-form-item>
            <el-input
              v-model="form.password"
              type="password"
              placeholder="请输入密码"
              size="large"
              prefix-icon="Lock"
              show-password
              autocomplete="current-password"
            />
          </el-form-item>
          <el-button
            type="primary"
            size="large"
            class="login-btn"
            :loading="loading"
            @click="handleLogin"
          >
            登 录
          </el-button>
        </el-form>

        <div class="panel-tip">首次登录请使用管理员分配的账号</div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
// ref 由 unplugin-auto-import 自动导入
import { ElMessage } from 'element-plus'
import request from '@/api/request'
import { useUserStore } from '@/stores/user'

interface LoginForm {
  username: string
  password: string
}

interface LoginResponse {
  token: string
  username?: string
  nickname?: string
  avatar?: string
}

const router = useRouter()
const userStore = useUserStore()
const loading = ref<boolean>(false)
const form = reactive<LoginForm>({ username: '', password: '' })

async function handleLogin() {
  if (!form.username || !form.password) {
    ElMessage.warning('请输入账号和密码')
    return
  }
  loading.value = true
  try {
    const res = await request.post<LoginResponse>('/auth/login', form)
    userStore.setToken(res.token)
    // 后端未返回用户信息时，先用登录账号兜底，避免顶部栏信息为空
    userStore.setUserInfo({
      username: res.username || form.username,
      nickname: res.nickname || res.username || form.username,
      avatar: res.avatar
    })
    router.push('/home')
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.login-page {
  position: relative;
  height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  overflow: hidden;
  background:
    radial-gradient(1200px 600px at 15% 8%, #12305c 0%, transparent 55%),
    radial-gradient(900px 520px at 88% 92%, #0e3a5c 0%, transparent 55%),
    linear-gradient(135deg, #060d1c 0%, #0a1a33 50%, #071226 100%);
}

/* 背景光晕 */
.bg-glow {
  position: absolute;
  border-radius: 50%;
  filter: blur(90px);
  pointer-events: none;
}
.bg-glow-1 {
  width: 520px;
  height: 520px;
  top: -180px;
  left: -120px;
  background: rgba(37, 99, 235, 0.32);
}
.bg-glow-2 {
  width: 480px;
  height: 480px;
  bottom: -200px;
  right: -100px;
  background: rgba(6, 182, 212, 0.22);
}

/* 背景网格 */
.bg-grid {
  position: absolute;
  inset: 0;
  pointer-events: none;
  background-image:
    linear-gradient(rgba(56, 189, 248, 0.06) 1px, transparent 1px),
    linear-gradient(90deg, rgba(56, 189, 248, 0.06) 1px, transparent 1px);
  background-size: 48px 48px;
  -webkit-mask-image: radial-gradient(ellipse 70% 60% at 50% 50%, #000 40%, transparent 100%);
  mask-image: radial-gradient(ellipse 70% 60% at 50% 50%, #000 40%, transparent 100%);
}

.login-card {
  position: relative;
  z-index: 1;
  display: flex;
  width: 920px;
  max-width: calc(100vw - 32px);
  min-height: 544px;
  border-radius: 20px;
  overflow: hidden;
  background: #fff;
  box-shadow:
    0 30px 80px rgba(0, 0, 0, 0.55),
    0 0 0 1px rgba(255, 255, 255, 0.05);
  animation: rise 0.45s ease both;
}
@keyframes rise {
  from {
    opacity: 0;
    transform: translateY(16px);
  }
  to {
    opacity: 1;
    transform: none;
  }
}

/* 左侧品牌区 */
.brand {
  position: relative;
  width: 43%;
  padding: 40px 36px 32px;
  display: flex;
  flex-direction: column;
  color: #e8f1ff;
  overflow: hidden;
  background:
    radial-gradient(500px 320px at 18% 0%, rgba(56, 189, 248, 0.28), transparent 62%),
    linear-gradient(160deg, #0b2a4a 0%, #0a1f3d 55%, #081a33 100%);
}
.brand-map {
  position: absolute;
  right: -28px;
  bottom: 54px;
  width: 320px;
  height: 220px;
  opacity: 0.5;
  pointer-events: none;
}
.brand-head {
  display: flex;
  align-items: center;
  gap: 10px;
}
.brand-logo {
  width: 40px;
  height: 40px;
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: 11px;
  color: #fff;
  background: linear-gradient(135deg, #38bdf8 0%, #2563eb 100%);
  box-shadow: 0 6px 16px rgba(37, 99, 235, 0.45);
}
.brand-name {
  font-size: 15px;
  font-weight: 600;
  letter-spacing: 0.04em;
  color: #dbeafe;
}
.brand-title {
  margin: 44px 0 14px;
  font-size: 30px;
  line-height: 1.3;
  font-weight: 700;
  letter-spacing: 0.02em;
  background: linear-gradient(120deg, #ffffff 30%, #7dd3fc 100%);
  -webkit-background-clip: text;
  background-clip: text;
  color: transparent;
}
.brand-desc {
  margin: 0 0 30px;
  font-size: 13px;
  line-height: 1.7;
  color: #94b6d8;
  letter-spacing: 0.02em;
}
.brand-features {
  list-style: none;
  margin: 0;
  padding: 0;
  display: flex;
  flex-direction: column;
  gap: 14px;
}
.brand-features li {
  display: flex;
  align-items: center;
  gap: 10px;
  font-size: 13px;
  color: #c7ddf5;
}
.feat-icon {
  width: 28px;
  height: 28px;
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: 8px;
  color: #7dd3fc;
  background: rgba(56, 189, 248, 0.12);
  border: 1px solid rgba(56, 189, 248, 0.2);
}
.brand-foot {
  margin-top: auto;
  padding-top: 24px;
  font-size: 11px;
  color: #5b7ba3;
  letter-spacing: 0.06em;
}

/* 右侧登录区 */
.panel {
  flex: 1;
  padding: 52px 48px;
  display: flex;
  flex-direction: column;
  justify-content: center;
  background: #fff;
}
.panel-head h2 {
  margin: 0;
  font-size: 24px;
  font-weight: 700;
  color: #0f172a;
}
.panel-head p {
  margin: 8px 0 32px;
  font-size: 13px;
  color: #64748b;
}
.login-form :deep(.el-form-item) {
  margin-bottom: 20px;
}
.login-form :deep(.el-input__wrapper) {
  border-radius: 10px;
  padding: 4px 12px;
  box-shadow: 0 0 0 1px #e2e8f0 inset;
  transition: box-shadow 0.2s;
}
.login-form :deep(.el-input__wrapper:hover) {
  box-shadow: 0 0 0 1px #cbd5e1 inset;
}
.login-form :deep(.el-input__wrapper.is-focus) {
  box-shadow:
    0 0 0 1px #3b82f6 inset,
    0 0 0 3px rgba(59, 130, 246, 0.12);
}
.login-form :deep(.el-input__inner) {
  height: 40px;
}
.login-btn.el-button {
  width: 100%;
  height: 46px;
  margin-top: 6px;
  border: none;
  border-radius: 10px;
  font-size: 15px;
  font-weight: 600;
  letter-spacing: 2px;
  background: linear-gradient(135deg, #2563eb 0%, #3b82f6 50%, #0ea5e9 100%);
  box-shadow: 0 8px 20px rgba(37, 99, 235, 0.35);
  transition:
    transform 0.15s,
    box-shadow 0.2s;
}
.login-btn.el-button:hover,
.login-btn.el-button:focus {
  background: linear-gradient(135deg, #1d4ed8 0%, #2563eb 50%, #0284c7 100%);
  box-shadow: 0 12px 26px rgba(37, 99, 235, 0.45);
  transform: translateY(-1px);
}
.login-btn.el-button:active {
  transform: translateY(0);
}
.panel-tip {
  margin-top: 26px;
  font-size: 12px;
  color: #94a3b8;
  text-align: center;
}

/* 响应式：窄屏隐藏品牌区 */
@media (max-width: 820px) {
  .brand {
    display: none;
  }
  .login-card {
    width: 420px;
    min-height: auto;
  }
  .panel {
    padding: 40px 28px;
  }
}
</style>
