<template>
  <div class="flex h-full min-h-0 flex-col gap-4">
    <section
      class="rounded-xl border border-[#eef2f7] bg-white px-[18px] py-4 shadow-[0_2px_10px_rgba(15,23,42,0.04)]"
    >
      <el-form
        :inline="true"
        :model="query"
        class="flex flex-wrap items-center gap-x-4 gap-y-3 [&_.el-form-item]:m-0!"
        @submit.prevent="handleSearch"
      >
        <el-form-item label="账号">
          <el-input
            v-model="query.username"
            placeholder="请输入账号"
            clearable
            class="w-[150px]!"
            @keyup.enter="handleSearch"
          />
        </el-form-item>
        <el-form-item label="IP">
          <el-input
            v-model="query.ip"
            placeholder="请输入 IP"
            clearable
            class="w-[160px]!"
            @keyup.enter="handleSearch"
          />
        </el-form-item>
        <el-form-item label="事件类型">
          <el-select v-model="query.eventType" placeholder="全部" clearable class="w-[130px]!">
            <el-option
              v-for="item in eventOptions"
              :key="item.value"
              :label="item.label"
              :value="item.value"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="结果">
          <el-select v-model="query.status" placeholder="全部" clearable class="w-[110px]!">
            <el-option label="成功" :value="1" />
            <el-option label="失败" :value="0" />
          </el-select>
        </el-form-item>
        <el-form-item label="时间范围">
          <el-date-picker
            v-model="dateRange"
            type="datetimerange"
            range-separator="至"
            start-placeholder="开始时间"
            end-placeholder="结束时间"
            value-format="YYYY-MM-DD HH:mm:ss"
            class="w-[360px]!"
          />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" :icon="Search" @click="handleSearch">查询</el-button>
          <el-button :icon="Refresh" @click="handleReset">重置</el-button>
        </el-form-item>
      </el-form>
    </section>

    <section
      class="flex min-h-0 flex-1 flex-col rounded-xl border border-[#eef2f7] bg-white px-[18px] py-4 shadow-[0_2px_10px_rgba(15,23,42,0.04)]"
    >
      <div class="min-h-0 flex-1">
        <el-table v-loading="loading" :data="list" height="100%" stripe empty-text="暂无登录日志">
          <el-table-column label="时间" width="180">
            <template #default="{ row }">
              <span class="text-[#334155] tabular-nums">{{ formatTime(row.loginTime) }}</span>
            </template>
          </el-table-column>
          <el-table-column prop="username" label="账号" width="140" show-overflow-tooltip />
          <el-table-column label="事件类型" width="120">
            <template #default="{ row }">
              <el-tag :type="eventTagType(row.eventType)" effect="light">
                {{ eventLabel(row.eventType) }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column label="结果" width="100">
            <template #default="{ row }">
              <el-tag :type="statusTagType(row.status)" effect="light">
                {{ statusLabel(row.status) }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="ip" label="IP 地址" width="150" show-overflow-tooltip />
          <el-table-column prop="msg" label="提示信息" min-width="180" show-overflow-tooltip>
            <template #default="{ row }">{{ row.msg || '-' }}</template>
          </el-table-column>
          <el-table-column
            prop="userAgent"
            label="User-Agent"
            min-width="260"
            show-overflow-tooltip
          >
            <template #default="{ row }">{{ row.userAgent || '-' }}</template>
          </el-table-column>
        </el-table>
      </div>

      <div class="mt-4 flex shrink-0 justify-end">
        <el-pagination
          v-model:current-page="pageNum"
          v-model:page-size="pageSize"
          :total="total"
          :page-sizes="[10, 20, 50, 100]"
          layout="total, sizes, prev, pager, next, jumper"
          background
          @size-change="handleSizeChange"
          @current-change="handlePageChange"
        />
      </div>
    </section>
  </div>
</template>

<script setup lang="ts">
import { Refresh, Search } from '@element-plus/icons-vue'
import dayjs from '@/utils/dayjs'
import { loginLogApi, type LoginLog, type LoginLogQuery } from '@/api'

type TagType = 'primary' | 'success' | 'info' | 'warning' | 'danger'

interface EventMeta {
  label: string
  type: TagType
}

const eventOptions = [
  { label: '登录', value: 1 },
  { label: '登出', value: 2 },
  { label: '被顶下线', value: 3 }
]

const eventMap: Record<number, EventMeta> = {
  1: { label: '登录', type: 'primary' },
  2: { label: '登出', type: 'info' },
  3: { label: '被顶下线', type: 'warning' }
}

const query = reactive<{
  username: string
  ip: string
  eventType?: number
  status?: number
}>({
  username: '',
  ip: '',
  eventType: undefined,
  status: undefined
})

const dateRange = ref<[string, string] | null>(null)
const pageNum = ref(1)
const pageSize = ref(10)
const total = ref(0)
const list = ref<LoginLog[]>([])
const loading = ref(false)

function formatTime(value?: string) {
  return value ? dayjs(value).format('YYYY-MM-DD HH:mm:ss') : '-'
}

function eventLabel(type?: number) {
  return (type != null && eventMap[type]?.label) || '-'
}

function eventTagType(type?: number): TagType {
  return (type != null && eventMap[type]?.type) || 'info'
}

function statusLabel(status?: number) {
  if (status === 1) return '成功'
  if (status === 0) return '失败'
  return '-'
}

function statusTagType(status?: number): TagType {
  if (status === 1) return 'success'
  if (status === 0) return 'danger'
  return 'info'
}

async function fetchList() {
  loading.value = true
  try {
    const params: LoginLogQuery = {
      username: query.username.trim() || undefined,
      ip: query.ip.trim() || undefined,
      eventType: query.eventType ?? undefined,
      status: query.status ?? undefined,
      startTime: dateRange.value?.[0],
      endTime: dateRange.value?.[1],
      pageNum: pageNum.value,
      pageSize: pageSize.value
    }
    const res = await loginLogApi.list(params)
    list.value = res.records || []
    total.value = res.total || 0
  } catch {
    list.value = []
    total.value = 0
  } finally {
    loading.value = false
  }
}

function handleSearch() {
  pageNum.value = 1
  fetchList()
}

function handleReset() {
  query.username = ''
  query.ip = ''
  query.eventType = undefined
  query.status = undefined
  dateRange.value = null
  pageNum.value = 1
  fetchList()
}

function handleSizeChange(size: number) {
  pageSize.value = size
  pageNum.value = 1
  fetchList()
}

function handlePageChange(page: number) {
  pageNum.value = page
  fetchList()
}

onMounted(fetchList)
</script>
