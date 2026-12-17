<template>
  <div class="app-layout">
    <AppHeader :collapsed="collapsed" @toggle="toggleCollapse" />
    <div class="app-body">
      <AppSidebar :collapsed="collapsed" />
      <main class="app-main" :class="{ 'is-bleed': isFullBleed }">
        <router-view />
      </main>
    </div>
  </div>
</template>

<script setup lang="ts">
import AppHeader from './components/AppHeader.vue'
import AppSidebar from './components/AppSidebar.vue'

const SIDEBAR_KEY = 'sidebar-collapsed'

const route = useRoute()
const collapsed = ref(localStorage.getItem(SIDEBAR_KEY) === '1')
const isFullBleed = computed(() => Boolean(route.meta.fullBleed))

function toggleCollapse() {
  collapsed.value = !collapsed.value
  localStorage.setItem(SIDEBAR_KEY, collapsed.value ? '1' : '0')
}
</script>

<style scoped>
.app-layout {
  display: flex;
  flex-direction: column;
  height: 100vh;
  overflow: hidden;
  background: #f0f4f9;
}
.app-body {
  flex: 1;
  display: flex;
  min-height: 0;
}
.app-main {
  flex: 1;
  min-width: 0;
  padding: 16px;
  overflow: auto;
  background: #f0f4f9;
}
.app-main.is-bleed {
  padding: 0;
  overflow: hidden;
  display: flex;
  flex-direction: column;
}
</style>
