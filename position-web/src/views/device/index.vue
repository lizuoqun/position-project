<template>
  <div class="flex h-full min-h-0 gap-4">
    <!-- 左侧：设备分组 -->
    <section
      class="flex w-[250px] shrink-0 flex-col overflow-hidden rounded-xl border border-[#eef2f7] bg-white shadow-[0_2px_10px_rgba(15,23,42,0.04)]"
    >
      <div class="flex items-center justify-between border-b border-[#eef2f7] px-4 py-3">
        <span class="font-semibold text-[#0f172a]">设备分组</span>
        <el-button type="primary" link @click="openGroupDialog()">新增</el-button>
      </div>
      <div v-loading="groupsLoading" class="min-h-0 flex-1 overflow-auto px-2 py-2">
        <!-- 全部设备 -->
        <div
          class="mb-1 flex cursor-pointer items-center gap-1.5 rounded-lg px-2.5 py-2 transition-colors"
          :class="
            activeGroupId == null
              ? 'bg-[#eff6ff] font-medium text-[#2563eb]'
              : 'text-[#334155] hover:bg-[#f1f5f9]'
          "
          @click="selectGroup(undefined)"
        >
          <el-icon :size="15"><FolderOpened /></el-icon>
          <span>全部设备</span>
        </div>
        <el-tree
          v-if="groupTree.length"
          ref="groupTreeRef"
          :data="groupTree"
          :props="{ label: 'groupName', children: 'children' }"
          node-key="id"
          highlight-current
          default-expand-all
          :expand-on-click-node="false"
          @node-click="groupClick"
        >
          <template #default="{ data }">
            <div class="group flex min-w-0 flex-1 items-center justify-between gap-1 pr-1">
              <span class="truncate">{{ data.groupName }}</span>
              <span class="flex shrink-0 items-center gap-0.5">
                <span class="text-[#94a3b8] group-hover:hidden">{{ data.deviceCount ?? 0 }}</span>
                <span class="hidden items-center group-hover:flex" @click.stop>
                  <el-button link type="primary" @click.stop="openGroupDialog(data)"
                    >编辑</el-button
                  >
                  <el-button link type="danger" @click.stop="openGroupDelete(data)">删除</el-button>
                </span>
              </span>
            </div>
          </template>
        </el-tree>
        <el-empty v-else description="暂无分组" :image-size="56" />
      </div>
    </section>

    <!-- 右侧：设备列表 -->
    <section
      class="flex min-h-0 flex-1 flex-col overflow-hidden rounded-xl border border-[#eef2f7] bg-white shadow-[0_2px_10px_rgba(15,23,42,0.04)]"
    >
      <!-- 搜索栏 -->
      <div
        class="flex flex-wrap items-center gap-y-3 border-b border-[#eef2f7] px-[18px] py-3.5"
      >
        <el-input
          v-model="query.keyword"
          placeholder="设备编号 / 名称 / IMEI / SIM卡号"
          clearable
          class="w-[240px]!"
          @keyup.enter="search"
        />
        <el-select v-model="query.status" placeholder="全部状态" clearable class="w-[120px]! ml-3">
          <el-option
            v-for="item in STATUS_OPTIONS"
            :key="item.value"
            :label="item.label"
            :value="item.value"
          />
        </el-select>
        <el-button type="primary" @click="search()">查询</el-button>
        <el-button @click="reset()">重置</el-button>
        <el-button type="primary" @click="openDialog()">新增设备</el-button>
        <el-button type="warning" plain @click="importVisible = true">导入 Excel</el-button>
        <el-button type="success" plain :loading="exporting" @click="exportExcel"
          >导出 Excel</el-button
        >
      </div>

      <!-- 表格 -->
      <div class="min-h-0 flex-1 px-[18px] pb-1 pt-3">
        <el-table v-loading="loading" :data="list" height="100%" stripe empty-text="暂无设备">
          <el-table-column
            type="index"
            :index="rowIndex(pageNum, pageSize)"
            label="序号"
            width="70"
            align="center"
            fixed="left"
          />
          <el-table-column prop="deviceNo" label="设备编号" width="130" fixed="left" />
          <el-table-column
            prop="deviceName"
            label="设备名称"
            min-width="130"
            fixed="left"
            show-overflow-tooltip
          />
          <el-table-column prop="model" label="型号" width="110" show-overflow-tooltip />
          <el-table-column label="IMEI / SIM" width="160" show-overflow-tooltip>
            <template #default="{ row }">
              <div class="leading-tight text-[#64748b]">
                <div>{{ row.imei || '-' }}</div>
                <div class="text-[#94a3b8]">{{ row.simNo || '-' }}</div>
              </div>
            </template>
          </el-table-column>
          <el-table-column prop="groupName" label="分组" width="110" show-overflow-tooltip />
          <el-table-column prop="ownerName" label="所属用户" width="110" show-overflow-tooltip />
          <el-table-column label="状态" width="88" align="center">
            <template #default="{ row }">
              <el-tag :type="statusOption(row.status).tag" effect="light" round>
                {{ statusOption(row.status).label }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column label="最后位置" min-width="160" show-overflow-tooltip>
            <template #default="{ row }">
              <div v-if="row.lastLng != null && row.lastLat != null" class="leading-tight">
                <div class="text-[#334155]">
                  {{ Number(row.lastLng).toFixed(6) }}, {{ Number(row.lastLat).toFixed(6) }}
                </div>
                <div class="text-[#94a3b8]">{{ row.lastReportTime || '未上报' }}</div>
              </div>
              <span v-else class="text-[#cbd5e1]">未上报</span>
            </template>
          </el-table-column>
          <el-table-column prop="createdAt" label="创建时间" width="160" align="center" />
          <el-table-column label="操作" width="220" fixed="right" align="center">
            <template #default="{ row }">
              <el-button link type="primary" @click="openDialog(row as Device)">编辑</el-button>
              <el-button
                v-if="userStore.isAdmin"
                link
                type="primary"
                @click="openUsersDialog(row as Device)"
                >授权</el-button
              >
              <el-button link type="warning" @click="openResetToken(row as Device)">令牌</el-button>
              <el-button link type="danger" @click="openDelete(row as Device)">删除</el-button>
            </template>
          </el-table-column>
        </el-table>
      </div>

      <div class="flex shrink-0 justify-end px-[18px] pb-4 pt-2">
        <el-pagination
          v-model:current-page="pageNum"
          v-model:page-size="pageSize"
          :total="total"
          :page-sizes="[20, 50, 100]"
          layout="total, sizes, prev, pager, next, jumper"
          background
          @size-change="changePageSize"
          @current-change="changePage"
        />
      </div>
    </section>

    <!-- 设备表单 -->
    <DeviceFormDialog
      v-model="dialogVisible"
      :device="editingDevice"
      @success="handleDeviceSaved"
    />

    <!-- 导入 Excel -->
    <DeviceImportDialog v-model="importVisible" @success="handleImportSuccess" />

    <!-- 分组表单 -->
    <GroupFormDialog
      v-model="groupDialogVisible"
      :group="editingGroup"
      @success="handleGroupSaved"
    />

    <!-- 授权用户 -->
    <DeviceUsersDialog v-model="usersDialogVisible" :device="usersTarget" />

    <!-- 令牌展示 -->
    <DeviceTokenDialog v-model="tokenDialogVisible" :device="tokenTarget" :token="tokenValue" />

    <!-- 确认弹窗 -->
    <ConfirmDialog
      v-model="deleteVisible"
      title="确认删除该设备？"
      desc="删除后该设备的历史轨迹、告警记录会一并被清除"
      type="danger"
      @confirm="handleDelete"
    />
    <ConfirmDialog
      v-model="groupDeleteVisible"
      title="确认删除该分组？"
      desc="分组下的设备不会被删除，但需要重新分配归属"
      type="danger"
      @confirm="handleGroupDelete"
    />
    <ConfirmDialog
      v-model="resetVisible"
      title="确认重置 MQTT 令牌？"
      desc="重置后设备端需要重新配置新令牌才能接入"
      @confirm="handleResetConfirm"
    />
  </div>
</template>

<script setup lang="ts">
import { ElMessage } from 'element-plus'
import { deviceApi } from '@/api'
import { useDeviceStore } from '@/stores/device'
import { useUserStore } from '@/stores/user'
import type { Device, DeviceGroup } from '@/types'
import { rowIndex } from '@/utils/table'
import DeviceFormDialog from './components/DeviceFormDialog.vue'
import DeviceImportDialog from './components/DeviceImportDialog.vue'
import DeviceTokenDialog from './components/DeviceTokenDialog.vue'
import DeviceUsersDialog from './components/DeviceUsersDialog.vue'
import GroupFormDialog from './components/GroupFormDialog.vue'
import ConfirmDialog from '@/components/ConfirmDialog.vue'

const store = useDeviceStore()
const userStore = useUserStore()

const {
  groupsLoading,
  groupTreeRef,
  activeGroupId,
  groupTree,
  query,
  list,
  loading,
  pageNum,
  pageSize,
  total,
  tokenDialogVisible,
  tokenTarget,
  tokenValue
} = storeToRefs(store)
const {
  STATUS_OPTIONS,
  statusOption,
  search,
  reset,
  changePageSize,
  changePage,
  selectGroup,
  groupClick
} = store

// ---------- 导出 Excel ----------
const exporting = ref(false)
const exportExcel = async () => {
  if (exporting.value) return
  exporting.value = true
  try {
    const blob = await deviceApi.exportExcel({
      keyword: query.value.keyword?.trim() || undefined,
      status: query.value.status ?? undefined,
      groupId: activeGroupId.value
    })
    const now = new Date()
    const pad = (n: number) => String(n).padStart(2, '0')
    const stamp = `${now.getFullYear()}${pad(now.getMonth() + 1)}${pad(now.getDate())}${pad(now.getHours())}${pad(now.getMinutes())}${pad(now.getSeconds())}`
    const url = URL.createObjectURL(blob)
    const link = document.createElement('a')
    link.href = url
    link.download = `设备列表_${stamp}.xlsx`
    document.body.appendChild(link)
    link.click()
    document.body.removeChild(link)
    URL.revokeObjectURL(url)
    ElMessage.success('导出成功')
  } catch {
    // 错误提示由请求拦截器处理
  } finally {
    exporting.value = false
  }
}

// ---------- 导入 Excel ----------
const importVisible = ref(false)
const handleImportSuccess = async () => {
  await Promise.all([store.fetchList(), store.fetchGroups()])
}

// ---------- 设备新增 / 编辑 ----------
const dialogVisible = ref(false)
const editingDevice = ref<Device | null>(null)
const openDialog = (row?: Device) => {
  editingDevice.value = row ?? null
  dialogVisible.value = true
}
const handleDeviceSaved = async () => {
  await Promise.all([store.fetchList(), store.fetchGroups()])
}

// ---------- 分组表单 ----------
const groupDialogVisible = ref(false)
const editingGroup = ref<DeviceGroup | null>(null)
const openGroupDialog = (row?: DeviceGroup) => {
  editingGroup.value = row ?? null
  groupDialogVisible.value = true
}
const handleGroupSaved = async () => {
  await Promise.all([store.fetchGroups(), store.fetchList()])
}

// ---------- 授权用户 ----------
const usersDialogVisible = ref(false)
const usersTarget = ref<Device | null>(null)
const openUsersDialog = (row: Device) => {
  usersTarget.value = row
  usersDialogVisible.value = true
}

// ---------- MQTT 令牌 ----------
onMounted(() => {
  // 普通用户无用户列表权限，仅管理员拉取全部用户供选择/授权
  if (userStore.isAdmin) store.fetchUsers()
  store.fetchGroups()
  store.fetchList()
})

// ---------- 删除设备 ----------
const deleteVisible = ref(false)
const deletingDevice = ref<Device | null>(null)
const openDelete = (row: Device) => {
  deletingDevice.value = row
  deleteVisible.value = true
}
const handleDelete = () => {
  if (deletingDevice.value) store.remove(deletingDevice.value)
}

// ---------- 删除分组 ----------
const groupDeleteVisible = ref(false)
const deletingGroupId = ref<number | null>(null)
const openGroupDelete = (data: DeviceGroup) => {
  deletingGroupId.value = data.id
  groupDeleteVisible.value = true
}
const handleGroupDelete = () => {
  if (deletingGroupId.value != null) store.deleteGroup(deletingGroupId.value)
}

// ---------- 重置令牌 ----------
const resetVisible = ref(false)
const resetTokenTarget = ref<Device | null>(null)
const openResetToken = (row: Device) => {
  resetTokenTarget.value = row
  resetVisible.value = true
}
const handleResetConfirm = () => {
  if (resetTokenTarget.value) store.resetToken(resetTokenTarget.value)
}
</script>
