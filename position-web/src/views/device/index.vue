<template>
  <div class="flex h-full min-h-0 gap-4">
    <!-- 左侧：设备分组 -->
    <section
      class="flex w-[250px] shrink-0 flex-col overflow-hidden rounded-xl border border-[#eef2f7] bg-white shadow-[0_2px_10px_rgba(15,23,42,0.04)]"
    >
      <div class="flex items-center justify-between border-b border-[#eef2f7] px-4 py-3">
        <span class="text-[14px] font-semibold text-[#0f172a]">设备分组</span>
        <el-button type="primary" link @click="openGroupDialog()">新增</el-button>
      </div>
      <div v-loading="groupsLoading" class="min-h-0 flex-1 overflow-auto px-2 py-2">
        <!-- 全部设备 -->
        <div
          class="mb-1 flex cursor-pointer items-center gap-1.5 rounded-lg px-2.5 py-2 text-[13px] transition-colors"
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
              <span class="truncate text-[13px]">{{ data.groupName }}</span>
              <span class="flex shrink-0 items-center gap-0.5">
                <span class="text-[11px] text-[#94a3b8] group-hover:hidden">{{
                  data.deviceCount ?? 0
                }}</span>
                <span class="hidden items-center group-hover:flex" @click.stop>
                  <el-button link type="primary" size="small" @click.stop="openGroupDialog(data)"
                    >编辑</el-button
                  >
                  <el-popconfirm
                    title="确认删除该分组？"
                    width="160"
                    @confirm="deleteGroup(data.id)"
                  >
                    <template #reference>
                      <el-button link type="danger" size="small">删除</el-button>
                    </template>
                  </el-popconfirm>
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
        class="flex flex-wrap items-center gap-x-4 gap-y-3 border-b border-[#eef2f7] px-[18px] py-3.5"
      >
        <el-input
          v-model="query.keyword"
          placeholder="设备编号 / 名称 / IMEI / SIM卡号"
          clearable
          class="w-[240px]!"
          @keyup.enter="search"
        />
        <el-select v-model="query.status" placeholder="全部状态" clearable class="w-[120px]!">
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
      </div>

      <!-- 表格 -->
      <div class="min-h-0 flex-1 px-[18px] pb-1 pt-3">
        <el-table v-loading="loading" :data="list" height="100%" stripe empty-text="暂无设备">
          <el-table-column prop="deviceNo" label="设备编号" width="130">
            <template #default="{ row }">
              <span class="font-medium text-[#0f172a]">{{ row.deviceNo }}</span>
            </template>
          </el-table-column>
          <el-table-column prop="deviceName" label="设备名称" min-width="130" show-overflow-tooltip>
            <template #default="{ row }">
              <span class="text-[#334155]">{{ row.deviceName || '-' }}</span>
            </template>
          </el-table-column>
          <el-table-column prop="model" label="型号" width="110" show-overflow-tooltip>
            <template #default="{ row }">
              <span class="text-[12px] text-[#64748b]">{{ row.model || '-' }}</span>
            </template>
          </el-table-column>
          <el-table-column label="IMEI / SIM" width="160" show-overflow-tooltip>
            <template #default="{ row }">
              <div class="text-[12px] leading-tight text-[#64748b]">
                <div>{{ row.imei || '-' }}</div>
                <div class="text-[#94a3b8]">{{ row.simNo || '-' }}</div>
              </div>
            </template>
          </el-table-column>
          <el-table-column label="分组" width="110" show-overflow-tooltip>
            <template #default="{ row }">
              <span class="text-[12px] text-[#64748b]">{{ row.groupName || '-' }}</span>
            </template>
          </el-table-column>
          <el-table-column label="所属用户" width="110" show-overflow-tooltip>
            <template #default="{ row }">
              <span class="text-[12px] text-[#64748b]">{{ row.ownerName || '-' }}</span>
            </template>
          </el-table-column>
          <el-table-column label="状态" width="88" align="center">
            <template #default="{ row }">
              <el-tag :type="statusOption(row.status).tag" effect="light" size="small" round>
                {{ statusOption(row.status).label }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column label="最后位置" min-width="160" show-overflow-tooltip>
            <template #default="{ row }">
              <div
                v-if="row.lastLng != null && row.lastLat != null"
                class="text-[12px] leading-tight"
              >
                <div class="text-[#334155]">
                  {{ Number(row.lastLng).toFixed(6) }}, {{ Number(row.lastLat).toFixed(6) }}
                </div>
                <div class="text-[#94a3b8]">{{ row.lastReportTime || '未上报' }}</div>
              </div>
              <span v-else class="text-[12px] text-[#cbd5e1]">未上报</span>
            </template>
          </el-table-column>
          <el-table-column prop="createdAt" label="创建时间" width="160">
            <template #default="{ row }">
              <span class="text-[12px] text-[#64748b]">{{ row.createdAt || '-' }}</span>
            </template>
          </el-table-column>
          <el-table-column label="操作" width="250" fixed="right" align="center">
            <template #default="{ row }">
              <el-button link type="primary" @click="openDialog(row)">编辑</el-button>
              <el-button link type="primary" @click="openUsersDialog(row)">授权</el-button>
              <el-popconfirm title="确认重置 MQTT 令牌？" width="190" @confirm="resetToken(row)">
                <template #reference>
                  <el-button link type="warning">令牌</el-button>
                </template>
              </el-popconfirm>
              <el-popconfirm title="确认删除该设备？" width="160" @confirm="remove(row)">
                <template #reference>
                  <el-button link type="danger">删除</el-button>
                </template>
              </el-popconfirm>
            </template>
          </el-table-column>
        </el-table>
      </div>

      <div class="flex shrink-0 justify-end px-[18px] pb-4 pt-2">
        <el-pagination
          v-model:current-page="pageNum"
          v-model:page-size="pageSize"
          :total="total"
          :page-sizes="[10, 20, 50, 100]"
          layout="total, sizes, prev, pager, next, jumper"
          background
          @size-change="changePageSize"
          @current-change="changePage"
        />
      </div>
    </section>

    <!-- 设备表单 -->
    <el-dialog
      v-model="dialogVisible"
      :title="formMode === 'create' ? '新增设备' : '编辑设备'"
      width="640px"
      destroy-on-close
    >
      <el-form ref="formRef" :model="form" :rules="rules" label-width="92px">
        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item label="设备编号" prop="deviceNo">
              <el-input v-model="form.deviceNo" placeholder="字母、数字、_ -" maxlength="64" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="设备名称" prop="deviceName">
              <el-input v-model="form.deviceName" placeholder="如：1号运输车" maxlength="128" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="设备型号" prop="model">
              <el-input v-model="form.model" placeholder="选填" maxlength="64" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="固件版本" prop="firmwareVersion">
              <el-input v-model="form.firmwareVersion" placeholder="选填" maxlength="32" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="IMEI" prop="imei">
              <el-input v-model="form.imei" placeholder="选填" maxlength="32" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="SIM卡号" prop="simNo">
              <el-input v-model="form.simNo" placeholder="选填" maxlength="32" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="所属分组" prop="groupId">
              <el-tree-select
                v-model="form.groupId"
                :data="groupTree"
                :props="{ value: 'id', label: 'groupName', children: 'children' }"
                check-strictly
                default-expand-all
                :render-after-expand="false"
                clearable
                placeholder="未分组"
                class="w-full!"
              />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="所属用户" prop="ownerId">
              <el-select
                v-model="form.ownerId"
                placeholder="未指定"
                clearable
                filterable
                class="w-full!"
              >
                <el-option
                  v-for="user in allUsers"
                  :key="user.id"
                  :label="userLabel(user)"
                  :value="user.id"
                />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="状态" prop="status">
              <el-select v-model="form.status" class="w-full!">
                <el-option
                  v-for="item in STATUS_OPTIONS"
                  :key="item.value"
                  :label="item.label"
                  :value="item.value"
                />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="MQTT令牌" prop="mqttToken">
              <el-input
                v-model="form.mqttToken"
                :placeholder="formMode === 'create' ? '留空自动生成' : '留空表示不修改'"
                maxlength="255"
              />
            </el-form-item>
          </el-col>
        </el-row>
        <p class="m-0 mt-1 text-[12px] leading-relaxed text-[#94a3b8]">
          所属用户将自动绑定为设备所有者；其他用户的查看权限可在保存后通过「授权」分配。
        </p>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submit">确定</el-button>
      </template>
    </el-dialog>

    <!-- 分组表单 -->
    <el-dialog
      v-model="groupDialogVisible"
      :title="groupFormMode === 'create' ? '新增分组' : '编辑分组'"
      width="480px"
      destroy-on-close
    >
      <el-form ref="groupFormRef" :model="groupForm" :rules="groupRules" label-width="90px">
        <el-form-item label="分组名称" prop="groupName">
          <el-input v-model="groupForm.groupName" placeholder="如：华东车队" maxlength="128" />
        </el-form-item>
        <el-form-item label="上级分组" prop="parentId">
          <el-tree-select
            v-model="groupForm.parentId"
            :data="groupParentOptions"
            :props="{ value: 'id', label: 'groupName', children: 'children' }"
            check-strictly
            default-expand-all
            :render-after-expand="false"
            class="w-full!"
          />
        </el-form-item>
        <el-form-item label="所属用户" prop="ownerId">
          <el-select
            v-model="groupForm.ownerId"
            placeholder="选填"
            clearable
            filterable
            class="w-full!"
          >
            <el-option
              v-for="user in allUsers"
              :key="user.id"
              :label="userLabel(user)"
              :value="user.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="排序" prop="sort">
          <el-input-number v-model="groupForm.sort" :min="0" :max="9999" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="groupDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="groupSubmitting" @click="submitGroup">确定</el-button>
      </template>
    </el-dialog>

    <!-- 授权用户 -->
    <el-dialog
      v-model="usersDialogVisible"
      :title="`授权用户 - ${usersTarget?.deviceNo ?? ''}`"
      width="640px"
      destroy-on-close
    >
      <p class="mb-3 text-[13px] text-[#64748b]">
        所有者「{{
          usersTarget?.ownerName || '未指定'
        }}」默认拥有权限，可在下方分配被授权查看的用户：
      </p>
      <div v-loading="usersLoading">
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
        <el-button @click="usersDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="usersSubmitting" @click="submitUsers"
          >保存授权</el-button
        >
      </template>
    </el-dialog>

    <!-- 令牌展示 -->
    <el-dialog
      v-model="tokenDialogVisible"
      :title="`MQTT 令牌 - ${tokenTarget?.deviceNo ?? ''}`"
      width="520px"
    >
      <p class="mb-3 text-[13px] text-[#64748b]">
        令牌仅本次展示，请及时保存；设备上报位置时需携带该令牌鉴权。
      </p>
      <div class="flex items-center gap-2 rounded-lg bg-[#f8fafc] px-3 py-2.5">
        <code class="min-w-0 flex-1 break-all text-[13px] text-[#334155]">{{ tokenValue }}</code>
        <el-button type="primary" size="small" @click="copyToken">复制</el-button>
      </div>
      <template #footer>
        <el-button type="primary" @click="tokenDialogVisible = false">知道了</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ElMessage } from 'element-plus'
