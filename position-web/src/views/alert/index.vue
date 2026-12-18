<template>
  <div class="flex h-full min-h-0 flex-col gap-4">
    <el-tabs v-model="activeTab" class="flex min-h-0 flex-1 flex-col alert-tabs">
      <!-- ==================== 告警记录 ==================== -->
      <el-tab-pane label="告警记录" name="record" class="h-full">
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
                  <el-option
                    v-for="d in deviceOptions"
                    :key="d.id"
                    :label="d.label"
                    :value="d.id"
                  />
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
                <el-button
                  type="success"
                  :disabled="!selectedRecords.length"
                  @click="batchHandle(1)"
                  >标记已处理</el-button
                >
                <el-button :disabled="!selectedRecords.length" @click="batchHandle(2)"
                  >忽略</el-button
                >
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
                <el-table-column
                  prop="deviceName"
                  label="设备"
                  min-width="140"
                  show-overflow-tooltip
                >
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
                    <el-button
                      v-else
                      link
                      @click="handleOne(row, row.handleStatus === 1 ? 2 : 1)"
                      >{{ row.handleStatus === 1 ? '改为忽略' : '改为已处理' }}</el-button
                    >
                    <el-popconfirm
                      title="确认删除该告警？"
                      width="150"
                      @confirm="removeRecord(row.id)"
                    >
                      <template #reference>
                        <el-button link type="danger">删除</el-button>
                      </template>
                    </el-popconfirm>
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
        </div>
      </el-tab-pane>

      <!-- ==================== 告警规则 ==================== -->
      <el-tab-pane label="告警规则" name="rule" class="h-full">
        <div class="flex h-full min-h-0 flex-col gap-4">
          <!-- 搜索栏 -->
          <section
            class="rounded-xl border border-[#eef2f7] bg-white px-[18px] py-4 shadow-[0_2px_10px_rgba(15,23,42,0.04)]"
          >
            <el-form
              :inline="true"
              :model="ruleQuery"
              class="flex flex-wrap items-center gap-x-4 gap-y-3 [&_.el-form-item]:m-0!"
              @submit.prevent="searchRules"
            >
              <el-form-item label="规则名称">
                <el-input
                  v-model="ruleQuery.keyword"
                  placeholder="请输入规则名称"
                  clearable
                  class="w-[170px]!"
                  @keyup.enter="searchRules"
                />
              </el-form-item>
              <el-form-item label="告警类型">
                <el-select
                  v-model="ruleQuery.alertType"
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
              <el-form-item label="状态">
                <el-select
                  v-model="ruleQuery.status"
                  placeholder="全部"
                  clearable
                  class="w-[120px]!"
                >
                  <el-option label="启用" :value="1" />
                  <el-option label="停用" :value="0" />
                </el-select>
              </el-form-item>
              <el-form-item>
                <el-button type="primary" @click="searchRules()">查询</el-button>
                <el-button @click="resetRules()">重置</el-button>
                <el-button type="primary" @click="openRuleDialog()">新增规则</el-button>
              </el-form-item>
            </el-form>
          </section>

          <!-- 表格 -->
          <section
            class="flex min-h-0 flex-1 flex-col overflow-hidden rounded-xl border border-[#eef2f7] bg-white shadow-[0_2px_10px_rgba(15,23,42,0.04)]"
          >
            <div class="min-h-0 flex-1 px-[18px] py-3">
              <el-table
                v-loading="ruleLoading"
                :data="ruleList"
                height="100%"
                stripe
                empty-text="暂无告警规则"
              >
                <el-table-column
                  type="index"
                  :index="rowIndex(rulePageNum, rulePageSize)"
                  label="序号"
                  width="70"
                  align="center"
                />
                <el-table-column prop="id" label="ID" width="70" align="center" />
                <el-table-column
                  prop="ruleName"
                  label="规则名称"
                  min-width="150"
                  show-overflow-tooltip
                />
                <el-table-column prop="alertType" label="告警类型" width="110" align="center">
                  <template #default="{ row }">
                    <el-tag :type="alertTypeTag(row.alertType)" effect="light">
                      {{ alertTypeLabel(row.alertType) }}
                    </el-tag>
                  </template>
                </el-table-column>
                <el-table-column prop="threshold" label="阈值" width="90" align="center" />
                <el-table-column prop="deviceScope" label="设备范围" width="110" align="center">
                  <template #default="{ row }">
                    <span class="text-[#475569]">{{
                      row.deviceScope === 1 ? '全部设备' : `指定 ${deviceIdCount(row.deviceIds)} 台`
                    }}</span>
                  </template>
                </el-table-column>
                <el-table-column prop="noticeWay" label="通知方式" min-width="140">
                  <template #default="{ row }">
                    <span class="text-[#475569]">{{ noticeWayLabel(row.noticeWay) }}</span>
                  </template>
                </el-table-column>
                <el-table-column prop="userName" label="所属用户" width="110" />
                <el-table-column label="状态" width="90" align="center">
                  <template #default="{ row }">
                    <el-switch
                      :model-value="row.status === 1"
                      :loading="ruleStatusLoadingId === row.id"
                      @change="(val: boolean | string | number) => changeRuleStatus(row, val)"
                    />
                  </template>
                </el-table-column>
                <el-table-column label="操作" width="130" fixed="right" align="center">
                  <template #default="{ row }">
                    <el-button link type="primary" @click="openRuleDialog(row)">编辑</el-button>
                    <el-popconfirm
                      title="确认删除该规则？"
                      width="150"
                      @confirm="removeRule(row.id)"
                    >
                      <template #reference>
                        <el-button link type="danger">删除</el-button>
                      </template>
                    </el-popconfirm>
                  </template>
                </el-table-column>
              </el-table>
            </div>
            <div class="flex shrink-0 justify-end px-[18px] pb-3.5">
              <el-pagination
                v-model:current-page="rulePageNum"
                v-model:page-size="rulePageSize"
                :total="ruleTotal"
                :page-sizes="[20, 50, 100]"
                layout="total, sizes, prev, pager, next, jumper"
                background
                @size-change="changeRulePageSize"
                @current-change="changeRulePage"
              />
            </div>
          </section>
        </div>
      </el-tab-pane>
    </el-tabs>

    <!-- 告警规则表单 -->
    <el-dialog
      v-model="ruleDialogVisible"
      :title="ruleFormMode === 'create' ? '新增告警规则' : '编辑告警规则'"
      width="560px"
      destroy-on-close
    >
      <el-form ref="ruleFormRef" :model="ruleForm" :rules="ruleRules" label-width="100px">
        <el-form-item label="规则名称" prop="ruleName">
          <el-input v-model="ruleForm.ruleName" placeholder="请输入规则名称" maxlength="128" />
        </el-form-item>
        <el-form-item label="所属用户" prop="userId">
          <el-select
            v-model="ruleForm.userId"
            placeholder="请选择所属用户"
            filterable
            class="w-full!"
          >
            <el-option
              v-for="user in userOptions"
              :key="user.id"
              :label="user.label"
              :value="user.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="告警类型" prop="alertType">
          <el-select v-model="ruleForm.alertType" class="w-full!">
            <el-option
              v-for="item in ALERT_TYPES"
              :key="item.value"
              :label="item.label"
              :value="item.value"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="阈值">
          <el-input-number
            v-model="ruleForm.threshold"
            :min="0"
            :precision="2"
            :step="1"
            class="w-full!"
            controls-position="right"
          />
          <span class="ml-3 text-[#94a3b8]">超速 km/h 或低电量 %，可留空</span>
        </el-form-item>
        <el-form-item label="设备范围" prop="deviceScope">
          <el-radio-group v-model="ruleForm.deviceScope">
            <el-radio-button :value="1">全部设备</el-radio-button>
            <el-radio-button :value="2">指定设备</el-radio-button>
          </el-radio-group>
        </el-form-item>
        <el-form-item v-if="ruleForm.deviceScope === 2" label="指定设备" prop="deviceIds">
          <el-select
            v-model="selectedDeviceIds"
            multiple
            filterable
            collapse-tags
            collapse-tags-tooltip
            placeholder="请选择设备"
            class="w-full!"
          >
            <el-option v-for="d in deviceOptions" :key="d.id" :label="d.label" :value="d.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="通知方式">
          <el-select
            v-model="selectedNoticeWays"
            multiple
            collapse-tags
            collapse-tags-tooltip
            placeholder="可留空"
            class="w-full!"
          >
            <el-option label="站内信" value="station" />
            <el-option label="短信" value="sms" />
            <el-option label="邮件" value="email" />
          </el-select>
        </el-form-item>
        <el-form-item label="状态">
          <el-switch v-model="ruleForm.status" :active-value="1" :inactive-value="0" />
          <span class="ml-3 text-[#94a3b8]">停用后该规则不生效</span>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="ruleDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="ruleSubmitting" @click="submitRule">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ElMessage } from 'element-plus'
