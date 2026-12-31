<template>
  <div class="flex h-full min-h-0 flex-col gap-4">
    <section
      class="flex min-h-0 flex-1 flex-col overflow-hidden rounded-xl border border-[#eef2f7] bg-white shadow-[0_2px_10px_rgba(15,23,42,0.04)]"
    >
      <!-- 搜索栏 -->
      <div
        class="flex flex-wrap items-center gap-x-4 gap-y-3 border-b border-[#eef2f7] px-[18px] py-3.5"
      >
        <el-input
          v-model="query.permName"
          placeholder="权限名称 / 标识"
          clearable
          class="w-[180px]!"
          @keyup.enter="search"
        />
        <el-select v-model="query.permType" placeholder="全部类型" clearable class="w-[120px]!">
          <el-option label="目录" :value="1" />
          <el-option label="菜单" :value="2" />
          <el-option label="按钮" :value="3" />
        </el-select>
        <el-select v-model="query.status" placeholder="全部状态" clearable class="w-[120px]!">
          <el-option label="正常" :value="1" />
          <el-option label="停用" :value="0" />
        </el-select>
        <el-button type="primary" @click="search()">查询</el-button>
        <el-button @click="reset()">重置</el-button>
        <el-button type="primary" @click="openCreate()">新增权限</el-button>
      </div>

      <!-- 树形表格 -->
      <div class="min-h-0 flex-1 px-[18px] py-3">
        <el-table
          :key="tableKey"
          v-loading="loading"
          :data="displayTree"
          row-key="id"
          :tree-props="{ children: 'children' }"
          default-expand-all
          height="100%"
          stripe
          empty-text="暂无权限"
        >
          <el-table-column type="index" label="序号" width="70" align="center" />
          <el-table-column prop="permName" label="权限名称" min-width="220">
            <template #default="{ row }">
              <span class="font-medium text-[#0f172a]">{{ row.permName }}</span>
            </template>
          </el-table-column>
          <el-table-column label="类型" width="90" align="center">
            <template #default="{ row }">
              <el-tag :type="typeTag(row.permType)" effect="plain">{{
                typeLabel(row.permType)
              }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column label="权限标识" width="150">
            <template #default="{ row }">
              <code v-if="row.permCode" class="rounded bg-[#f1f5f9] px-1.5 py-0.5 text-[#334155]">{{
                row.permCode
              }}</code>
              <span v-else class="text-[#94a3b8]">-</span>
            </template>
          </el-table-column>
          <el-table-column prop="path" label="路由路径" width="160" />
          <el-table-column prop="sort" label="排序" width="70" align="center" />
          <el-table-column label="显示" width="80" align="center">
            <template #default="{ row }">
              <span :class="row.visible === 1 ? 'text-[#16a34a]' : 'text-[#94a3b8]'">{{
                row.visible === 1 ? '显示' : '隐藏'
              }}</span>
            </template>
          </el-table-column>
          <el-table-column label="状态" width="90" align="center">
            <template #default="{ row }">
              <el-switch
                :model-value="row.status === 1"
                @change="
                  (val: string | number | boolean) =>
                    toggleStatus(row as SysPermission, val as boolean)
                "
              />
            </template>
          </el-table-column>
          <el-table-column label="操作" width="240" fixed="right" align="center">
            <template #default="{ row }">
              <el-button link type="primary" @click="openCreate(row as PermTreeNode)"
                >子级</el-button
              >
              <el-button link type="primary" @click="openEdit(row as SysPermission)"
                >编辑</el-button
              >
              <el-button link type="danger" @click="openDelete(row as SysPermission)"
                >删除</el-button
              >
            </template>
          </el-table-column>
        </el-table>
      </div>
    </section>

    <!-- 权限表单 -->
    <PermissionFormDialog
      v-model="dialogVisible"
      :permission="editingPermission"
      :parent="parentNode"
      @success="store.fetchList()"
    />

    <!-- 删除确认 -->
    <ConfirmDialog
      v-model="deleteVisible"
      title="确认删除该权限？"
      desc="删除后其下级权限会一并被移除，请谨慎操作"
      type="danger"
      @confirm="handleDelete"
    />
  </div>
</template>

<script setup lang="ts">
import { useSystemPermissionStore } from '@/stores/systemPermission'
import type { PermTreeNode, SysPermission } from '@/types'
import ConfirmDialog from '@/components/ConfirmDialog.vue'
import PermissionFormDialog from './components/PermissionFormDialog.vue'

const store = useSystemPermissionStore()

const { query, tableKey, displayTree, loading } = storeToRefs(store)
const { search, reset, typeLabel, typeTag, remove, toggleStatus } = store

// ---------- 新增 / 编辑 ----------
const dialogVisible = ref(false)
const editingPermission = ref<SysPermission | null>(null)
const parentNode = ref<PermTreeNode | null>(null)

const openCreate = (parent?: PermTreeNode) => {
  editingPermission.value = null
  parentNode.value = parent ?? null
  dialogVisible.value = true
}

const openEdit = (row: SysPermission) => {
  editingPermission.value = row
  parentNode.value = null
  dialogVisible.value = true
}

// ---------- 删除 ----------
const deleteVisible = ref(false)
const deletingId = ref<number | null>(null)

const openDelete = (row: SysPermission) => {
  deletingId.value = row.id
  deleteVisible.value = true
}

const handleDelete = () => {
  if (deletingId.value != null) remove(deletingId.value)
}

onMounted(store.fetchList)
</script>
