<template>
  <header
    class="relative z-10 flex h-[60px] shrink-0 items-center justify-between bg-white pr-5 pl-3 shadow-[0_1px_4px_rgba(15,23,42,0.08)]"
  >
    <div class="flex min-w-0 items-center">
      <button
        class="flex h-9 w-9 cursor-pointer items-center justify-center rounded-lg border-none bg-transparent text-[#64748b] transition-colors duration-[0.18s] hover:bg-[#f1f5f9] hover:text-[#2563eb]"
        type="button"
        :title="collapsed ? '展开菜单' : '收起菜单'"
        @click="emit('toggle')"
      >
        <el-icon :size="18">
          <Expand v-if="collapsed" />
          <Fold v-else />
        </el-icon>
      </button>

      <div class="flex items-center gap-2.5 border-r border-[#e2e8f0] pr-5 pl-1.5">
        <SvgIcon name="logo" :size="34" class="drop-shadow-[0_4px_10px_rgba(37,99,235,0.35)]" />
        <div class="flex flex-col leading-[1.25] whitespace-nowrap">
          <span class="text-base font-bold tracking-[0.02em] text-[#0f172a] max-[640px]:text-sm"
            >设备位置实时监控平台</span
          >
          <span class="text-[10px] tracking-[0.18em] text-[#94a3b8] max-[640px]:hidden"
            >DEVICE POSITION MONITOR</span
          >
        </div>
      </div>

      <el-breadcrumb class="ml-5! max-[960px]:hidden!" separator="/">
        <el-breadcrumb-item :to="{ path: '/home' }">首页</el-breadcrumb-item>
        <el-breadcrumb-item v-for="(title, idx) in trail" :key="idx">
          {{ title }}
        </el-breadcrumb-item>
      </el-breadcrumb>
    </div>

    <div class="flex items-center">
      <!-- 站内信：点击在按钮下方展开内容块（内容暂未接入，先留空） -->
      <el-popover
        trigger="click"
        placement="bottom-end"
        :width="320"
        :show-arrow="false"
        :offset="10"
        popper-style="padding: 0; border-radius: 12px; overflow: hidden"
      >
        <template #reference>
          <button
            class="mr-1.5 flex h-9 w-9 cursor-pointer items-center justify-center rounded-lg border-none bg-transparent text-[#64748b] transition-colors duration-[0.18s] hover:bg-[#f1f5f9] hover:text-[#2563eb]"
            type="button"
            title="站内信"
          >
            <el-icon :size="18"><Message /></el-icon>
          </button>
        </template>
        <div class="h-[240px] w-[320px] bg-white"></div>
      </el-popover>

      <el-dropdown trigger="click" @command="handleCommand">
        <div
          class="flex cursor-pointer items-center gap-2.5 rounded-[10px] px-2.5 py-1.5 transition-colors duration-[0.18s] hover:bg-[#f1f5f9]"
        >
          <el-avatar
            :size="32"
            :src="userStore.userInfo.avatar"
            class="shrink-0 bg-[linear-gradient(135deg,#38bdf8_0%,#2563eb_100%)]! font-semibold text-white"
          >
            {{ avatarText }}
          </el-avatar>
          <div class="flex flex-col leading-[1.25] max-[640px]:hidden">
            <span class="font-semibold text-[#1e293b]">{{ displayName }}</span>
            <span
              class="text-[#10b981] before:mr-1 before:inline-block before:h-1.5 before:w-1.5 before:rounded-full before:bg-[#10b981] before:align-[1px] before:content-['']"
              >在线</span
            >
          </div>
          <el-icon class="text-xs! text-[#94a3b8]!"><ArrowDown /></el-icon>
        </div>
        <template #dropdown>
          <el-dropdown-menu>
            <el-dropdown-item command="profile">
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

  <ProfileDialog v-model="profileVisible" />
</template>

<script setup lang="ts">
import { ElMessageBox } from 'element-plus'
import SvgIcon from '@/components/SvgIcon.vue'
import ProfileDialog from './ProfileDialog.vue'
import { useUserStore } from '@/stores/user'
import { getMenuTrail } from '@/router/menus'
import { authApi } from '@/api'

defineProps<{ collapsed: boolean }>()
const emit = defineEmits<{ toggle: [] }>()

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()
const profileVisible = ref(false)

// 面包屑标题链：优先取菜单层级（父子菜单），否则回退到路由标题；首页不重复展示
const trail = computed(() => {
  const titles = getMenuTrail(route.path)
  const list = titles.length ? titles : route.meta.title ? [route.meta.title] : []
  return list.filter(title => title !== '首页')
})
const displayName = computed(
  () => userStore.userInfo.nickname || userStore.userInfo.username || '管理员'
)
const avatarText = computed(() => displayName.value.slice(0, 1).toUpperCase())

const handleCommand = (command: string) => {
  if (command === 'profile') {
    profileVisible.value = true
    return
  }
  if (command !== 'logout') return
  ElMessageBox.confirm('确定要退出登录吗？', '退出登录', {
    confirmButtonText: '退出',
    cancelButtonText: '取消',
    type: 'warning'
  })
    .then(async () => {
      try {
        // 通知后端使当前令牌失效（幂等，失败不阻断本地退出）
        await authApi.logout()
      } catch {
        // 网络异常时仍清理本地登录态
      } finally {
        userStore.logout()
        router.replace('/login')
      }
    })
    .catch(() => {
      // 取消退出
    })
}
</script>
