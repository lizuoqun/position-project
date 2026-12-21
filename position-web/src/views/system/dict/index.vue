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
        <el-form-item label="显示文本">
          <el-input
            v-model="query.dictLabel"
            placeholder="请输入显示文本"
            clearable
            class="w-[150px]!"
            @keyup.enter="search"
          />
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="query.status" placeholder="全部" clearable class="w-[120px]!">
            <el-option label="正常" :value="1" />
            <el-option label="停用" :value="0" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="search()">查询</el-button>
          <el-button @click="reset()">重置</el-button>
          <el-button type="primary" @click="openDataDialog()">新增字典项</el-button>
        </el-form-item>
      </el-form>
    </section>

    <div class="flex min-h-0 flex-1 gap-4">
      <!-- 左侧：字典类型列表 -->
      <section
        class="flex w-[280px] shrink-0 flex-col overflow-hidden rounded-xl border border-[#eef2f7] bg-white shadow-[0_2px_10px_rgba(15,23,42,0.04)]"
      >
        <div class="flex items-center justify-between border-b border-[#eef2f7] px-4 py-3">
          <span class="font-semibold text-[#0f172a]">字典类型</span>
          <el-button type="primary" link @click="openTypeDialog()">新增</el-button>
        </div>
        <div class="px-3 py-3">
          <el-input v-model="typeKeyword" placeholder="搜索名称 / 标识" clearable />
        </div>
        <div v-loading="typesLoading" class="min-h-0 flex-1 overflow-auto px-2 pb-2">
          <div
            v-for="item in filteredTypes"
            :key="item.id"
            class="group mb-1 flex cursor-pointer items-center gap-2 rounded-lg px-3 py-2.5 transition-colors"
            :class="
              selectedTypeId === item.id
                ? 'bg-[linear-gradient(90deg,#2563eb_0%,#0ea5e9_100%)] text-white shadow-[0_4px_12px_rgba(37,99,235,0.28)]'
                : 'text-[#334155] hover:bg-[#f1f5f9]'
            "
            @click="selectType(item)"
          >
            <div class="min-w-0 flex-1">
              <div class="flex items-center gap-2">
                <span class="truncate font-medium">{{ item.dictName }}</span>
                <el-tag v-if="item.status === 0" type="info" effect="light" class="shrink-0!"
                  >停用</el-tag
                >
              </div>
              <div
                class="mt-0.5 truncate"
                :class="selectedTypeId === item.id ? 'text-white/70' : 'text-[#94a3b8]'"
              >
                {{ item.dictType }}
              </div>
            </div>
            <div
              class="flex shrink-0 items-center gap-0.5 opacity-0 transition-opacity group-hover:opacity-100"
            >
              <el-button link type="primary" @click.stop="openTypeDialog(item)">编辑</el-button>
              <el-button link type="danger" @click.stop="deleteType(item)">删除</el-button>
            </div>
          </div>
          <el-empty v-if="!filteredTypes.length" description="暂无字典类型" :image-size="56" />
        </div>
      </section>

      <!-- 右侧：字典项列表 -->
      <section
        class="flex min-h-0 flex-1 flex-col overflow-hidden rounded-xl border border-[#eef2f7] bg-white shadow-[0_2px_10px_rgba(15,23,42,0.04)]"
      >
        <template v-if="selectedType">
          <div class="border-b border-[#eef2f7] px-[18px] py-3.5">
            <span class="font-semibold text-[#0f172a]">{{ selectedType.dictName }}</span>
            <span class="ml-2 text-[#94a3b8]">{{ selectedType.dictType }}</span>
          </div>

          <div class="min-h-0 flex-1 px-[18px] py-3">
            <el-table
              v-loading="dataLoading"
              :data="list"
              height="100%"
              stripe
              empty-text="暂无字典项"
            >
              <el-table-column type="index" label="序号" width="70" align="center" />
              <el-table-column prop="dictValue" label="字典值" width="110">
                <template #default="{ row }">
                  <code class="rounded bg-[#f1f5f9] px-1.5 py-0.5 text-[#334155]">{{
                    row.dictValue
                  }}</code>
                </template>
              </el-table-column>
              <el-table-column prop="dictLabel" label="显示文本" min-width="140">
                <template #default="{ row }">
                  <el-tag :type="cssClassToTagType(row.cssClass)" effect="light">
                    {{ row.dictLabel }}
                  </el-tag>
                </template>
              </el-table-column>
              <el-table-column prop="dictSort" label="排序" width="80" align="center" />
              <el-table-column prop="cssClass" label="样式类" width="110" />
              <el-table-column label="默认" width="80" align="center">
                <template #default="{ row }">
                  <el-tag v-if="row.isDefault === 1" type="warning" effect="plain">是</el-tag>
                  <span v-else class="text-[#cbd5e1]">-</span>
                </template>
              </el-table-column>
              <el-table-column label="状态" width="90" align="center">
                <template #default="{ row }">
                  <el-tag :type="row.status === 1 ? 'success' : 'info'" effect="light">
                    {{ row.status === 1 ? '正常' : '停用' }}
                  </el-tag>
                </template>
              </el-table-column>
              <el-table-column prop="remark" label="备注" min-width="160" show-overflow-tooltip />
              <el-table-column label="操作" width="130" fixed="right" align="center">
                <template #default="{ row }">
                  <el-button link type="primary" @click="openDataDialog(row)">编辑</el-button>
                  <el-button link type="danger" @click="openDeleteData(row)">删除</el-button>
                </template>
              </el-table-column>
            </el-table>
          </div>
        </template>
        <div v-else class="flex flex-1 items-center justify-center">
          <el-empty description="请从左侧选择一个字典类型" :image-size="90" />
        </div>
      </section>
    </div>

    <!-- 字典类型表单 -->
    <DictTypeDialog v-model="typeDialogVisible" :dict-type="editingType" @success="loadTypes" />

    <!-- 字典项表单 -->
    <DictDataDialog
      v-model="dataDialogVisible"
      :dict-data="editingData"
      :default-dict-type="selectedType?.dictType"
      :all-types="allTypes"
      @success="fetchList"
    />

    <!-- 删除字典项确认 -->
    <ConfirmDialog
      v-model="deleteDataVisible"
      title="确认删除该字典项？"
      type="danger"
      @confirm="handleDeleteData"
    />
  </div>
