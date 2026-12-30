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
      class="relative z-[1] flex min-h-[544px] w-[920px] max-w-[calc(100vw-32px)] animate-rise overflow-hidden rounded-[20px] bg-white shadow-[0_30px_80px_rgba(0,0,0,0.55),0_0_0_1px_rgba(255,255,255,0.05)] max-[820px]:min-h-0 max-[820px]:w-[420px] max-h-[calc(100vh-32px)] overflow-y-auto"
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
          <h2 class="m-0 text-[24px] font-bold text-[#0f172a]">
            {{ mode === 'login' ? '欢迎登录' : '创建账号' }}
          </h2>
          <p class="mt-2 mb-8 text-[13px] text-[#64748b]">
            {{ mode === 'login' ? '请输入账号密码进入监控平台' : '填写以下信息完成账号注册' }}
          </p>
        </div>

        <el-form
          v-if="mode === 'login'"
          :model="form"
          :class="formClass"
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
          <el-form-item>
            <div class="flex w-full items-stretch gap-3">
              <el-input
                v-model="form.captchaCode"
                placeholder="请输入验证码"
                size="large"
                prefix-icon="Key"
                maxlength="4"
                autocomplete="off"
                class="min-w-0 flex-1"
              />
              <button
                type="button"
                class="flex h-12 w-[120px] shrink-0 cursor-pointer items-center justify-center overflow-hidden rounded-[10px] border-0 bg-white p-0 shadow-[0_0_0_1px_#e2e8f0_inset] transition-shadow duration-150 hover:shadow-[0_0_0_1px_#93c5fd_inset] disabled:cursor-wait"
                :disabled="captchaLoading"
                title="点击刷新验证码"
                aria-label="点击刷新验证码"
                @click="loadCaptcha"
              >
                <img
                  v-if="captchaImage"
                  :src="captchaImage"
                  alt="图形验证码"
                  class="h-full w-full object-contain"
                  draggable="false"
                />
                <span v-else class="text-xs text-[#64748b]">
                  {{ captchaLoading ? '加载中…' : '点击刷新' }}
                </span>
              </button>
            </div>
          </el-form-item>
          <el-button
            type="primary"
            size="large"
            :class="primaryBtnClass"
            :loading="loading"
            @click="handleLogin"
          >
            登 录
          </el-button>
        </el-form>

        <el-form v-else :model="registerForm" :class="formClass" @keyup.enter="handleRegister">
          <el-form-item>
            <el-input
              v-model="registerForm.username"
              placeholder="请输入账号（3~32位字母数字）"
              size="large"
              prefix-icon="User"
              autocomplete="username"
              maxlength="32"
            />
          </el-form-item>
          <el-form-item>
            <el-input
              v-model="registerForm.nickname"
              placeholder="请输入昵称（选填）"
              size="large"
              prefix-icon="EditPen"
              maxlength="64"
            />
          </el-form-item>
          <el-form-item>
            <el-input
              v-model="registerForm.password"
              type="password"
              placeholder="请输入密码（至少6位）"
              size="large"
              prefix-icon="Lock"
              show-password
              autocomplete="new-password"
              maxlength="64"
            />
          </el-form-item>
          <el-form-item>
            <el-input
              v-model="registerForm.confirmPassword"
              type="password"
              placeholder="请再次输入密码"
              size="large"
              prefix-icon="Lock"
              show-password
              autocomplete="new-password"
              maxlength="64"
            />
          </el-form-item>
          <el-form-item>
            <el-input
              v-model="registerForm.phone"
              placeholder="请输入手机号（选填）"
              size="large"
              prefix-icon="Iphone"
              maxlength="11"
            />
          </el-form-item>
          <el-form-item>
            <el-input
              v-model="registerForm.email"
              placeholder="请输入邮箱（选填）"
              size="large"
              prefix-icon="Message"
              maxlength="128"
            />
          </el-form-item>
          <el-button
            type="primary"
            size="large"
            :class="primaryBtnClass"
            :loading="registerLoading"
            @click="handleRegister"
          >
            注 册
          </el-button>
        </el-form>

        <div class="mt-[26px] text-center text-xs text-[#94a3b8]">
          <template v-if="mode === 'login'">
            首次登录请使用管理员分配的账号 ·
            <button
              type="button"
              class="cursor-pointer border-0 bg-transparent p-0 text-[#2563eb] hover:underline"
              @click="switchMode('register')"
            >
              立即注册
            </button>
          </template>
          <template v-else>
            已有账号？
            <button
              type="button"
              class="cursor-pointer border-0 bg-transparent p-0 text-[#2563eb] hover:underline"
              @click="switchMode('login')"
            >
              返回登录
            </button>
          </template>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
