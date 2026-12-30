<template>
  <div class="flex flex-col gap-4">
    <WelcomeBanner />

    <StatsOverview />

    <section class="grid grid-cols-[1.4fr_1fr] gap-4 max-[1100px]:grid-cols-1">
      <QuickEntries />
      <PlatformFeatures />
    </section>
  </div>
</template>

<script setup lang="ts">
import WelcomeBanner from './components/WelcomeBanner.vue'
import StatsOverview from './components/StatsOverview.vue'
import QuickEntries from './components/QuickEntries.vue'
import PlatformFeatures from './components/PlatformFeatures.vue'
</script>