import type { FormInstance } from 'element-plus'
import { alertRecordApi, alertRuleApi, deviceApi, userApi } from '@/api'
import type {
  AlertHandleData,
  AlertRecord,
  AlertRecordQuery,
  AlertRule,
  AlertRuleQuery,
  AlertRuleSaveData,
  Device,
  SysUser
} from '@/types'
import { rowIndex } from '@/utils/table'

const ALERT_TYPES = [
  { value: 1, label: '设备离线' },
  { value: 2, label: '超速' },
  { value: 3, label: '越界' },
  { value: 4, label: '静止超时' },
  { value: 5, label: '低电量' }
]
const HANDLE_STATUSES = [
  { value: 0, label: '未处理' },
  { value: 1, label: '已处理' },
  { value: 2, label: '已忽略' }
]
const NOTICE_WAY_LABELS: Record<string, string> = {
  station: '站内信',
  sms: '短信',
  email: '邮件'
}

const activeTab = ref('record')
const userOptions = ref<{ id: number; label: string }[]>([])
const deviceOptions = ref<{ id: number; label: string }[]>([])

const loadOptions = async () => {
  const [users, devices] = await Promise.all([
    userApi.page({ pageNum: 1, pageSize: 100 }),
    deviceApi.page({ pageNum: 1, pageSize: 100 })
  ])
  userOptions.value = (users.records || []).map((u: SysUser) => ({
    id: u.id,
    label: u.nickname ? `${u.nickname}（${u.username}）` : u.username
  }))
  deviceOptions.value = (devices.records || []).map((d: Device) => ({
    id: d.id,
    label: d.deviceName ? `${d.deviceName}（${d.deviceNo}）` : d.deviceNo
  }))
}