import type { FormInstance } from 'element-plus'
import { deviceApi, deviceGroupApi } from '@/api'
import { useDeviceStore } from '@/stores/device'
import type { Device, DeviceGroup, DeviceGroupSaveData, DeviceSaveData, GroupNode } from '@/types'

const store = useDeviceStore()

const {
  allUsers,
  groupsLoading,
  groupTreeRef,
  activeGroupId,
  groupTree,
  query,
  list,
  loading,
  pageNum,
  pageSize,
  total
} = storeToRefs(store)
const {
  STATUS_OPTIONS,
  statusOption,
  userLabel,
  search,
  reset,
  changePageSize,
  changePage,
  selectGroup,
  groupClick,
  remove,
  deleteGroup
} = store

// ---------- 设备新增 / 编辑 ----------
const dialogVisible = ref(false)
const formMode = ref<'create' | 'edit'>('create')
const submitting = ref(false)
const formRef = ref<FormInstance>()
const form = reactive<DeviceSaveData>({
  deviceNo: '',
  deviceName: '',
  imei: '',
  model: '',
  simNo: '',
  firmwareVersion: '',
  mqttToken: '',
  ownerId: undefined,
  groupId: undefined,
  status: 0
})
const rules = {
  deviceNo: [
    { required: true, message: '请输入设备编号', trigger: 'blur' },
    {
      pattern: /^[A-Za-z0-9_-]+$/,
      message: '仅支持字母、数字、下划线、连字符',
      trigger: 'blur'
    }
  ],
  imei: [{ pattern: /^[A-Za-z0-9]*$/, message: 'IMEI 仅支持字母、数字', trigger: 'blur' }]
}

