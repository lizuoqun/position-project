<template>
  <div
    class="relative flex h-screen items-center justify-center overflow-hidden bg-[radial-gradient(1200px_600px_at_15%_8%,#12305c_0%,transparent_55%),radial-gradient(900px_520px_at_88%_92%,#0e3a5c_0%,transparent_55%),linear-gradient(135deg,#060d1c_0%,#0a1a33_50%,#071226_100%)]"
  >
    <!-- 背景装饰 -->
    <div
      class="pointer-events-none absolute -top-[180px] -left-[120px] h-[520px] w-[520px] rounded-full bg-[rgba(37,99,235,0.32)] blur-[90px]"
    ></div>
    <div
      class="pointer-events-none absolute -right-[100px] -bottom-[200px] h-[480px] w-[480px] rounded-full bg-[rgba(6,182,212,0.22)] blur-[90px]"
    ></div>
    <div
      class="pointer-events-none absolute inset-0 bg-[linear-gradient(rgba(56,189,248,0.06)_1px,transparent_1px),linear-gradient(90deg,rgba(56,189,248,0.06)_1px,transparent_1px)] [background-size:48px_48px] [mask-image:radial-gradient(ellipse_70%_60%_at_50%_50%,#000_40%,transparent_100%)]"
    ></div>

    <div
      class="relative z-[1] flex min-h-[544px] w-[920px] max-w-[calc(100vw-32px)] animate-rise overflow-hidden rounded-[20px] bg-white shadow-[0_30px_80px_rgba(0,0,0,0.55),0_0_0_1px_rgba(255,255,255,0.05)] max-[820px]:min-h-0 max-[820px]:w-[420px]"
    >
      <!-- 左侧品牌区 -->
      <div
        class="relative flex w-[43%] flex-col overflow-hidden bg-[radial-gradient(500px_320px_at_18%_0%,rgba(56,189,248,0.28),transparent_62%),linear-gradient(160deg,#0b2a4a_0%,#0a1f3d_55%,#081a33_100%)] px-9 pt-10 pb-8 text-[#e8f1ff] max-[820px]:hidden"
      >
        <svg
          class="pointer-events-none absolute -right-7 bottom-[54px] h-[220px] w-[320px] opacity-50"
          viewBox="0 0 320 220"
          fill="none"
          aria-hidden="true"
        >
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

        <div class="flex items-center gap-2.5">
          <SvgIcon name="logo" :size="40" class="drop-shadow-[0_6px_16px_rgba(37,99,235,0.45)]" />
          <span class="text-[15px] font-semibold tracking-[0.04em] text-[#dbeafe]"
            >位置监控平台</span
          >
        </div>

        <h1
          class="mt-11 mb-3.5 bg-[linear-gradient(120deg,#ffffff_30%,#7dd3fc_100%)] bg-clip-text text-[30px] leading-[1.3] font-bold tracking-[0.02em] text-transparent"
        >
          设备位置<br />实时监控系统
        </h1>
        <p class="mb-[30px] text-[13px] leading-[1.7] tracking-[0.02em] text-[#94b6d8]">
          高并发接入 · 实时定位 · 轨迹回放 · 越界告警
        </p>

        <ul class="m-0 flex list-none flex-col gap-3.5 p-0">
          <li class="flex items-center gap-2.5 text-[13px] text-[#c7ddf5]">
            <span
              class="flex h-7 w-7 items-center justify-center rounded-lg border border-[rgba(56,189,248,0.2)] bg-[rgba(56,189,248,0.12)] text-[#7dd3fc]"
              ><el-icon :size="16"><Location /></el-icon
            ></span>
            <span>实时位置推送，秒级刷新</span>
          </li>
          <li class="flex items-center gap-2.5 text-[13px] text-[#c7ddf5]">
            <span
              class="flex h-7 w-7 items-center justify-center rounded-lg border border-[rgba(56,189,248,0.2)] bg-[rgba(56,189,248,0.12)] text-[#7dd3fc]"
              ><el-icon :size="16"><Route /></el-icon
            ></span>
            <span>历史轨迹查询与回放</span>
          </li>
          <li class="flex items-center gap-2.5 text-[13px] text-[#c7ddf5]">
            <span
              class="flex h-7 w-7 items-center justify-center rounded-lg border border-[rgba(56,189,248,0.2)] bg-[rgba(56,189,248,0.12)] text-[#7dd3fc]"
              ><el-icon :size="16"><Bell /></el-icon
            ></span>
            <span>电子围栏越界告警</span>
          </li>
        </ul>

        <div class="mt-auto pt-6 text-[11px] tracking-[0.06em] text-[#5b7ba3]">
          © 2026 Position Platform
        </div>
      </div>

      <!-- 右侧登录区 -->
      <div
        class="flex flex-1 flex-col justify-center bg-white px-12 py-[52px] max-[820px]:px-7 max-[820px]:py-10"
      >
        <div>
          <h2 class="m-0 text-[24px] font-bold text-[#0f172a]">欢迎登录</h2>
          <p class="mt-2 mb-8 text-[13px] text-[#64748b]">请输入账号密码进入监控平台</p>
        </div>

        <el-form
          :model="form"
          class="[&_.el-form-item]:mb-5! [&_.el-input\_\_inner]:h-10! [&_.el-input\_\_wrapper.is-focus]:shadow-[0_0_0_1px_#3b82f6_inset,0_0_0_3px_rgba(59,130,246,0.12)]! [&_.el-input\_\_wrapper:hover:not(.is-focus)]:shadow-[0_0_0_1px_#cbd5e1_inset]! [&_.el-input\_\_wrapper]:rounded-[10px]! [&_.el-input\_\_wrapper]:px-3! [&_.el-input\_\_wrapper]:py-1! [&_.el-input\_\_wrapper]:shadow-[0_0_0_1px_#e2e8f0_inset]!"
          @keyup.enter="handleLogin"
        >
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
            class="mt-1.5 h-[46px]! w-full! rounded-[10px]! border-none! bg-[linear-gradient(135deg,#2563eb_0%,#3b82f6_50%,#0ea5e9_100%)]! text-[15px]! font-semibold! tracking-[2px]! shadow-[0_8px_20px_rgba(37,99,235,0.35)]! transition-[transform,box-shadow] duration-150 hover:-translate-y-px hover:bg-[linear-gradient(135deg,#1d4ed8_0%,#2563eb_50%,#0284c7_100%)]! hover:shadow-[0_12px_26px_rgba(37,99,235,0.45)]! active:translate-y-0"
            :loading="loading"
            @click="handleLogin"
          >
            登 录
          </el-button>
        </el-form>

        <div class="mt-[26px] text-center text-xs text-[#94a3b8]">
          首次登录请使用管理员分配的账号
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
// ref 由 unplugin-auto-import 自动导入
import { ElMessage } from 'element-plus'
import request from '@/api/request'
import SvgIcon from '@/components/SvgIcon.vue'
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
