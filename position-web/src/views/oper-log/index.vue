<template>
  <div class="flex h-full min-h-0 flex-col gap-4">
    <section
      class="rounded-xl border border-[#eef2f7] bg-white px-[18px] py-4 shadow-[0_2px_10px_rgba(15,23,42,0.04)]"
    >
      <el-form
        :inline="true"
        :model="query"
        class="flex flex-wrap items-center gap-x-4 gap-y-3 [&_.el-form-item]:m-0!"
        @submit.prevent="search"
      >
        <el-form-item label="操作人">
          <el-input
            v-model="query.username"
            placeholder="请输入账号"
            clearable
            class="w-[150px]!"
            @keyup.enter="search"
          />
        </el-form-item>
        <el-form-item label="模块">
          <el-input
            v-model="query.module"
            placeholder="请输入模块"
            clearable
            class="w-[150px]!"
            @keyup.enter="search"
          />
        </el-form-item>
        <el-form-item label="操作类型">
          <el-input
            v-model="query.type"
            placeholder="如：新增/修改"
            clearable
            class="w-[150px]!"
            @keyup.enter="search"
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
          <el-button type="primary" @click="search()">查询</el-button>
          <el-button @click="reset()">重置</el-button>
        </el-form-item>
      </el-form>
    </section>

    <section
      class="flex min-h-0 flex-1 flex-col rounded-xl border border-[#eef2f7] bg-white px-[18px] py-4 shadow-[0_2px_10px_rgba(15,23,42,0.04)]"
    >
      <div class="min-h-0 flex-1">
        <el-table v-loading="loading" :data="list" height="100%" stripe empty-text="暂无操作日志">
          <el-table-column
            type="index"
            :index="rowIndex(pageNum, pageSize)"
            label="序号"
            width="70"
            align="center"
            fixed="left"
          />
          <el-table-column label="时间" width="180" align="center" fixed="left">
            <template #default="{ row }">
              <span class="text-[#334155] tabular-nums">{{ formatTime(row.operTime) }}</span>
            </template>
          </el-table-column>
          <el-table-column prop="username" label="操作人" width="120" show-overflow-tooltip />
          <el-table-column prop="module" label="模块" width="120" show-overflow-tooltip />
          <el-table-column label="类型" width="100">
            <template #default="{ row }">
              <el-tag v-if="row.type" type="info" effect="plain">{{ row.type }}</el-tag>
              <span v-else>-</span>
            </template>
          </el-table-column>
          <el-table-column prop="description" label="描述" min-width="180" show-overflow-tooltip />
          <el-table-column prop="method" label="请求方法"  min-width="220" show-overflow-tooltip />
          <el-table-column
            prop="requestUrl"
            label="请求地址"
            min-width="220"
            show-overflow-tooltip
          />
          <el-table-column prop="ip" label="IP" width="100" show-overflow-tooltip />
          <el-table-column label="耗时" width="100" align="right">
            <template #default="{ row }">
              <span class="text-[#334155] tabular-nums">{{
                row.costMs != null ? `${row.costMs} ms` : '-'
              }}</span>
            </template>
          </el-table-column>
          <el-table-column label="结果" align="center" width="90">
            <template #default="{ row }">
              <el-tag :type="statusTagType(row.status)" effect="light">
                {{ statusLabel(row.status) }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column label="操作" width="90" align="center" fixed="right">
            <template #default="{ row }">
              <el-button link type="primary" @click="openDetail(row as OperLog)">详情</el-button>
            </template>
          </el-table-column>
        </el-table>
      </div>

      <div class="mt-4 flex shrink-0 justify-end">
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

    <DetailDialog v-model="detailVisible" :row="currentRow" />
  </div>
</template>

<script setup lang="ts">
import type { OperLog } from '@/api'
import { useOperLogStore } from '@/stores/operLog'
import { rowIndex } from '@/utils/table'
import DetailDialog from './components/DetailDialog.vue'

const store = useOperLogStore()

const { query, dateRange, pageNum, pageSize, total, list, loading } = storeToRefs(store)
const { search, reset, changePageSize, changePage, statusTagType, statusLabel, formatTime } = store

const detailVisible = ref(false)
const currentRow = ref<OperLog | null>(null)

const openDetail = (row: OperLog) => {
  currentRow.value = row
  detailVisible.value = true
}

onMounted(store.fetchList)
</script>
