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
        <el-form-item label="设备编号">
          <el-input
            v-model="query.keyword"
            placeholder="请输入设备编号"
            clearable
            class="w-[180px]!"
            @keyup.enter="search"
          />
        </el-form-item>
        <el-form-item label="上报时间">
          <el-date-picker
            v-model="dateRange"
            type="datetimerange"
            range-separator="至"
            start-placeholder="开始时间"
            end-placeholder="结束时间"
            value-format="YYYY-MM-DD HH:mm:ss"
            class="w-[340px]!"
          />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="search">查询</el-button>
          <el-button @click="reset">重置</el-button>
          <el-button :loading="loading" @click="load">刷新</el-button>
        </el-form-item>
      </el-form>
    </section>

    <!-- 表格 -->
    <section
      class="flex min-h-0 flex-1 flex-col overflow-hidden rounded-xl border border-[#eef2f7] bg-white shadow-[0_2px_10px_rgba(15,23,42,0.04)]"
    >
      <div class="min-h-0 flex-1 px-[18px] pb-1 pt-3">
        <el-table v-loading="loading" :data="list" height="100%" stripe empty-text="暂无上报点位">
          <el-table-column
            type="index"
            :index="rowIndex(pageNum, pageSize)"
            label="序号"
            width="70"
            align="center"
            fixed="left"
          />
          <el-table-column label="设备" min-width="160" fixed="left" show-overflow-tooltip>
            <template #default="{ row }">
              <div class="leading-tight">
                <div class="font-medium text-[#0f172a]">{{ row.deviceNo }}</div>
                <div class="mt-0.5 text-xs text-[#94a3b8]">{{ row.deviceName || '-' }}</div>
              </div>
            </template>
          </el-table-column>
          <el-table-column label="经度" width="130" align="right">
            <template #default="{ row }">
              <span class="text-[#334155] tabular-nums">{{ formatCoordinate(row.lng) }}</span>
            </template>
          </el-table-column>
          <el-table-column label="纬度" width="130" align="right">
            <template #default="{ row }">
              <span class="text-[#334155] tabular-nums">{{ formatCoordinate(row.lat) }}</span>
            </template>
          </el-table-column>
          <el-table-column label="速度" width="115" align="right">
            <template #default="{ row }">
              <span class="text-[#334155] tabular-nums">
                {{ row.speed != null ? `${Number(row.speed).toFixed(1)} km/h` : '-' }}
              </span>
            </template>
          </el-table-column>
          <el-table-column label="方向" width="90" align="center">
            <template #default="{ row }">
              <span class="text-[#334155] tabular-nums">
                {{ row.direction != null ? `${row.direction}°` : '-' }}
              </span>
            </template>
          </el-table-column>
          <el-table-column label="海拔" width="110" align="right">
            <template #default="{ row }">
              <span class="text-[#334155] tabular-nums">
                {{ row.altitude != null ? `${Number(row.altitude).toFixed(1)} m` : '-' }}
              </span>
            </template>
          </el-table-column>
          <el-table-column label="定位精度" width="120" align="right">
            <template #default="{ row }">
              <span class="text-[#334155] tabular-nums">
                {{ row.accuracy != null ? `±${Number(row.accuracy).toFixed(1)} m` : '-' }}
              </span>
            </template>
          </el-table-column>
          <el-table-column label="电量" width="85" align="center">
            <template #default="{ row }">
              <span
                v-if="row.battery != null"
                class="font-medium tabular-nums"
                :style="{ color: batteryColor(row.battery) }"
              >
                {{ row.battery }}%
              </span>
              <span v-else class="text-[#cbd5e1]">-</span>
            </template>
          </el-table-column>
          <el-table-column prop="reportTime" label="上报时间" width="170" align="center" />
        </el-table>
      </div>

      <div class="flex shrink-0 justify-end px-[18px] pb-3.5 pt-2">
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
import { deviceReportApi } from '@/api'
import type { DeviceReportPoint, DeviceReportQuery } from '@/types'
import { rowIndex } from '@/utils/table'
import { batteryColor } from '@/views/report/reportMeta'

const query = reactive({
  keyword: ''
})
const dateRange = ref<[string, string] | null>(null)
const list = ref<DeviceReportPoint[]>([])
const loading = ref(false)
const pageNum = ref(1)
const pageSize = ref(20)
const total = ref(0)

const load = async () => {
  loading.value = true
  try {
    const params: DeviceReportQuery = {
      keyword: query.keyword.trim() || undefined,
      startTime: dateRange.value?.[0],
      endTime: dateRange.value?.[1],
      pageNum: pageNum.value,
      pageSize: pageSize.value
    }
    const res = await deviceReportApi.pagePoints(params)
    list.value = res.records || []
    total.value = res.total || 0
  } catch {
    // 错误提示由请求拦截器处理
    list.value = []
    total.value = 0
  } finally {
    loading.value = false
  }
}

const search = () => {
  pageNum.value = 1
  load()
}

const reset = () => {
  query.keyword = ''
  dateRange.value = null
  search()
}

const changePageSize = () => {
  pageNum.value = 1
  load()
}

const changePage = () => {
  load()
}

const formatCoordinate = (value?: number) => {
  if (value == null) return '-'
  const number = Number(value)
  return Number.isFinite(number) ? number.toFixed(6) : '-'
}

onMounted(load)
</script>
