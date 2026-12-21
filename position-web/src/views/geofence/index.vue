<template>
  <div class="flex h-full min-h-0 flex-col gap-4">
    <!-- 搜索栏 -->
    <section
      class="rounded-xl border border-[#eef2f7] bg-white px-[18px] py-4 shadow-[0_2px_10px_rgba(15,23,42,0.04)]"
    >
      <el-form
        :inline="true"
        :model="query"
        class="flex flex-wrap items-center gap-x-4 gap-y-3 [&_.el-form-item]:m-0!"
        @submit.prevent="search"
      >
        <el-form-item label="围栏名称">
          <el-input
            v-model="query.keyword"
            placeholder="请输入围栏名称"
            clearable
            class="w-[170px]!"
            @keyup.enter="search"
          />
        </el-form-item>
        <el-form-item label="类型">
          <el-select v-model="query.fenceType" placeholder="全部" clearable class="w-[120px]!">
            <el-option
              v-for="item in FENCE_TYPES"
              :key="item.value"
              :label="item.label"
              :value="item.value"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="query.status" placeholder="全部" clearable class="w-[120px]!">
            <el-option label="启用" :value="1" />
            <el-option label="停用" :value="0" />
          </el-select>
        </el-form-item>
        <el-form-item v-if="isAdmin" label="所属用户">
          <el-select
            v-model="query.userId"
            placeholder="全部"
            clearable
            filterable
            class="w-[150px]!"
          >
            <el-option
              v-for="user in userOptions"
              :key="user.id"
              :label="user.label"
              :value="user.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="search()">查询</el-button>
          <el-button @click="reset()">重置</el-button>
          <el-button type="primary" @click="openDialog()">新增围栏</el-button>
        </el-form-item>
      </el-form>
    </section>

    <!-- 表格 -->
    <section
      class="flex min-h-0 flex-1 flex-col overflow-hidden rounded-xl border border-[#eef2f7] bg-white shadow-[0_2px_10px_rgba(15,23,42,0.04)]"
    >
      <div class="min-h-0 flex-1 px-[18px] py-3">
        <el-table v-loading="loading" :data="list" height="100%" stripe empty-text="暂无围栏数据">
          <el-table-column
            type="index"
            :index="rowIndex(pageNum, pageSize)"
            label="序号"
            width="70"
            align="center"
          />
          <el-table-column prop="id" label="ID" width="70" align="center" />
          <el-table-column prop="fenceName" label="围栏名称" min-width="150" show-overflow-tooltip>
            <template #default="{ row }">
              <span class="font-medium text-[#0f172a]">{{ row.fenceName }}</span>
            </template>
          </el-table-column>
          <el-table-column prop="fenceType" label="类型" width="90" align="center">
            <template #default="{ row }">
              <el-tag :type="fenceTypeTag(row.fenceType)" effect="light">
                {{ fenceTypeLabel(row.fenceType) }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column label="范围" min-width="210">
            <template #default="{ row }">
              <span v-if="row.fenceType === 1" class="text-[#475569]">
                圆心 ({{ row.centerLng }}, {{ row.centerLat }}) · {{ row.radius }} 米
              </span>
              <span v-else class="text-[#475569]"> {{ pointCount(row.points) }} 个顶点 </span>
            </template>
          </el-table-column>
          <el-table-column prop="userName" label="所属用户" width="120" />
          <el-table-column prop="alertType" label="告警方式" width="120" align="center">
            <template #default="{ row }">
              <el-tag :type="alertTypeTag(row.alertType)" effect="light">
                {{ alertTypeLabel(row.alertType) }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column label="状态" width="90" align="center">
            <template #default="{ row }">
              <el-switch
                :model-value="row.status === 1"
                :loading="statusLoadingId === row.id"
                @change="(val: boolean | string | number) => changeStatus(row, val)"
              />
            </template>
          </el-table-column>
          <el-table-column label="颜色" width="80" align="center">
            <template #default="{ row }">
              <span
                class="inline-block h-5 w-5 rounded border border-[#e2e8f0] align-middle"
                :style="{ backgroundColor: row.color || DEFAULT_COLOR }"
                :title="row.color || DEFAULT_COLOR"
              />
            </template>
          </el-table-column>
          <el-table-column prop="remark" label="备注" min-width="150" show-overflow-tooltip>
            <template #default="{ row }">
              <span class="text-[#475569]">{{ row.remark || '-' }}</span>
            </template>
          </el-table-column>
          <el-table-column prop="createdAt" label="创建时间" width="165">
            <template #default="{ row }">
              <span class="text-[#94a3b8]">{{ formatTime(row.createdAt) }}</span>
            </template>
          </el-table-column>
          <el-table-column label="操作" width="130" fixed="right" align="center">
            <template #default="{ row }">
              <el-button link type="primary" @click="openDialog(row)">编辑</el-button>
              <el-button link type="danger" @click="openDelete(row)">删除</el-button>
            </template>
          </el-table-column>
        </el-table>
      </div>
      <div class="flex shrink-0 justify-end px-[18px] pb-3.5">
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

    <!-- 新增 / 编辑弹窗 -->
    <GeofenceFormDialog
      v-model="dialogVisible"
      :geofence="editingGeofence"
      :user-options="userOptions"
      @success="fetchList"
    />

    <!-- 删除确认 -->
    <ConfirmDialog
      v-model="deleteVisible"
      title="确认删除该围栏？"
      desc="删除后其关联的告警规则不会被移除，但不再触发越界告警"
      type="danger"
      @confirm="handleDelete"
    />
  </div>
</template>

<script setup lang="ts">
import { ElMessage } from 'element-plus'
import { geofenceApi, userApi } from '@/api'
import { useUserStore } from '@/stores/user'
import type { Geofence, GeofenceQuery, SysUser } from '@/types'
import { rowIndex } from '@/utils/table'
import GeofenceFormDialog from './components/GeofenceFormDialog.vue'
import ConfirmDialog from '@/components/ConfirmDialog.vue'
import {
  DEFAULT_COLOR,
  FENCE_TYPES,
  alertTypeLabel,
  alertTypeTag,
  fenceTypeLabel,
  fenceTypeTag,
  formatTime,
  pointCount
} from './geofenceMeta'

const userStore = useUserStore()
const isAdmin = computed(() => userStore.isAdmin)

const query = reactive<GeofenceQuery>({
  keyword: '',
  fenceType: undefined,
  status: undefined,
  userId: undefined
})
const list = ref<Geofence[]>([])
const loading = ref(false)
const pageNum = ref(1)
const pageSize = ref(20)
const total = ref(0)
const statusLoadingId = ref<number | null>(null)

const userOptions = ref<{ id: number; label: string }[]>([])

const loadUsers = async () => {
  try {
    const res = await userApi.page({ pageNum: 1, pageSize: 100 })
    userOptions.value = (res.records || []).map((u: SysUser) => ({
      id: u.id,
      label: u.nickname ? `${u.nickname}（${u.username}）` : u.username
    }))
  } catch {
    userOptions.value = []
  }
}

const fetchList = async () => {
  loading.value = true
  try {
    const res = await geofenceApi.page({
      ...query,
      pageNum: pageNum.value,
      pageSize: pageSize.value
    })
    list.value = res.records || []
    total.value = res.total || 0
  } finally {
    loading.value = false
  }
}

const search = () => {
  pageNum.value = 1
  fetchList()
}
const reset = () => {
  query.keyword = ''
  query.fenceType = undefined
  query.status = undefined
  query.userId = undefined
  pageNum.value = 1
  fetchList()
}
const changePageSize = () => {
  pageNum.value = 1
  fetchList()
}
const changePage = () => fetchList()

const changeStatus = async (row: Geofence, val: boolean | string | number) => {
  const status = val ? 1 : 0
  statusLoadingId.value = row.id
  try {
    await geofenceApi.changeStatus(row.id, status)
    ElMessage.success(status === 1 ? '已启用' : '已停用')
    row.status = status
  } finally {
    statusLoadingId.value = null
  }
}

// ---------- 表单 ----------
const dialogVisible = ref(false)
const editingGeofence = ref<Geofence | null>(null)
const openDialog = (row?: Geofence) => {
  editingGeofence.value = row ?? null
  dialogVisible.value = true
}

onMounted(() => {
  // 普通用户无需拉取全部用户（后端强制归属本人）
  if (isAdmin.value) {
    loadUsers().then(fetchList)
  } else {
    fetchList()
  }
})

// ---------- 删除 ----------
const deleteVisible = ref(false)
const deletingId = ref<number | null>(null)
const openDelete = (row: Geofence) => {
  deletingId.value = row.id
  deleteVisible.value = true
}
const handleDelete = async () => {
  if (deletingId.value != null) {
    try {
      await geofenceApi.remove(deletingId.value)
      ElMessage.success('删除成功')
      fetchList()
    } catch {
      // 请求拦截器已提示
    }
  }
}
</script>
