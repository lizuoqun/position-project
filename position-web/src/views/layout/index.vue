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

const SIDEBAR_KEY = 'sidebar-collapsed'

const route = useRoute()
const collapsed = ref(localStorage.getItem(SIDEBAR_KEY) === '1')
const isFullBleed = computed(() => Boolean(route.meta.fullBleed))

const toggleCollapse = () => {
  collapsed.value = !collapsed.value
  localStorage.setItem(SIDEBAR_KEY, collapsed.value ? '1' : '0')
}
</script>
