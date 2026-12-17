<template>
  <el-dialog v-model="dialogVisible" title="个人中心" width="560px" destroy-on-close>
    <div v-loading="loading" class="min-h-[190px]">
      <!-- 头部信息卡片 -->
      <div
        class="mb-4 flex items-center gap-4 rounded-xl bg-[linear-gradient(135deg,#eff6ff_0%,#f0f9ff_100%)] px-5 py-4"
      >
        <el-avatar
          :size="60"
          :src="avatarSrc"
          class="shrink-0 bg-[linear-gradient(135deg,#38bdf8_0%,#2563eb_100%)]! text-[22px]! font-semibold text-white"
        >
          {{ avatarText }}
        </el-avatar>
        <div class="min-w-0 flex-1">
          <div class="truncate text-[16px] font-semibold text-[#0f172a]">{{ cardName }}</div>
          <div class="mt-1 flex items-center gap-2">
            <span class="text-[12px] text-[#64748b]">账号：{{ profile.username || '-' }}</span>
            <el-tag v-if="profile.status === 1" type="success" effect="light" size="small" round
              >正常</el-tag
            >
            <el-tag v-else-if="profile.status === 0" type="danger" effect="light" size="small" round
              >禁用</el-tag
            >
          </div>
        </div>
        <el-button v-if="!editing" type="primary" :icon="Edit" @click="startEdit">修改</el-button>
      </div>

      <!-- 查看模式 -->
      <el-descriptions v-if="!editing" :column="2" border>
        <el-descriptions-item label="登录账号">{{ profile.username || '-' }}</el-descriptions-item>
        <el-descriptions-item label="昵称">{{ profile.nickname || '-' }}</el-descriptions-item>
        <el-descriptions-item label="手机号">{{ profile.phone || '-' }}</el-descriptions-item>
        <el-descriptions-item label="邮箱">{{ profile.email || '-' }}</el-descriptions-item>
        <el-descriptions-item label="最后登录 IP">
          {{ profile.lastLoginIp || '-' }}
        </el-descriptions-item>
        <el-descriptions-item label="最后登录时间">
          {{ formatTime(profile.lastLoginTime) }}
        </el-descriptions-item>
        <el-descriptions-item label="注册时间" :span="2">
          {{ formatTime(profile.createdAt) }}
        </el-descriptions-item>
      </el-descriptions>

      <!-- 编辑模式 -->
      <el-form v-else ref="formRef" :model="form" :rules="rules" label-width="86px">
        <el-form-item label="登录账号">
          <el-input :model-value="profile.username" disabled />
        </el-form-item>
        <el-form-item label="昵称" prop="nickname">
          <el-input v-model="form.nickname" placeholder="显示名称" maxlength="64" />
        </el-form-item>
        <el-form-item label="手机号" prop="phone">
          <el-input v-model="form.phone" placeholder="选填" maxlength="20" />
        </el-form-item>
        <el-form-item label="邮箱" prop="email">
          <el-input v-model="form.email" placeholder="选填" maxlength="128" />
        </el-form-item>
        <el-form-item label="头像URL" prop="avatar">
          <el-input v-model="form.avatar" placeholder="选填，头像图片地址" maxlength="255" />
        </el-form-item>
      </el-form>
    </div>

    <template #footer>
      <template v-if="editing">
        <el-button :disabled="saving" @click="cancelEdit">取消</el-button>
        <el-button type="primary" :loading="saving" @click="save">保存</el-button>
      </template>
      <el-button v-else @click="dialogVisible = false">关闭</el-button>
    </template>
  </el-dialog>
</template>

<script setup lang="ts">
import { Edit } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import type { FormInstance, FormRules } from 'element-plus'
import dayjs from '@/utils/dayjs'
import { userApi, type SysUser } from '@/api'
import { useUserStore } from '@/stores/user'

const props = defineProps<{ visible: boolean }>()
const emit = defineEmits<{ 'update:visible': [value: boolean] }>()

const dialogVisible = computed({
  get: () => props.visible,
  set: (value: boolean) => emit('update:visible', value)
})

const userStore = useUserStore()

const loading = ref(false)
const editing = ref(false)
const saving = ref(false)
const formRef = ref<FormInstance>()

const profile = reactive<SysUser>({
  id: 0,
  username: '',
  nickname: '',
  phone: '',
  email: '',
  avatar: ''
})

const form = reactive({
  nickname: '',
  phone: '',
  email: '',
  avatar: ''
})

const rules: FormRules = {
  email: [{ type: 'email', message: '邮箱格式不正确', trigger: 'blur' }]
}

const displayName = computed(() => profile.nickname || profile.username || '未设置昵称')
const cardName = computed(() =>
  editing.value ? form.nickname.trim() || profile.username || '未设置昵称' : displayName.value
)
const avatarSrc = computed(() =>
  editing.value ? form.avatar.trim() || undefined : profile.avatar || undefined
)
const avatarText = computed(() => cardName.value.slice(0, 1).toUpperCase())

const formatTime = (value?: string) => (value ? dayjs(value).format('YYYY-MM-DD HH:mm:ss') : '-')

const syncStore = (data: SysUser) => {
  userStore.setUserInfo({
    ...userStore.userInfo,
    id: data.id,
    username: data.username,
    nickname: data.nickname,
    avatar: data.avatar
  })
}

const loadProfile = async () => {
  loading.value = true
  editing.value = false
  try {
    const data = await userApi.getProfile()
    Object.assign(profile, data)
    syncStore(data)
  } catch {
    // 请求失败时回退展示本地缓存的基础信息（401 由请求拦截器统一跳转登录）
    Object.assign(profile, {
      id: userStore.userInfo.id ?? 0,
      username: userStore.userInfo.username ?? '',
      nickname: userStore.userInfo.nickname ?? '',
      avatar: userStore.userInfo.avatar ?? '',
      phone: '',
      email: '',
      status: undefined,
      lastLoginIp: undefined,
      lastLoginTime: undefined,
      createdAt: undefined
    })
  } finally {
    loading.value = false
  }
}

const startEdit = () => {
  form.nickname = profile.nickname ?? ''
  form.phone = profile.phone ?? ''
  form.email = profile.email ?? ''
  form.avatar = profile.avatar ?? ''
  formRef.value?.clearValidate()
  editing.value = true
}

const cancelEdit = () => {
  editing.value = false
}

const save = async () => {
  try {
    await formRef.value?.validate()
  } catch {
    return
  }
  saving.value = true
  try {
    const updated = await userApi.updateProfile({
      nickname: form.nickname.trim(),
      phone: form.phone.trim(),
      email: form.email.trim(),
      avatar: form.avatar.trim()
    })
    Object.assign(profile, updated)
    syncStore(updated)
    editing.value = false
    ElMessage.success('个人信息已更新')
  } finally {
    saving.value = false
  }
}

watch(
  () => props.visible,
  visible => {
    if (visible) {
      loadProfile()
    } else {
      editing.value = false
    }
  }
)
</script>
