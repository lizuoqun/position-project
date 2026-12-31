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
        <el-form-item label="账号">
          <el-input
            v-model="query.username"
            placeholder="请输入账号"
            clearable
            class="w-[150px]!"
            @keyup.enter="search"
          />
        </el-form-item>
        <el-form-item label="IP">
          <el-input
            v-model="query.ip"
            placeholder="请输入 IP"
            clearable
            class="w-[160px]!"
            @keyup.enter="search"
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
          <el-button type="primary" @click="search()">查询</el-button>
          <el-button @click="reset()">重置</el-button>
        </el-form-item>
      </el-form>
    </section>

    <section
      class="flex min-h-0 flex-1 flex-col rounded-xl border border-[#eef2f7] bg-white px-[18px] py-4 shadow-[0_2px_10px_rgba(15,23,42,0.04)]"
    >
      <div class="min-h-0 flex-1">
        <el-table v-loading="loading" :data="list" height="100%" stripe empty-text="暂无登录日志">
          <el-table-column
            type="index"
            :index="rowIndex(pageNum, pageSize)"
            label="序号"
            width="70"
            align="center"
          />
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
          <el-table-column label="接口耗时" width="110" align="right">
            <template #default="{ row }">
              <span class="text-[#334155] tabular-nums">{{ formatCost(row.costMs) }}</span>
            </template>
          </el-table-column>
          <el-table-column prop="ip" label="IP 地址" width="150" show-overflow-tooltip />
          <el-table-column prop="msg" label="提示信息" width="180" show-overflow-tooltip />
          <el-table-column
            prop="userAgent"
            label="User-Agent"
            min-width="260"
            show-overflow-tooltip
          />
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
  </div>
</template>

<script setup lang="ts">
import { useLoginLogStore } from '@/stores/loginLog'
import { rowIndex } from '@/utils/table'

const store = useLoginLogStore()

const { query, dateRange, pageNum, pageSize, total, list, loading } = storeToRefs(store)
const {
  eventOptions,
  formatTime,
  formatCost,
  eventLabel,
  eventTagType,
  statusLabel,
  statusTagType,
  search,
  reset,
  changePageSize,
  changePage
} = store

onMounted(store.fetchList)
</script>
