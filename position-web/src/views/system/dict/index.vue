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
          <span class="text-[14px] font-semibold text-[#0f172a]">字典类型</span>
          <el-button type="primary" link @click="openTypeDialog()">新增</el-button>
        </div>
        <div class="px-3 py-3">
          <el-input v-model="typeKeyword" placeholder="搜索名称 / 标识" clearable size="small" />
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
                <span class="truncate text-[13px] font-medium">{{ item.dictName }}</span>
                <el-tag
                  v-if="item.status === 0"
                  size="small"
                  type="info"
                  effect="light"
                  class="shrink-0!"
                  >停用</el-tag
                >
              </div>
              <div
                class="mt-0.5 truncate text-[11px]"
                :class="selectedTypeId === item.id ? 'text-white/70' : 'text-[#94a3b8]'"
              >
                {{ item.dictType }}
              </div>
            </div>
            <div
              class="flex shrink-0 items-center gap-0.5 opacity-0 transition-opacity group-hover:opacity-100"
            >
              <el-button link size="small" type="primary" @click.stop="openTypeDialog(item)"
                >编辑</el-button
              >
              <el-button link size="small" type="danger" @click.stop="deleteType(item)"
                >删除</el-button
              >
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
            <span class="text-[15px] font-semibold text-[#0f172a]">{{
              selectedType.dictName
            }}</span>
            <span class="ml-2 text-[12px] text-[#94a3b8]">{{ selectedType.dictType }}</span>
          </div>

          <div class="min-h-0 flex-1 px-[18px] py-3">
            <el-table
              v-loading="dataLoading"
              :data="list"
              height="100%"
              stripe
              empty-text="暂无字典项"
            >
              <el-table-column prop="dictValue" label="字典值" width="110">
                <template #default="{ row }">
                  <code class="rounded bg-[#f1f5f9] px-1.5 py-0.5 text-[12px] text-[#334155]">{{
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
              <el-table-column prop="cssClass" label="样式类" width="110">
                <template #default="{ row }">
                  <span class="text-[12px] text-[#64748b]">{{ row.cssClass || '-' }}</span>
                </template>
              </el-table-column>
              <el-table-column label="默认" width="80" align="center">
                <template #default="{ row }">
                  <el-tag v-if="row.isDefault === 1" type="warning" effect="plain" size="small"
                    >是</el-tag
                  >
                  <span v-else class="text-[#cbd5e1]">-</span>
                </template>
              </el-table-column>
              <el-table-column label="状态" width="90" align="center">
                <template #default="{ row }">
                  <el-tag :type="row.status === 1 ? 'success' : 'info'" effect="light" size="small">
                    {{ row.status === 1 ? '正常' : '停用' }}
                  </el-tag>
                </template>
              </el-table-column>
              <el-table-column prop="remark" label="备注" min-width="160" show-overflow-tooltip>
                <template #default="{ row }">
                  <span class="text-[12px] text-[#64748b]">{{ row.remark || '-' }}</span>
                </template>
              </el-table-column>
              <el-table-column label="操作" width="130" fixed="right" align="center">
                <template #default="{ row }">
                  <el-button link type="primary" @click="openDataDialog(row)">编辑</el-button>
                  <el-popconfirm
                    title="确认删除该字典项？"
                    width="180"
                    @confirm="deleteData(row.id)"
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
        </template>
        <div v-else class="flex flex-1 items-center justify-center">
          <el-empty description="请从左侧选择一个字典类型" :image-size="90" />
        </div>
      </section>
    </div>

    <!-- 字典类型表单 -->
    <el-dialog
      v-model="typeDialogVisible"
      :title="typeFormMode === 'create' ? '新增字典类型' : '编辑字典类型'"
      width="480px"
      destroy-on-close
    >
      <el-form ref="typeFormRef" :model="typeForm" :rules="typeRules" label-width="100px">
        <el-form-item label="字典名称" prop="dictName">
          <el-input v-model="typeForm.dictName" placeholder="如：设备状态" maxlength="128" />
        </el-form-item>
        <el-form-item label="类型标识" prop="dictType">
          <el-input v-model="typeForm.dictType" placeholder="如：device_status" maxlength="128" />
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="typeForm.status" class="w-full!">
            <el-option label="正常" :value="1" />
            <el-option label="停用" :value="0" />
          </el-select>
        </el-form-item>
        <el-form-item label="备注">
          <el-input
            v-model="typeForm.remark"
            type="textarea"
            :rows="2"
            maxlength="255"
            placeholder="选填"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="typeDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="typeSubmitting" @click="submitType">确定</el-button>
      </template>
    </el-dialog>

    <!-- 字典项表单 -->
    <el-dialog
      v-model="dataDialogVisible"
      :title="dataFormMode === 'create' ? '新增字典项' : '编辑字典项'"
      width="520px"
      destroy-on-close
    >
      <el-form ref="dataFormRef" :model="dataForm" :rules="dataRules" label-width="100px">
        <el-form-item label="字典类型" prop="dictType">
          <el-select v-model="dataForm.dictType" class="w-full!" filterable>
            <el-option
              v-for="item in allTypes"
              :key="item.id"
              :label="`${item.dictName}（${item.dictType}）`"
              :value="item.dictType"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="字典值" prop="dictValue">
          <el-input v-model="dataForm.dictValue" placeholder="如：1" maxlength="64" />
        </el-form-item>
        <el-form-item label="显示文本" prop="dictLabel">
          <el-input v-model="dataForm.dictLabel" placeholder="如：在线" maxlength="128" />
        </el-form-item>
        <el-form-item label="排序">
          <el-input-number v-model="dataForm.dictSort" :min="0" :max="9999" />
        </el-form-item>
        <el-form-item label="样式类">
          <el-select
            v-model="dataForm.cssClass"
            placeholder="默认（无着色）"
            clearable
            class="w-full!"
          >
            <el-option label="success（成功/绿）" value="success" />
            <el-option label="danger（危险/红）" value="danger" />
            <el-option label="warning（警告/橙）" value="warning" />
            <el-option label="info（信息/灰）" value="info" />
            <el-option label="primary（主色/蓝）" value="primary" />
          </el-select>
        </el-form-item>
        <el-form-item label="设为默认">
          <el-switch v-model="dataForm.isDefault" :active-value="1" :inactive-value="0" />
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="dataForm.status" class="w-full!">
            <el-option label="正常" :value="1" />
            <el-option label="停用" :value="0" />
          </el-select>
        </el-form-item>
        <el-form-item label="备注">
          <el-input
            v-model="dataForm.remark"
            type="textarea"
            :rows="2"
            maxlength="255"
            placeholder="选填"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dataDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="dataSubmitting" @click="submitData">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ElMessage } from 'element-plus'
import type { FormInstance } from 'element-plus'
import { dictApi } from '@/api'
import { useSystemDictStore } from '@/stores/systemDict'
import type { DictData, DictDataSaveData, DictType, DictTypeSaveData } from '@/types'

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
  dataLoading,
  pageNum,
  pageSize,
  total
} = storeToRefs(store)
const {
  loadTypes,
  fetchList,
  selectType,
  deleteType,
  cssClassToTagType,
  search,
  reset,
  changePageSize,
  changePage,
  deleteData
} = store