// ref 由 unplugin-auto-import 自动导入
import { ElMessage } from 'element-plus'
import { authApi } from '@/api'
import SvgIcon from '@/components/SvgIcon.vue'
import { useUserStore } from '@/stores/user'
import type { LoginForm, RegisterForm } from '@/types'

const router = useRouter()
const userStore = useUserStore()

/** 登录 / 注册模式切换 */
type AuthMode = 'login' | 'register'
const mode = ref<AuthMode>('login')
const loading = ref<boolean>(false)
const registerLoading = ref<boolean>(false)
const form = reactive<LoginForm>({
  username: '',
  password: '',
  captchaId: '',
  captchaCode: ''
})
const captchaImage = ref<string>('')
const captchaLoading = ref<boolean>(false)
const registerForm = reactive<RegisterForm>({
  username: '',
  nickname: '',
  password: '',
  confirmPassword: '',
  phone: '',
  email: ''
})

/** 获取 / 刷新图形验证码（每次校验后服务端即删除答案，失败或切回登录页都需要重新拉取） */
const loadCaptcha = async () => {
  captchaLoading.value = true
  try {
    const res = await authApi.captcha()
    form.captchaId = res.captchaId
    captchaImage.value = res.image
  } catch {
    // 错误提示由请求拦截器统一处理，这里清空旧验证码避免提交失效标识
    form.captchaId = ''
    captchaImage.value = ''
  } finally {
    form.captchaCode = ''
    captchaLoading.value = false
  }
}

onMounted(loadCaptcha)

/** 表单输入框统一样式（Tailwind 任意选择器；用 String.raw 保留反斜杠转义） */
const formClass = String.raw`[&_.el-form-item]:mb-5! [&_.el-input\_\_inner]:h-10! [&_.el-input\_\_wrapper.is-focus]:shadow-[0_0_0_1px_#3b82f6_inset,0_0_0_3px_rgba(59,130,246,0.12)]! [&_.el-input\_\_wrapper:hover:not(.is-focus)]:shadow-[0_0_0_1px_#cbd5e1_inset]! [&_.el-input\_\_wrapper]:rounded-[10px]! [&_.el-input\_\_wrapper]:px-3! [&_.el-input\_\_wrapper]:py-1! [&_.el-input\_\_wrapper]:shadow-[0_0_0_1px_#e2e8f0_inset]!`

const primaryBtnClass =
  'mt-1.5 h-[46px]! w-full! rounded-[10px]! border-none! bg-[linear-gradient(135deg,#2563eb_0%,#3b82f6_50%,#0ea5e9_100%)]! text-[15px]! font-semibold! tracking-[2px]! shadow-[0_8px_20px_rgba(37,99,235,0.35)]! transition-[transform,box-shadow] duration-150 hover:-translate-y-px hover:bg-[linear-gradient(135deg,#1d4ed8_0%,#2563eb_50%,#0284c7_100%)]! hover:shadow-[0_12px_26px_rgba(37,99,235,0.45)]! active:translate-y-0'

const switchMode = (target: AuthMode) => {
  mode.value = target
  if (target === 'login') {
    loadCaptcha()
  }
}

const handleLogin = async () => {
  if (!form.username || !form.password) {
    ElMessage.warning('请输入账号和密码')
    return
  }
  if (!form.captchaCode.trim()) {
    ElMessage.warning('请输入验证码')
    return
  }
  if (!form.captchaId) {
    ElMessage.warning('验证码加载失败，请点击图片刷新')
    return
  }
  loading.value = true
  try {
    const res = await authApi.login({ ...form, captchaCode: form.captchaCode.trim() })
    userStore.setToken(res.token)
    // 后端未返回用户信息时，先用登录账号兜底，避免顶部栏信息为空
    userStore.setUserInfo({
      username: res.username || form.username,
      nickname: res.nickname || res.username || form.username,
      avatar: res.avatar,
      admin: res.admin === true,
      permCodes: res.permCodes ?? []
    })
    router.push('/home')
  } catch {
    // 验证码校验一次即失效（密码错误同样会消耗验证码），失败后自动刷新
    loadCaptcha()
  } finally {
    loading.value = false
  }
}

const handleRegister = async () => {
  const { username, password, confirmPassword, phone } = registerForm
  if (!username.trim() || !password) {
    ElMessage.warning('请输入账号和密码')
    return
  }
  if (password !== confirmPassword) {
    ElMessage.warning('两次输入的密码不一致')
    return
  }
  if (phone && !/^1[3-9]\d{9}$/.test(phone)) {
    ElMessage.warning('手机号格式不正确')
    return
  }
  registerLoading.value = true
  try {
    await authApi.register({ ...registerForm, username: username.trim() })
    ElMessage.success('注册成功，请登录')
    // 切回登录页并预填刚注册的账号；switchMode 内会刷新验证码
    form.username = username.trim()
    form.password = ''
    switchMode('login')
  } finally {
    registerLoading.value = false
  }
}
</script>