const openDialog = (row?: Device) => {
  formMode.value = row ? 'edit' : 'create'
  form.id = row?.id
  form.deviceNo = row?.deviceNo ?? ''
  form.deviceName = row?.deviceName ?? ''
  form.imei = row?.imei ?? ''
  form.model = row?.model ?? ''
  form.simNo = row?.simNo ?? ''
  form.firmwareVersion = row?.firmwareVersion ?? ''
  form.mqttToken = ''
  form.ownerId = row?.ownerId ?? undefined
  form.groupId = row ? (row.groupId ?? undefined) : activeGroupId.value
  form.status = row?.status ?? 0
  formRef.value?.clearValidate()
  dialogVisible.value = true
}

const submit = async () => {
  try {
    await formRef.value?.validate()
  } catch {
    return
  }
  submitting.value = true
  try {
    const payload: DeviceSaveData = {
      deviceNo: form.deviceNo.trim(),
      deviceName: form.deviceName?.trim() || undefined,
      imei: form.imei?.trim() || undefined,
      model: form.model?.trim() || undefined,
      simNo: form.simNo?.trim() || undefined,
      firmwareVersion: form.firmwareVersion?.trim() || undefined,
      mqttToken: form.mqttToken?.trim() || undefined,
      ownerId: form.ownerId || undefined,
      groupId: form.groupId || undefined,
      status: form.status
    }
    if (formMode.value === 'create') {
      await deviceApi.create(payload)
      ElMessage.success('新增成功')
    } else {
      await deviceApi.update(form.id!, payload)
      ElMessage.success('修改成功')
    }
    dialogVisible.value = false
    await Promise.all([store.fetchList(), store.fetchGroups()])
  } finally {
    submitting.value = false
  }
}

