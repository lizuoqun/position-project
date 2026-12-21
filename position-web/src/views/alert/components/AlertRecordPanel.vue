<template>
  <div class="flex h-full min-h-0 flex-col gap-4">
    <!-- 搜索栏 -->
    <section
      class="rounded-xl border border-[#eef2f7] bg-white px-[18px] py-4 shadow-[0_2px_10px_rgba(15,23,42,0.04)]"
    >
      <el-form
        :inline="true"
        :model="recordQuery"
        class="flex flex-wrap items-center gap-x-4 gap-y-3 [&_.el-form-item]:m-0!"
        @submit.prevent="searchRecords"
      >
        <el-form-item label="关键字">
          <el-input
            v-model="recordQuery.keyword"
            placeholder="设备编号 / 告警内容"
            clearable
            class="w-[190px]!"
            @keyup.enter="searchRecords"
          />
        </el-form-item>
        <el-form-item label="告警类型">
          <el-select
            v-model="recordQuery.alertType"
            placeholder="全部"
            clearable
            class="w-[130px]!"
          >
            <el-option
              v-for="item in ALERT_TYPES"
              :key="item.value"
              :label="item.label"
              :value="item.value"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="处理状态">
          <el-select
            v-model="recordQuery.handleStatus"
            placeholder="全部"
            clearable
            class="w-[120px]!"
          >
            <el-option
              v-for="item in HANDLE_STATUSES"
              :key="item.value"
              :label="item.label"
              :value="item.value"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="设备">
          <el-select
            v-model="recordQuery.deviceId"
            placeholder="全部"
            clearable
            filterable
            class="w-[150px]!"
          >
            <el-option v-for="d in deviceOptions" :key="d.id" :label="d.label" :value="d.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="时间范围">
          <el-date-picker
            v-model="recordDateRange"
            type="datetimerange"
            range-separator="至"
            start-placeholder="开始时间"
            end-placeholder="结束时间"
            value-format="YYYY-MM-DD HH:mm:ss"
            class="w-[300px]!"
          />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="searchRecords()">查询</el-button>
          <el-button @click="resetRecords()">重置</el-button>
        </el-form-item>
      </el-form>
    </section>

    <!-- 表格 -->
    <section
      class="flex min-h-0 flex-1 flex-col overflow-hidden rounded-xl border border-[#eef2f7] bg-white shadow-[0_2px_10px_rgba(15,23,42,0.04)]"
    >
      <div
        class="flex shrink-0 items-center justify-between border-b border-[#eef2f7] px-[18px] py-2.5"
      >
        <span class="text-[#64748b]"> 已选 {{ selectedRecords.length }} 条 </span>
        <div class="flex items-center gap-2">
          <el-button type="success" :disabled="!selectedRecords.length" @click="batchHandle(1)"
            >标记已处理</el-button
          >
          <el-button :disabled="!selectedRecords.length" @click="batchHandle(2)">忽略</el-button>
        </div>
      </div>
      <div class="min-h-0 flex-1 px-[18px] py-3">
        <el-table
          v-loading="recordLoading"
          :data="recordList"
          height="100%"
          stripe
          empty-text="暂无告警记录"
          @selection-change="onRecordSelectionChange"
        >
          <el-table-column type="selection" width="46" align="center" />
          <el-table-column
            type="index"
            :index="rowIndex(recordPageNum, recordPageSize)"
            label="序号"
            width="70"
            align="center"
          />
          <el-table-column prop="id" label="ID" width="70" align="center" />
          <el-table-column prop="deviceName" label="设备" min-width="140" show-overflow-tooltip>
            <template #default="{ row }">
              <span class="font-medium text-[#0f172a]">{{
                row.deviceName || row.deviceNo || '-'
              }}</span>
              <div v-if="row.deviceNo" class="text-[#94a3b8]">
                {{ row.deviceNo }}
              </div>
            </template>
          </el-table-column>
          <el-table-column prop="alertType" label="告警类型" width="110" align="center">
            <template #default="{ row }">
              <el-tag :type="alertTypeTag(row.alertType)" effect="light">
                {{ alertTypeLabel(row.alertType) }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column
            prop="alertContent"
            label="告警内容"
            min-width="180"
            show-overflow-tooltip
          />
          <el-table-column prop="userName" label="所属用户" width="110" />
          <el-table-column prop="alertTime" label="告警时间" width="165">
            <template #default="{ row }">
              <span class="text-[#94a3b8]">{{ formatTime(row.alertTime) }}</span>
            </template>
          </el-table-column>
          <el-table-column prop="handleStatus" label="处理状态" width="100" align="center">
            <template #default="{ row }">
              <el-tag :type="handleStatusTag(row.handleStatus)" effect="light">
                {{ handleStatusLabel(row.handleStatus) }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column label="处理信息" min-width="160">
            <template #default="{ row }">
              <span v-if="row.handleStatus !== 0" class="text-[#475569]">
                {{ row.handleUserName || '-' }} · {{ formatTime(row.handleTime) }}
              </span>
              <span v-else class="text-[#cbd5e1]">-</span>
            </template>
          </el-table-column>
          <el-table-column label="操作" width="170" fixed="right" align="center">
            <template #default="{ row }">
              <template v-if="row.handleStatus === 0">
                <el-button link type="success" @click="handleOne(row, 1)">处理</el-button>
                <el-button link @click="handleOne(row, 2)">忽略</el-button>
              </template>
              <el-button v-else link @click="handleOne(row, row.handleStatus === 1 ? 2 : 1)">{{
                row.handleStatus === 1 ? '改为忽略' : '改为已处理'
              }}</el-button>
              <el-button link type="danger" @click="openDelete(row)">删除</el-button>
            </template>
          </el-table-column>
        </el-table>
      </div>
      <div class="flex shrink-0 justify-end px-[18px] pb-3.5">
        <el-pagination
          v-model:current-page="recordPageNum"
          v-model:page-size="recordPageSize"
          :total="recordTotal"
          :page-sizes="[20, 50, 100]"
          layout="total, sizes, prev, pager, next, jumper"
          background
          @size-change="changeRecordPageSize"
          @current-change="changeRecordPage"
        />
      </div>
    </section>

    <!-- 删除确认 -->
    <ConfirmDialog
      v-model="deleteVisible"
      title="确认删除该告警？"
      desc="删除后无法恢复该告警记录"
      type="danger"
      @confirm="handleDelete"
    />
  </div>
</template>

<script setup lang="ts">
import { ElMessage } from 'element-plus'
import { alertRecordApi, deviceApi } from '@/api'
import type { AlertHandleData, AlertRecord, AlertRecordQuery, Device } from '@/types'
import { rowIndex } from '@/utils/table'
import {
  ALERT_TYPES,
  HANDLE_STATUSES,
  alertTypeLabel,
  alertTypeTag,
  formatTime,
  handleStatusLabel,
  handleStatusTag
} from '../alertMeta'
import ConfirmDialog from '@/components/ConfirmDialog.vue'

const deviceOptions = ref<{ id: number; label: string }[]>([])

const loadDevices = async () => {
  try {
    const devices = await deviceApi.page({ pageNum: 1, pageSize: 100 })
    deviceOptions.value = (devices.records || []).map((d: Device) => ({
      id: d.id,
      label: d.deviceName ? `${d.deviceName}（${d.deviceNo}）` : d.deviceNo
    }))
  } catch {
    deviceOptions.value = []
  }
}

const recordQuery = reactive<AlertRecordQuery>({
  keyword: '',
  alertType: undefined,
  handleStatus: undefined,
  deviceId: undefined
})
const recordDateRange = ref<string[]>([])
const recordList = ref<AlertRecord[]>([])
const recordLoading = ref(false)
const recordPageNum = ref(1)
const recordPageSize = ref(20)
const recordTotal = ref(0)
const selectedRecords = ref<AlertRecord[]>([])

const fetchRecords = async () => {
  recordLoading.value = true
  try {
    const params: AlertRecordQuery = {
      ...recordQuery,
      startTime: recordDateRange.value?.[0] || undefined,
      endTime: recordDateRange.value?.[1] || undefined,
      pageNum: recordPageNum.value,
      pageSize: recordPageSize.value
    }
    const res = await alertRecordApi.page(params)
    recordList.value = res.records || []
    recordTotal.value = res.total || 0
    selectedRecords.value = []
  } finally {
    recordLoading.value = false
  }
}
const searchRecords = () => {
  recordPageNum.value = 1
  fetchRecords()
}
const resetRecords = () => {
  recordQuery.keyword = ''
  recordQuery.alertType = undefined
  recordQuery.handleStatus = undefined
  recordQuery.deviceId = undefined
  recordDateRange.value = []
  recordPageNum.value = 1
  fetchRecords()
}
const changeRecordPageSize = () => {
  recordPageNum.value = 1
  fetchRecords()
}
const changeRecordPage = () => fetchRecords()
const onRecordSelectionChange = (rows: AlertRecord[]) => {
  selectedRecords.value = rows
}

const doHandle = async (ids: number[], status: number) => {
  const payload: AlertHandleData = { ids, handleStatus: status }
  const count = await alertRecordApi.handle(payload)
  ElMessage.success(`${status === 1 ? '已标记处理' : '已忽略'} ${count || ids.length} 条告警`)
  fetchRecords()
}
const batchHandle = (status: number) => {
  const ids = selectedRecords.value.map(r => r.id)
  if (!ids.length) return
  doHandle(ids, status)
}
const handleOne = (row: AlertRecord, status: number) => {
  doHandle([row.id], status)
}
const removeRecord = async (id: number) => {
  await alertRecordApi.remove(id)
  ElMessage.success('删除成功')
  if (recordList.value.length === 1 && recordPageNum.value > 1) {
    recordPageNum.value -= 1
  }
  fetchRecords()
}

onMounted(async () => {
  await loadDevices()
  fetchRecords()
})

// ---------- 删除 ----------
const deleteVisible = ref(false)
const deletingId = ref<number | null>(null)
const openDelete = (row: AlertRecord) => {
  deletingId.value = row.id
  deleteVisible.value = true
}
const handleDelete = () => {
  if (deletingId.value != null) removeRecord(deletingId.value)
}
</script>