// ==================== 告警记录 ====================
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

// ==================== 告警规则 ====================
const ruleQuery = reactive<AlertRuleQuery>({
  keyword: '',
  alertType: undefined,
  status: undefined
})
const ruleList = ref<AlertRule[]>([])
const ruleLoading = ref(false)
const rulePageNum = ref(1)
const rulePageSize = ref(20)
const ruleTotal = ref(0)
const ruleStatusLoadingId = ref<number | null>(null)

const fetchRules = async () => {
  ruleLoading.value = true
  try {
    const res = await alertRuleApi.page({
      ...ruleQuery,
      pageNum: rulePageNum.value,
      pageSize: rulePageSize.value
    })
    ruleList.value = res.records || []
    ruleTotal.value = res.total || 0
  } finally {
    ruleLoading.value = false
  }
}
const searchRules = () => {
  rulePageNum.value = 1
  fetchRules()
}
const resetRules = () => {
  ruleQuery.keyword = ''
  ruleQuery.alertType = undefined
  ruleQuery.status = undefined
  rulePageNum.value = 1
  fetchRules()
}
const changeRulePageSize = () => {
  rulePageNum.value = 1
  fetchRules()
}
const changeRulePage = () => fetchRules()

const changeRuleStatus = async (row: AlertRule, val: boolean | string | number) => {
  const status = val ? 1 : 0
  ruleStatusLoadingId.value = row.id
  try {
    await alertRuleApi.changeStatus(row.id, status)
    ElMessage.success(status === 1 ? '已启用' : '已停用')
    row.status = status
  } finally {
    ruleStatusLoadingId.value = null
  }
}
const removeRule = async (id: number) => {
  await alertRuleApi.remove(id)
  ElMessage.success('删除成功')
  if (ruleList.value.length === 1 && rulePageNum.value > 1) {
    rulePageNum.value -= 1
  }
  fetchRules()
}

// ---------- 规则表单 ----------
const ruleDialogVisible = ref(false)
const ruleFormMode = ref<'create' | 'edit'>('create')
const ruleSubmitting = ref(false)
const ruleFormRef = ref<FormInstance>()
const ruleForm = reactive<AlertRuleSaveData>({
  userId: 0,
  ruleName: '',
  alertType: 1,
  threshold: undefined,
  deviceScope: 1,
  deviceIds: undefined,
  noticeWay: undefined,
  status: 1
})
const selectedDeviceIds = ref<number[]>([])
const selectedNoticeWays = ref<string[]>([])

