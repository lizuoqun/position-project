<template>
  <div class="flex h-screen flex-col overflow-hidden bg-[#f0f4f9]">
    <AppHeader :collapsed="collapsed" @toggle="toggleCollapse" />
    <div class="flex min-h-0 flex-1">
      <AppSidebar :collapsed="collapsed" />
      <main
        class="min-w-0 flex-1 bg-[#f0f4f9]"
        :class="isFullBleed ? 'flex flex-col overflow-hidden' : 'overflow-auto p-4'"
      >
        <router-view />
      </main>
    </div>
  </div>
</template>

<script setup lang="ts">
import AppHeader from './components/AppHeader.vue'
import AppSidebar from './components/AppSidebar.vue'
import { userApi } from '@/api'
import { useUserStore } from '@/stores/user'

const SIDEBAR_KEY = 'sidebar-collapsed'

const route = useRoute()
const userStore = useUserStore()
const collapsed = ref(localStorage.getItem(SIDEBAR_KEY) === '1')
const isFullBleed = computed(() => Boolean(route.meta.fullBleed))

// 进入布局时刷新当前用户资料与角色标识（避免本地缓存缺少 admin 字段导致菜单/守卫误判）
onMounted(async () => {
  try {
    const data = await userApi.getProfile()
    userStore.setUserInfo({
      ...userStore.userInfo,
      id: data.id,
      username: data.username,
      nickname: data.nickname,
      avatar: data.avatar,
      admin: data.admin === true
    })
  } catch {
    // 401 由请求拦截器统一跳转登录
  }
})

const toggleCollapse = () => {
  collapsed.value = !collapsed.value
  localStorage.setItem(SIDEBAR_KEY, collapsed.value ? '1' : '0')
}
</script>