// ---------- 字典类型表单 ----------
const typeDialogVisible = ref(false)
const typeFormMode = ref<'create' | 'edit'>('create')
const typeSubmitting = ref(false)
const typeFormRef = ref<FormInstance>()
const typeForm = reactive<DictTypeSaveData>({
  dictName: '',
  dictType: '',
  status: 1,
  remark: ''
})
const typeRules = {
  dictName: [{ required: true, message: '请输入字典名称', trigger: 'blur' }],
  dictType: [{ required: true, message: '请输入字典类型标识', trigger: 'blur' }]
}

const openTypeDialog = (row?: DictType) => {
  typeFormMode.value = row ? 'edit' : 'create'
  typeForm.id = row?.id
  typeForm.dictName = row?.dictName ?? ''
  typeForm.dictType = row?.dictType ?? ''
  typeForm.status = row?.status ?? 1
  typeForm.remark = row?.remark ?? ''
  typeFormRef.value?.clearValidate()
  typeDialogVisible.value = true
}

const submitType = async () => {
  try {
    await typeFormRef.value?.validate()
  } catch {
    return
  }
  typeSubmitting.value = true
  try {
    if (typeFormMode.value === 'create') {
      await dictApi.createType(typeForm)
      ElMessage.success('新增成功')
    } else {
      await dictApi.updateType(typeForm.id!, typeForm)
      ElMessage.success('修改成功')
    }
    typeDialogVisible.value = false
    await loadTypes()
  } finally {
    typeSubmitting.value = false
  }
}

// ---------- 字典项表单 ----------
const dataDialogVisible = ref(false)
const dataFormMode = ref<'create' | 'edit'>('create')
const dataSubmitting = ref(false)
const dataFormRef = ref<FormInstance>()
const dataForm = reactive<DictDataSaveData>({
  dictType: '',
  dictValue: '',
  dictLabel: '',
  dictSort: 0,
  cssClass: '',
  isDefault: 0,
  status: 1,
  remark: ''
})
const dataRules = {
  dictType: [{ required: true, message: '请选择字典类型', trigger: 'change' }],
  dictValue: [{ required: true, message: '请输入字典值', trigger: 'blur' }],
  dictLabel: [{ required: true, message: '请输入显示文本', trigger: 'blur' }]
}

const openDataDialog = (row?: DictData) => {
  dataFormMode.value = row ? 'edit' : 'create'
  dataForm.id = row?.id
  dataForm.dictType = row?.dictType ?? selectedType.value?.dictType ?? ''
  dataForm.dictValue = row?.dictValue ?? ''
  dataForm.dictLabel = row?.dictLabel ?? ''
  dataForm.dictSort = row?.dictSort ?? 0
  dataForm.cssClass = row?.cssClass ?? ''
  dataForm.isDefault = row?.isDefault ?? 0
  dataForm.status = row?.status ?? 1
  dataForm.remark = row?.remark ?? ''
  dataFormRef.value?.clearValidate()
  dataDialogVisible.value = true
}

const submitData = async () => {
  try {
    await dataFormRef.value?.validate()
  } catch {
    return
  }
  dataSubmitting.value = true
  try {
    if (dataFormMode.value === 'create') {
      await dictApi.createData(dataForm)
      ElMessage.success('新增成功')
    } else {
      await dictApi.updateData(dataForm.id!, dataForm)
      ElMessage.success('修改成功')
    }
    dataDialogVisible.value = false
    await fetchList()
  } finally {
    dataSubmitting.value = false
  }
}

onMounted(() => {
  loadTypes().then(fetchList)
})
</script>
