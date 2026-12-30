<template>
  <div class="flex h-full min-h-0 gap-4 max-[1200px]:flex-col">
    <!-- 左侧：模拟上报 -->
    <ReportSimulator @submitted="loadRecords" />

    <!-- 右侧：上报记录 -->
    <section
      class="flex min-h-0 min-w-0 flex-1 flex-col overflow-hidden rounded-xl border border-[#eef2f7] bg-white shadow-[0_2px_10px_rgba(15,23,42,0.04)]"
    >
      <div
        class="flex flex-wrap items-center gap-x-3 gap-y-2 border-b border-[#eef2f7] px-[18px] py-3.5"
      >
        <el-input
          v-model="query.keyword"
          placeholder="设备编号"
          clearable
          class="w-[170px]!"
          @keyup.enter="search"
        />
        <el-date-picker
          v-model="dateRange"
          type="datetimerange"
          range-separator="至"
          start-placeholder="开始时间"
          end-placeholder="结束时间"
          value-format="YYYY-MM-DD HH:mm:ss"
          class="w-[340px]!"
        />
        <el-button type="primary" @click="search">查询</el-button>
        <el-button @click="resetQuery">重置</el-button>
        <el-button class="ml-auto" :loading="loading" @click="loadRecords">刷新</el-button>
      </div>

      <div class="min-h-0 flex-1 px-[18px] py-3">
        <el-table v-loading="loading" :data="list" height="100%" stripe empty-text="暂无上报记录">
          <el-table-column
            type="index"
            :index="rowIndex(pageNum, pageSize)"
            label="序号"
            width="70"
            align="center"
            fixed="left"
          />
          <el-table-column label="设备" min-width="150" fixed="left" show-overflow-tooltip>
            <template #default="{ row }">
              <div class="leading-tight">
                <div class="font-medium text-[#0f172a]">{{ row.deviceNo }}</div>
                <div class="mt-0.5 text-xs text-[#94a3b8]">{{ row.deviceName || '-' }}</div>
              </div>
            </template>
          </el-table-column>
          <el-table-column label="经纬度" width="200" align="center" show-overflow-tooltip>
            <template #default="{ row }">
                {{ Number(row.lng).toFixed(6) }}，{{ Number(row.lat).toFixed(6) }}
            </template>
          </el-table-column>
          <el-table-column label="速度" width="110" align="right">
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
          <el-table-column label="精度" width="110" align="right">
            <template #default="{ row }">
              <span class="text-[#334155] tabular-nums">
                {{ row.accuracy != null ? `±${Number(row.accuracy).toFixed(1)} m` : '-' }}
              </span>
            </template>
          </el-table-column>
          <el-table-column label="电量" width="80" align="center">
            <template #default="{ row }">
              <span
                v-if="row.battery != null"
                class="font-medium"
                :style="{ color: batteryColor(row.battery) }"
              >
                {{ row.battery }}%
              </span>
              <span v-else class="text-[#cbd5e1]">-</span>
            </template>
          </el-table-column>
          <el-table-column prop="reportTime" label="上报时间" width="165" align="center" />
          <el-table-column prop="createdAt" label="入库时间" width="165" align="center" />
        </el-table>
      </div>

      <div class="flex shrink-0 justify-end px-[18px] pb-3.5 pt-1">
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
  </div>
</template>

<script setup lang="ts">
import { deviceReportApi } from '@/api'
import type { DeviceReport } from '@/types'
import { rowIndex } from '@/utils/table'
import ReportSimulator from './components/ReportSimulator.vue'
import { batteryColor } from './reportMeta'

// ---------- 上报记录 ----------
const query = reactive({ keyword: '' })
const dateRange = ref<[string, string] | null>(null)
const list = ref<DeviceReport[]>([])
const loading = ref(false)
const pageNum = ref(1)
const pageSize = ref(10)
const total = ref(0)

const loadRecords = async () => {
  loading.value = true
  try {
    const res = await deviceReportApi.page({
      keyword: query.keyword.trim() || undefined,
      startTime: dateRange.value?.[0],
      endTime: dateRange.value?.[1],
      pageNum: pageNum.value,
      pageSize: pageSize.value
    })
    list.value = res.records || []
    total.value = res.total || 0
  } catch {
    // 拦截器已提示
  } finally {
    loading.value = false
  }
}

const search = () => {
  pageNum.value = 1
  loadRecords()
}

const resetQuery = () => {
  query.keyword = ''
  dateRange.value = null
  pageNum.value = 1
  loadRecords()
}

const changePageSize = (size: number) => {
  pageSize.value = size
  pageNum.value = 1
  loadRecords()
}

const changePage = (page: number) => {
  pageNum.value = page
  loadRecords()
}

onMounted(() => {
  loadRecords()
})
</script>
