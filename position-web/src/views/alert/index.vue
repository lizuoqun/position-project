<template>
  <div class="flex h-full min-h-0 flex-col gap-4">
    <el-tabs v-model="activeTab" class="alert-tabs flex min-h-0 flex-1 flex-col">
      <!-- ==================== 告警记录 ==================== -->
      <el-tab-pane label="告警记录" name="record" class="h-full">
        <AlertRecordPanel />
      </el-tab-pane>

      <!-- ==================== 告警规则 ==================== -->
      <el-tab-pane label="告警规则" name="rule" class="h-full">
        <AlertRulePanel />
      </el-tab-pane>
    </el-tabs>
  </div>
</template>

<script setup lang="ts">
import AlertRecordPanel from './components/AlertRecordPanel.vue'
import AlertRulePanel from './components/AlertRulePanel.vue'

const activeTab = ref('record')
</script>

<style scoped>
.alert-tabs :deep(.el-tabs__content) {
  flex: 1;
  min-height: 0;
}
.alert-tabs :deep(.el-tab-pane) {
  height: 100%;
}
</style>