const ruleRules = {
  ruleName: [{ required: true, message: '请输入规则名称', trigger: 'blur' }],
  userId: [{ required: true, message: '请选择所属用户', trigger: 'change' }],
  alertType: [{ required: true, message: '请选择告警类型', trigger: 'change' }],
  deviceScope: [{ required: true, message: '请选择设备范围', trigger: 'change' }],
  deviceIds: [
    {
      validator: (_rule: unknown, _value: unknown, callback: (e?: Error) => void) => {
        if (ruleForm.deviceScope === 2 && !selectedDeviceIds.value.length) {
          callback(new Error('请至少选择一台设备'))
        } else {
          callback()
        }
      },
      trigger: 'change'
    }
  ]
}

const openRuleDialog = (row?: AlertRule) => {
  ruleFormMode.value = row ? 'edit' : 'create'
  ruleForm.id = row?.id
  ruleForm.userId = row?.userId ?? userOptions.value[0]?.id ?? 0
  ruleForm.ruleName = row?.ruleName ?? ''
  ruleForm.alertType = row?.alertType ?? 1
  ruleForm.threshold = row?.threshold ?? undefined
  ruleForm.deviceScope = row?.deviceScope ?? 1
  ruleForm.noticeWay = row?.noticeWay ?? undefined
  ruleForm.status = row?.status ?? 1

  selectedDeviceIds.value = []
  if (row?.deviceScope === 2 && row.deviceIds) {
    try {
      const parsed = JSON.parse(row.deviceIds)
      if (Array.isArray(parsed))
        selectedDeviceIds.value = parsed.map(v => Number(v)).filter(Boolean)
    } catch {
      selectedDeviceIds.value = []
    }
  }
  selectedNoticeWays.value = row?.noticeWay ? row.noticeWay.split(',').filter(Boolean) : []

  ruleFormRef.value?.clearValidate()
  ruleDialogVisible.value = true
}

const submitRule = async () => {
  try {
    await ruleFormRef.value?.validate()
  } catch {
    return
  }
  ruleSubmitting.value = true
  try {
    const payload: AlertRuleSaveData = {
      ruleName: ruleForm.ruleName.trim(),
      userId: ruleForm.userId,
      alertType: ruleForm.alertType,
      threshold: ruleForm.threshold != null ? Number(ruleForm.threshold) : undefined,
      deviceScope: ruleForm.deviceScope,
      deviceIds: ruleForm.deviceScope === 2 ? JSON.stringify(selectedDeviceIds.value) : undefined,
      noticeWay: selectedNoticeWays.value.length ? selectedNoticeWays.value.join(',') : undefined,
      status: ruleForm.status
    }
    if (ruleFormMode.value === 'create') {
      await alertRuleApi.create(payload)
      ElMessage.success('新增成功')
    } else {
      await alertRuleApi.update(ruleForm.id!, payload)
      ElMessage.success('修改成功')
    }
    ruleDialogVisible.value = false
    fetchRules()
  } finally {
    ruleSubmitting.value = false
  }
}

// ---------- 展示辅助 ----------
const alertTypeLabel = (type: number) => ALERT_TYPES.find(t => t.value === type)?.label ?? '-'
const alertTypeTag = (type: number) => {
  if (type === 1) return 'info'
  if (type === 2) return 'warning'
  if (type === 3) return 'danger'
  if (type === 4) return 'warning'
  return 'warning'
}
const handleStatusLabel = (status: number) =>
  HANDLE_STATUSES.find(s => s.value === status)?.label ?? '-'
const handleStatusTag = (status: number) => {
  if (status === 0) return 'danger'
  if (status === 1) return 'success'
  return 'info'
}
const deviceIdCount = (deviceIds?: string) => {
  if (!deviceIds) return 0
  try {
    const arr = JSON.parse(deviceIds)
    return Array.isArray(arr) ? arr.length : 0
  } catch {
    return 0
  }
}
const noticeWayLabel = (noticeWay?: string) => {
  if (!noticeWay) return '-'
  return noticeWay
    .split(',')
    .filter(Boolean)
    .map(w => NOTICE_WAY_LABELS[w] || w)
    .join('、')
}
const formatTime = (value?: string) => (value ? value.replace('T', ' ').slice(0, 19) : '-')

onMounted(() => {
  loadOptions().then(() => {
    fetchRecords()
    fetchRules()
  })
})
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
