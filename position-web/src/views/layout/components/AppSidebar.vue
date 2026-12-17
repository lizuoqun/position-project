<template>
  <aside class="app-sidebar" :class="{ 'is-collapsed': collapsed }">
    <el-menu
      class="sidebar-menu"
      :default-active="route.path"
      :collapse="collapsed"
      :collapse-transition="false"
      router
    >
      <el-menu-item v-for="item in menuItems" :key="item.path" :index="item.path">
        <el-icon><component :is="item.icon" /></el-icon>
        <template #title>{{ item.title }}</template>
      </el-menu-item>
    </el-menu>
    <div v-if="!collapsed" class="sidebar-foot">v0.1.0 · 设备位置监控平台</div>
  </aside>
</template>

<script setup lang="ts">
import { menuItems } from '@/router/menus'

defineProps<{ collapsed: boolean }>()

const route = useRoute()
</script>

<style scoped>
.app-sidebar {
  width: 220px;
  flex-shrink: 0;
  display: flex;
  flex-direction: column;
  background: linear-gradient(180deg, #0b2a4a 0%, #081a33 100%);
  transition: width 0.2s ease;
  overflow: hidden;
}
.app-sidebar.is-collapsed {
  width: 64px;
}
.sidebar-menu {
  flex: 1;
  padding: 10px 8px;
  border-right: none;
  --el-menu-bg-color: transparent;
  --el-menu-text-color: #b9d3ee;
  --el-menu-active-color: #ffffff;
  --el-menu-hover-bg-color: rgba(56, 189, 248, 0.12);
  --el-menu-item-height: 46px;
  --el-menu-item-font-size: 14px;
}
.app-sidebar.is-collapsed .sidebar-menu {
  padding: 10px 0;
}
.sidebar-menu :deep(.el-menu-item) {
  height: 46px;
  margin-bottom: 4px;
  border-radius: 8px;
}
.sidebar-menu :deep(.el-menu-item:hover) {
  color: #fff;
}
.sidebar-menu :deep(.el-menu-item.is-active) {
  color: #fff;
  background: linear-gradient(90deg, #2563eb 0%, #0ea5e9 100%);
  box-shadow: 0 6px 16px rgba(37, 99, 235, 0.35);
}
.sidebar-foot {
  padding: 14px 16px;
  border-top: 1px solid rgba(125, 211, 252, 0.08);
  font-size: 11px;
  color: #5b7ba3;
  letter-spacing: 0.04em;
  white-space: nowrap;
}
</style>
