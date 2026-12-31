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
        <el-form-item label="配置名称">
          <el-input
            v-model="query.configName"
            placeholder="请输入配置名称"
            clearable
            class="w-[160px]!"
            @keyup.enter="search"
          />
        </el-form-item>
        <el-form-item label="配置键">
          <el-input
            v-model="query.configKey"
            placeholder="请输入配置键"
            clearable
            class="w-[190px]!"
            @keyup.enter="search"
          />
        </el-form-item>
        <el-form-item label="分组">
          <el-select
            v-model="query.configGroup"
            placeholder="全部"
            clearable
            filterable
            allow-create
            class="w-[130px]!"
          >
            <el-option v-for="group in CONFIG_GROUPS" :key="group" :label="group" :value="group" />
          </el-select>
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="query.status" placeholder="全部" clearable class="w-[110px]!">
            <el-option label="启用" :value="1" />
            <el-option label="停用" :value="0" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="search()">查询</el-button>
          <el-button @click="reset()">重置</el-button>
          <el-button type="primary" @click="openDialog()">新增配置</el-button>
        </el-form-item>
      </el-form>
    </section>

    <section
      class="flex min-h-0 flex-1 flex-col rounded-xl border border-[#eef2f7] bg-white px-[18px] py-4 shadow-[0_2px_10px_rgba(15,23,42,0.04)]"
    >
      <div class="min-h-0 flex-1">
        <el-table v-loading="loading" :data="list" height="100%" stripe empty-text="暂无配置项">
          <el-table-column
            type="index"
            :index="rowIndex(pageNum, pageSize)"
            label="序号"
            width="70"
            align="center"
          />
          <el-table-column prop="configName" label="配置名称" min-width="170">
            <template #default="{ row }">
              <span class="font-medium text-[#0f172a]">{{ row.configName }}</span>
            </template>
          </el-table-column>
          <el-table-column prop="configKey" label="配置键" width="230">
            <template #default="{ row }">
              <el-tooltip content="点击复制" placement="top">
                <code
                  class="cursor-pointer rounded bg-[#f1f5f9] px-1.5 py-0.5 text-[#334155] transition-colors hover:bg-[#dbeafe] hover:text-[#2563eb]"
                  @click="copyValue(row.configKey)"
                  >{{ row.configKey }}</code
                >
              </el-tooltip>
            </template>
          </el-table-column>
          <el-table-column prop="configValue" label="配置值" width="100" show-overflow-tooltip>
            <template #default="{ row }">
              <span class="font-medium text-[#0f172a]">{{ row.configValue }}</span>
            </template>
          </el-table-column>
          <el-table-column label="值类型" width="90" align="center">
            <template #default="{ row }">
              <el-tag :type="valueTypeTag(row.valueType)" effect="light">
                {{ valueTypeLabel(row.valueType) }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column label="分组" width="110" align="center">
            <template #default="{ row }">
              <el-tag type="info" effect="plain">{{ row.configGroup }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column label="内置" width="80" align="center">
            <template #default="{ row }">
              <el-tag v-if="row.isSystem === 1" type="warning" effect="plain">内置</el-tag>
              <span v-else class="text-[#cbd5e1]">-</span>
            </template>
          </el-table-column>
          <el-table-column label="状态" width="90" align="center">
            <template #default="{ row }">
              <el-tag :type="row.status === 1 ? 'success' : 'info'" effect="light">
                {{ row.status === 1 ? '启用' : '停用' }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="remark" label="备注" min-width="200" show-overflow-tooltip />
          <el-table-column prop="updatedAt" label="更新时间" width="170" />
          <el-table-column label="操作" width="130" fixed="right" align="center">
            <template #default="{ row }">
              <el-button link type="primary" @click="openDialog(row as SysConfig)">编辑</el-button>
              <el-button
                v-if="row.isSystem !== 1"
                link
                type="danger"
                @click="openDelete(row as SysConfig)"
                >删除</el-button
              >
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
          @current-change="load"
        />
      </div>
    </section>

    <!-- 配置表单 -->
    <ConfigFormDialog v-model="dialogVisible" :config="editingConfig" @success="handleSaved" />

    <!-- 删除确认 -->
    <ConfirmDialog
      v-model="deleteVisible"
      title="确认删除该配置项？"
      desc="删除后代码读取该配置键将回落到默认值"
      type="danger"
      @confirm="handleDelete"
    />
  </div>
</template>

<script setup lang="ts">
import { ElMessage } from 'element-plus'
import { configApi } from '@/api'
import type { ConfigQuery, SysConfig } from '@/types'
import { rowIndex } from '@/utils/table'
import { clearConfigCache } from '@/utils/config'
import ConfirmDialog from '@/components/ConfirmDialog.vue'
import ConfigFormDialog from './components/ConfigFormDialog.vue'
import { CONFIG_GROUPS, valueTypeLabel, valueTypeTag } from './configMeta'

const query = reactive<{
  configName: string
  configKey: string
  configGroup?: string
  status?: number
}>({
  configName: '',
  configKey: '',
  configGroup: undefined,
  status: undefined
})
const pageNum = ref(1)
const pageSize = ref(20)
const total = ref(0)
const list = ref<SysConfig[]>([])
const loading = ref(false)

const load = async () => {
  loading.value = true
  try {
    const params: ConfigQuery = {
      configName: query.configName.trim() || undefined,
      configKey: query.configKey.trim() || undefined,
      configGroup: query.configGroup || undefined,
      status: query.status,
      pageNum: pageNum.value,
      pageSize: pageSize.value
    }
    const res = await configApi.page(params)
    list.value = res.records
    total.value = res.total
  } catch {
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
  query.configName = ''
  query.configKey = ''
  query.configGroup = undefined
  query.status = undefined
  search()
}

const changePageSize = () => {
  pageNum.value = 1
  load()
}

// ---------- 新增 / 编辑 ----------
const dialogVisible = ref(false)
const editingConfig = ref<SysConfig | null>(null)
const openDialog = (row?: SysConfig) => {
  editingConfig.value = row ?? null
  dialogVisible.value = true
}

/** 保存成功：清空前端配置缓存后再刷新列表，保证页面读到的是最新值 */
const handleSaved = () => {
  clearConfigCache()
  load()
}

// ---------- 删除 ----------
const deleteVisible = ref(false)
const deletingId = ref<number | null>(null)
const openDelete = (row: SysConfig) => {
  deletingId.value = row.id
  deleteVisible.value = true
}
const handleDelete = async () => {
  if (deletingId.value == null) return
  await configApi.remove(deletingId.value)
  clearConfigCache()
  ElMessage.success('删除成功')
  await load()
}

// ---------- 复制配置值 ----------
const copyValue = async (text: string) => {
  try {
    await navigator.clipboard.writeText(text)
    ElMessage.success('已复制到剪贴板')
  } catch {
    ElMessage.error('复制失败，请手动选择复制')
  }
}

onMounted(load)
</script>