</template>

<script setup lang="ts">
import { useSystemDictStore } from '@/stores/systemDict'
import type { DictData, DictType } from '@/types'
import ConfirmDialog from '@/components/ConfirmDialog.vue'
import DictDataDialog from './components/DictDataDialog.vue'
import DictTypeDialog from './components/DictTypeDialog.vue'

const store = useSystemDictStore()

const {
  allTypes,
  typesLoading,
  typeKeyword,
  filteredTypes,
  selectedTypeId,
  selectedType,
  query,
  list,
  dataLoading
} = storeToRefs(store)
const {
  loadTypes,
  fetchList,
  selectType,
  deleteType,
  cssClassToTagType,
  search,
  reset,
  deleteData
} = store

// ---------- 字典类型表单 ----------
const typeDialogVisible = ref(false)
const editingType = ref<DictType | null>(null)
const openTypeDialog = (row?: DictType) => {
  editingType.value = row ?? null
  typeDialogVisible.value = true
}

// ---------- 字典项表单 ----------
const dataDialogVisible = ref(false)
const editingData = ref<DictData | null>(null)
const openDataDialog = (row?: DictData) => {
  editingData.value = row ?? null
  dataDialogVisible.value = true
}

onMounted(() => {
  loadTypes().then(fetchList)
})

// ---------- 删除字典项 ----------
const deleteDataVisible = ref(false)
const deletingDataId = ref<number | null>(null)
const openDeleteData = (row: DictData) => {
  deletingDataId.value = row.id
  deleteDataVisible.value = true
}
const handleDeleteData = () => {
  if (deletingDataId.value != null) deleteData(deletingDataId.value)
}
</script>
