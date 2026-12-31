<template>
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
          <el-select v-model="ruleQuery.alertType" placeholder="全部" clearable class="w-[130px]!">
            <el-option
              v-for="item in ALERT_TYPES"
              :key="item.value"
              :label="item.label"
              :value="item.value"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="ruleQuery.status" placeholder="全部" clearable class="w-[120px]!">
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
          <el-table-column prop="ruleName" label="规则名称" min-width="150" show-overflow-tooltip />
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
                @change="
                  (val: boolean | string | number) => changeRuleStatus(row as AlertRule, val)
                "
              />
            </template>
          </el-table-column>
          <el-table-column label="操作" width="130" fixed="right" align="center">
            <template #default="{ row }">
              <el-button link type="primary" @click="openRuleDialog(row as AlertRule)"
                >编辑</el-button
              >
              <el-button link type="danger" @click="openDelete(row as AlertRule)">删除</el-button>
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

    <!-- 告警规则表单 -->
    <AlertRuleDialog
      v-model="ruleDialogVisible"
      :rule="editingRule"
      :device-options="deviceOptions"
      :user-options="userOptions"
      @success="fetchRules"
    />

    <!-- 删除确认 -->
    <ConfirmDialog
      v-model="deleteVisible"
      title="确认删除该规则？"
      desc="删除后已关联的设备将不再触发该规则的告警"
      type="danger"
      @confirm="handleDelete"
    />
  </div>
</template>

<script setup lang="ts">
import { ElMessage } from 'element-plus'
import { alertRuleApi, deviceApi, userApi } from '@/api'
import { useUserStore } from '@/stores/user'
import type { AlertRule, AlertRuleQuery, Device, SysUser } from '@/types'
import { rowIndex } from '@/utils/table'
import {
  ALERT_TYPES,
  alertTypeLabel,
  alertTypeTag,
  deviceIdCount,
  noticeWayLabel
} from '../alertMeta'
import AlertRuleDialog from './AlertRuleDialog.vue'
import ConfirmDialog from '@/components/ConfirmDialog.vue'

const userStore = useUserStore()
const isAdmin = computed(() => userStore.isAdmin)

const userOptions = ref<{ id: number; label: string }[]>([])
const deviceOptions = ref<{ id: number; label: string }[]>([])

const loadOptions = async () => {
  // 普通用户无用户列表权限，跳过后端会按当前登录用户强制归属
  const userPromise: Promise<{ records?: SysUser[] }> = isAdmin.value
    ? userApi.page({ pageNum: 1, pageSize: 100 })
    : Promise.resolve({ records: [] })
  try {
    const [users, devices] = await Promise.all([
      userPromise,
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
  } catch {
    userOptions.value = []
    deviceOptions.value = []
  }
}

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
const editingRule = ref<AlertRule | null>(null)
const openRuleDialog = (row?: AlertRule) => {
  editingRule.value = row ?? null
  ruleDialogVisible.value = true
}

onMounted(async () => {
  await loadOptions()
  fetchRules()
})

// ---------- 删除 ----------
const deleteVisible = ref(false)
const deletingId = ref<number | null>(null)
const openDelete = (row: AlertRule) => {
  deletingId.value = row.id
  deleteVisible.value = true
}
const handleDelete = () => {
  if (deletingId.value != null) removeRule(deletingId.value)
}
</script>