// ---------- 分组表单 ----------
const groupDialogVisible = ref(false)
const groupFormMode = ref<'create' | 'edit'>('create')
const groupSubmitting = ref(false)
const groupFormRef = ref<FormInstance>()
const groupForm = reactive<DeviceGroupSaveData>({
  groupName: '',
  parentId: 0,
  ownerId: undefined,
  sort: 0
})
const groupRules = {
  groupName: [{ required: true, message: '请输入分组名称', trigger: 'blur' }]
}

const removeSubtree = (nodes: GroupNode[], id: number): GroupNode[] =>
  nodes
    .filter(n => n.id !== id)
    .map(n => ({
      ...n,
      children: n.children ? removeSubtree(n.children, id) : undefined
    }))

const groupParentOptions = computed(() => {
  let nodes = groupTree.value
  if (groupFormMode.value === 'edit' && groupForm.id != null) {
    nodes = removeSubtree(nodes, groupForm.id)
  }
  return [{ id: 0, groupName: '顶级（无分组）', children: nodes }]
})

const openGroupDialog = (row?: DeviceGroup) => {
  groupFormMode.value = row ? 'edit' : 'create'
  groupForm.id = row?.id
  groupForm.groupName = row?.groupName ?? ''
  groupForm.parentId = row?.parentId ?? 0
  groupForm.ownerId = row?.ownerId ?? undefined
  groupForm.sort = row?.sort ?? 0
  groupFormRef.value?.clearValidate()
  groupDialogVisible.value = true
}

const submitGroup = async () => {
  try {
    await groupFormRef.value?.validate()
  } catch {
    return
  }
  groupSubmitting.value = true
  try {
    const payload: DeviceGroupSaveData = {
      groupName: groupForm.groupName.trim(),
      parentId: groupForm.parentId ?? 0,
      ownerId: groupForm.ownerId || undefined,
      sort: groupForm.sort ?? 0
    }
    if (groupFormMode.value === 'create') {
      await deviceGroupApi.create(payload)
      ElMessage.success('新增成功')
    } else {
      await deviceGroupApi.update(groupForm.id!, payload)
      ElMessage.success('修改成功')
    }
    groupDialogVisible.value = false
    await Promise.all([store.fetchGroups(), store.fetchList()])
  } finally {
    groupSubmitting.value = false
  }
}

// ---------- 授权用户 ----------
const usersDialogVisible = ref(false)
const usersLoading = ref(false)
const usersSubmitting = ref(false)
const usersTarget = ref<Device | null>(null)
const authorizedUserIds = ref<number[]>([])

const transferUserOptions = computed(() =>
  allUsers.value
    .filter(u => u.id !== usersTarget.value?.ownerId)
    .map(u => ({ id: u.id, label: userLabel(u) }))
)

const openUsersDialog = async (row: Device) => {
  usersTarget.value = row
  authorizedUserIds.value = []
  usersDialogVisible.value = true
  usersLoading.value = true
  try {
    const bindings = await deviceApi.listUsers(row.id)
    authorizedUserIds.value = bindings
      .filter(item => item.relationType === 2)
      .map(item => item.userId)
  } catch {
    authorizedUserIds.value = []
  } finally {
    usersLoading.value = false
  }
}

const submitUsers = async () => {
  if (!usersTarget.value) return
  usersSubmitting.value = true
  try {
    await deviceApi.assignUsers(usersTarget.value.id, authorizedUserIds.value)
    ElMessage.success('授权已保存')
    usersDialogVisible.value = false
  } finally {
    usersSubmitting.value = false
  }
}

// ---------- MQTT 令牌 ----------
const tokenDialogVisible = ref(false)
const tokenTarget = ref<Device | null>(null)
const tokenValue = ref('')

const resetToken = async (row: Device) => {
  try {
    const token = await deviceApi.resetToken(row.id)
    tokenTarget.value = row
    tokenValue.value = token
    tokenDialogVisible.value = true
  } catch {
    // 业务错误已由请求拦截器提示
  }
}

const copyToken = async () => {
  try {
    await navigator.clipboard.writeText(tokenValue.value)
    ElMessage.success('已复制到剪贴板')
  } catch {
    ElMessage.warning('复制失败，请手动选择复制')
  }
}

onMounted(() => {
  store.fetchUsers()
  store.fetchGroups()
  store.fetchList()
})
</script>
