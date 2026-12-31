<template>
  <el-dialog
    v-model="visible"
    :title="null"
    :width="420"
    :close-on-click-modal="false"
    :show-close="false"
    :center="false"
    destroy-on-close
  >
    <div class="confirm-body">
      <div class="confirm-icon" :class="`icon-${type}`">
        <svg
          v-if="type === 'warning'"
          viewBox="0 0 24 24"
          width="24"
          height="24"
          fill="currentColor"
        >
          <path d="M12 2L1 21h22L12 2zm0 4l8.5 14H3.5L12 6zm-1 5v4h2v-4h-2zm0 5v2h2v-2h-2z" />
        </svg>
        <svg
          v-else-if="type === 'danger'"
          viewBox="0 0 24 24"
          width="24"
          height="24"
          fill="currentColor"
        >
          <path
            d="M12 2C6.5 2 2 6.5 2 12s4.5 10 10 10 10-4.5 10-10S17.5 2 12 2zm1 15h-2v-2h2v2zm0-4h-2V7h2v6z"
          />
        </svg>
        <svg v-else viewBox="0 0 24 24" width="24" height="24" fill="currentColor">
          <path
            d="M12 2C6.5 2 2 6.5 2 12s4.5 10 10 10 10-4.5 10-10S17.5 2 12 2zm-2 15l-5-5 1.4-1.4L10 14.2l7.6-7.6L19 8l-9 9z"
          />
        </svg>
      </div>
      <div class="confirm-text">
        <div class="confirm-title">{{ title }}</div>
        <div v-if="desc" class="confirm-desc">{{ desc }}</div>
      </div>
    </div>

    <template #footer>
      <div class="confirm-footer">
        <el-button @click="handleCancel">{{ cancelText }}</el-button>
        <el-button :type="confirmType" @click="handleConfirm">{{ confirmText }}</el-button>
      </div>
    </template>
  </el-dialog>
</template>

<script setup lang="ts">
type ConfirmType = 'warning' | 'danger' | 'info'

const visible = defineModel<boolean>({ required: true })

withDefaults(
  defineProps<{
    title: string
    desc?: string
    type?: ConfirmType
    confirmText?: string
    cancelText?: string
  }>(),
  {
    desc: '',
    type: 'warning',
    confirmText: '确认',
    cancelText: '取消'
  }
)

const emit = defineEmits<{
  (e: 'confirm'): void
}>()

const confirmType = (type: ConfirmType) => {
  if (type === 'danger') return 'danger'
  return 'primary'
}

const handleCancel = () => {
  visible.value = false
}
const handleConfirm = () => {
  emit('confirm')
  visible.value = false
}
</script>

<style scoped>
.confirm-body {
  display: flex;
  gap: 14px;
  padding: 12px 4px 8px;
}

.confirm-icon {
  flex-shrink: 0;
  width: 40px;
  height: 40px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
}
.confirm-icon.icon-warning {
  background: rgba(230, 162, 60, 0.15);
  color: #e6a23c;
}
.confirm-icon.icon-danger {
  background: rgba(245, 108, 108, 0.15);
  color: #f56c6c;
}
.confirm-icon.icon-info {
  background: rgba(64, 158, 255, 0.15);
  color: #409eff;
}

.confirm-text {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  justify-content: center;
  gap: 4px;
}
.confirm-title {
  font-size: 15px;
  font-weight: 600;
  color: #303133;
  line-height: 1.4;
}
.confirm-desc {
  font-size: 13px;
  color: #606266;
  line-height: 1.5;
  word-break: break-all;
}

.confirm-footer {
  display: flex;
  justify-content: flex-end;
  gap: 8px;
}
</style>
