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
        <el-form-item label="操作人">
          <el-input
            v-model="query.username"
            placeholder="请输入账号"
            clearable
            class="w-[150px]!"
            @keyup.enter="handleSearch"
          />
        </el-form-item>
        <el-form-item label="模块">
          <el-input
            v-model="query.module"
            placeholder="请输入模块"
            clearable
            class="w-[150px]!"
            @keyup.enter="handleSearch"
          />
        </el-form-item>
        <el-form-item label="操作类型">
          <el-input
            v-model="query.type"
            placeholder="如：新增/修改"
            clearable
            class="w-[150px]!"
            @keyup.enter="handleSearch"
          />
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
        <el-table v-loading="loading" :data="list" height="100%" stripe empty-text="暂无操作日志">
          <el-table-column label="时间" width="180">
            <template #default="{ row }">
              <span class="text-[#334155] tabular-nums">{{ formatTime(row.operTime) }}</span>
            </template>
          </el-table-column>
          <el-table-column prop="username" label="操作人" width="120" show-overflow-tooltip>
            <template #default="{ row }">{{ row.username || '-' }}</template>
          </el-table-column>
          <el-table-column prop="module" label="模块" width="120" show-overflow-tooltip>
            <template #default="{ row }">{{ row.module || '-' }}</template>
          </el-table-column>
          <el-table-column label="类型" width="100">
            <template #default="{ row }">
              <el-tag v-if="row.type" type="info" effect="plain">{{ row.type }}</el-tag>
              <span v-else>-</span>
            </template>
          </el-table-column>
          <el-table-column prop="description" label="描述" min-width="180" show-overflow-tooltip>
            <template #default="{ row }">{{ row.description || '-' }}</template>
          </el-table-column>
          <el-table-column prop="method" label="请求方法" width="110" show-overflow-tooltip>
            <template #default="{ row }">{{ row.method || '-' }}</template>
          </el-table-column>
          <el-table-column prop="requestUrl" label="请求地址" min-width="220" show-overflow-tooltip>
            <template #default="{ row }">{{ row.requestUrl || '-' }}</template>
          </el-table-column>
          <el-table-column prop="ip" label="IP" width="140" show-overflow-tooltip>
            <template #default="{ row }">{{ row.ip || '-' }}</template>
          </el-table-column>
          <el-table-column label="耗时" width="100" align="right">
            <template #default="{ row }">
              <span class="text-[#334155] tabular-nums">{{
                row.costMs != null ? `${row.costMs} ms` : '-'
              }}</span>
            </template>
          </el-table-column>
          <el-table-column label="结果" width="90">
            <template #default="{ row }">
              <el-tag :type="statusTagType(row.status)" effect="light">
                {{ statusLabel(row.status) }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column label="操作" width="90" fixed="right">
            <template #default="{ row }">
              <el-button link type="primary" @click="openDetail(row)">详情</el-button>
            </template>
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

    <el-drawer v-model="detailVisible" title="操作日志详情" size="560px">
      <template v-if="currentRow">
        <el-descriptions :column="1" border>
          <el-descriptions-item label="日志 ID">{{ currentRow.id }}</el-descriptions-item>
          <el-descriptions-item label="操作时间">
            {{ formatTime(currentRow.operTime) }}
          </el-descriptions-item>
          <el-descriptions-item label="操作人">
            {{ currentRow.username || '-' }}
            <span v-if="currentRow.userId != null" class="ml-2 text-xs text-[#94a3b8]">
              （用户 ID：{{ currentRow.userId }}）
            </span>
          </el-descriptions-item>
          <el-descriptions-item label="模块 / 类型">
            {{ currentRow.module || '-' }} / {{ currentRow.type || '-' }}
          </el-descriptions-item>
          <el-descriptions-item label="描述">
            {{ currentRow.description || '-' }}
          </el-descriptions-item>
          <el-descriptions-item label="请求方法">
            {{ currentRow.method || '-' }}
          </el-descriptions-item>
          <el-descriptions-item label="请求地址">
            <span class="break-all">{{ currentRow.requestUrl || '-' }}</span>
          </el-descriptions-item>
          <el-descriptions-item label="IP 地址">{{ currentRow.ip || '-' }}</el-descriptions-item>
          <el-descriptions-item label="User-Agent">
            <span class="break-all">{{ currentRow.userAgent || '-' }}</span>
          </el-descriptions-item>
          <el-descriptions-item label="结果 / 耗时">
            <el-tag :type="statusTagType(currentRow.status)" effect="light">
              {{ statusLabel(currentRow.status) }}
            </el-tag>
            <span class="ml-2 text-xs text-[#94a3b8]">
              {{ currentRow.costMs != null ? `${currentRow.costMs} ms` : '-' }}
            </span>
          </el-descriptions-item>
          <el-descriptions-item label="请求参数">
            <pre
              class="m-0 max-h-[220px] overflow-auto rounded-lg border border-[#eef2f7] bg-[#f8fafc] px-3 py-2.5 text-xs leading-[1.6] break-all whitespace-pre-wrap text-[#334155]"
              >{{ formatJson(currentRow.requestParam) }}</pre>
          </el-descriptions-item>
          <el-descriptions-item label="错误信息">
            <pre
              class="m-0 max-h-[220px] overflow-auto rounded-lg border border-[#fee2e2] bg-[#fef2f2] px-3 py-2.5 text-xs leading-[1.6] break-all whitespace-pre-wrap text-[#dc2626]"
              >{{ currentRow.errorMsg || '-' }}</pre>
          </el-descriptions-item>
        </el-descriptions>
      </template>
    </el-drawer>
  </div>
</template>

<script setup lang="ts">
import { Refresh, Search } from '@element-plus/icons-vue'
import dayjs from '@/utils/dayjs'
import { operLogApi, type OperLog, type OperLogQuery } from '@/api'

type TagType = 'primary' | 'success' | 'info' | 'warning' | 'danger'

const query = reactive<{
  username: string
  module: string
  type: string
  status?: number
}>({
  username: '',
  module: '',
  type: '',
  status: undefined
})

const dateRange = ref<[string, string] | null>(null)
const pageNum = ref(1)
const pageSize = ref(10)
const total = ref(0)
const list = ref<OperLog[]>([])
const loading = ref(false)

const detailVisible = ref(false)
const currentRow = ref<OperLog | null>(null)

function formatTime(value?: string) {
  return value ? dayjs(value).format('YYYY-MM-DD HH:mm:ss') : '-'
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

function formatJson(value?: string) {
  if (!value) return '-'
  try {
    return JSON.stringify(JSON.parse(value), null, 2)
  } catch {
    return value
  }
}

function openDetail(row: OperLog) {
  currentRow.value = row
  detailVisible.value = true
}

async function fetchList() {
  loading.value = true
  try {
    const params: OperLogQuery = {
      username: query.username.trim() || undefined,
      module: query.module.trim() || undefined,
      type: query.type.trim() || undefined,
      status: query.status ?? undefined,
      startTime: dateRange.value?.[0],
      endTime: dateRange.value?.[1],
      pageNum: pageNum.value,
      pageSize: pageSize.value
    }
    const res = await operLogApi.list(params)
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
  query.module = ''
  query.type = ''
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
