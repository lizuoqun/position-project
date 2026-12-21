<template>
  <aside
    class="flex shrink-0 flex-col overflow-hidden bg-[linear-gradient(180deg,#0b2a4a_0%,#081a33_100%)] transition-[width] duration-200"
    :class="collapsed ? 'w-16' : 'w-[240px]'"
  >
    <el-menu
      class="flex-1 border-r-0 [--el-menu-active-color:#ffffff]! [--el-menu-bg-color:transparent]! [--el-menu-border-color:transparent]! [--el-menu-hover-bg-color:rgba(56,189,248,0.12)]! [--el-menu-item-font-size:1rem]! [--el-menu-item-height:46px]! [--el-menu-sub-item-height:42px]! [--el-menu-text-color:#b9d3ee]! [&_.el-menu-item:hover]:text-white! [&_.el-menu-item.is-active]:bg-[linear-gradient(90deg,#2563eb_0%,#0ea5e9_100%)] [&_.el-menu-item.is-active]:text-white! [&_.el-menu-item.is-active]:shadow-[0_6px_16px_rgba(37,99,235,0.35)] [&_.el-menu-item]:mb-1! [&_.el-menu-item]:h-[46px]! [&_.el-menu-item]:rounded-lg [&_.el-sub-menu.is-active>_.el-sub-menu\_\_title]:text-white! [&_.el-sub-menu_.el-menu-item]:h-[42px]! [&_.el-sub-menu_.el-menu-item]:min-w-0 [&_.el-sub-menu_.el-menu-item]:pl-12! [&_.el-sub-menu\_\_title:hover]:text-white! [&_.el-sub-menu\_\_title]:mb-1! [&_.el-sub-menu\_\_title]:h-[46px]! [&_.el-sub-menu\_\_title]:rounded-lg"
      :class="collapsed ? 'px-0! py-2.5' : 'px-2! py-2.5'"
      :default-active="route.path"
      :collapse="collapsed"
      :collapse-transition="false"
      router
    >
      <template v-for="item in visibleMenus" :key="item.path">
        <!-- 有子菜单：渲染为可展开的父级菜单 -->
        <el-sub-menu v-if="item.children?.length" :index="item.path">
          <template #title>
            <el-icon><component :is="item.icon" /></el-icon>
            <span>{{ item.title }}</span>
          </template>
          <el-menu-item v-for="child in item.children" :key="child.path" :index="child.path">
            <el-icon><component :is="child.icon" /></el-icon>
            <template #title>{{ child.title }}</template>
          </el-menu-item>
        </el-sub-menu>

        <!-- 无子菜单：普通菜单项 -->
        <el-menu-item v-else :index="item.path">
          <el-icon><component :is="item.icon" /></el-icon>
          <template #title>{{ item.title }}</template>
        </el-menu-item>
      </template>
    </el-menu>
    <div
      v-if="!collapsed"
      class="border-t border-[rgba(125,211,252,0.08)] px-4 py-3.5 tracking-[0.04em] whitespace-nowrap text-[#5b7ba3]"
    >
      v0.1.0 · 设备位置监控平台
    </div>
  </aside>
</template>

<script setup lang="ts">
import { filterMenuItems, menuItems } from '@/router/menus'
import { useUserStore } from '@/stores/user'

defineProps<{ collapsed: boolean }>()

const route = useRoute()
const userStore = useUserStore()

// 普通用户隐藏系统管理、系统日志等管理员菜单
const visibleMenus = computed(() => filterMenuItems(menuItems, userStore.isAdmin))
</script>
