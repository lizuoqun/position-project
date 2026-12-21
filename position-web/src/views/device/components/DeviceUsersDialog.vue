<template>
  <el-dialog
    v-model="visible"
    :title="`授权用户 - ${device?.deviceNo ?? ''}`"
    width="640px"
    destroy-on-close
  >
    <p class="mb-3 text-[#64748b]">
      所有者「{{ device?.ownerName || '未指定' }}」默认拥有权限，可在下方分配被授权查看的用户：
    </p>
    <div v-loading="loading">
      <el-transfer
        v-model="authorizedUserIds"
        :data="transferUserOptions"
        :titles="['未授权用户', '已授权用户']"
        :props="{ key: 'id', label: 'label' }"
        filterable
        filter-placeholder="搜索用户"
        class="mb-4"
      />
    </div>
    <template #footer>
      <el-button @click="visible = false">取消</el-button>
      <el-button type="primary" :loading="submitting" @click="submit">保存授权</el-button>
    </template>
  </el-dialog>
</template>

<script setup lang="ts">
import { ElMessage } from 'element-plus'
import { deviceApi } from '@/api'
import { useDeviceStore } from '@/stores/device'
import type { Device } from '@/types'

const props = defineProps<{
  device: Device | null
}>()
const visible = defineModel<boolean>({ required: true })

const store = useDeviceStore()
const { allUsers } = storeToRefs(store)
const { userLabel } = store

const loading = ref(false)
const submitting = ref(false)
const authorizedUserIds = ref<number[]>([])

const transferUserOptions = computed(() =>
  allUsers.value
    .filter(u => u.id !== props.device?.ownerId)
    .map(u => ({ id: u.id, label: userLabel(u) }))
)

const loadBindings = async () => {
  if (!props.device) return
  authorizedUserIds.value = []
  loading.value = true
  try {
    const bindings = await deviceApi.listUsers(props.device.id)
    authorizedUserIds.value = bindings
      .filter(item => item.relationType === 2)
      .map(item => item.userId)
  } catch {
    authorizedUserIds.value = []
  } finally {
    loading.value = false
  }
}

watch(visible, val => {
  if (val) loadBindings()
})

const submit = async () => {
  if (!props.device) return
  submitting.value = true
  try {
    await deviceApi.assignUsers(props.device.id, authorizedUserIds.value)
    ElMessage.success('授权已保存')
    visible.value = false
  } finally {
    submitting.value = false
  }
}
</script>
