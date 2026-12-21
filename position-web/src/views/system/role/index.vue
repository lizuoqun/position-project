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
        <el-form-item label="角色名称">
          <el-input
            v-model="query.roleName"
            placeholder="请输入角色名称"
            clearable
            class="w-[160px]!"
            @keyup.enter="search"
          />
        </el-form-item>
        <el-form-item label="角色标识">
          <el-input
            v-model="query.roleCode"
            placeholder="请输入角色标识"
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
          <el-button type="primary" @click="openDialog()">新增角色</el-button>
        </el-form-item>
      </el-form>
    </section>

    <section
      class="flex min-h-0 flex-1 flex-col rounded-xl border border-[#eef2f7] bg-white px-[18px] py-4 shadow-[0_2px_10px_rgba(15,23,42,0.04)]"
    >
      <!-- 表格 -->
      <div class="min-h-0 flex-1">
        <el-table v-loading="loading" :data="list" height="100%" stripe empty-text="暂无角色">
          <el-table-column
            type="index"
            :index="rowIndex(pageNum, pageSize)"
            label="序号"
            width="70"
            align="center"
          />
          <el-table-column prop="roleName" label="角色名称" min-width="150">
            <template #default="{ row }">
              <div class="flex items-center gap-2">
                <span class="font-medium text-[#0f172a]">{{ row.roleName }}</span>
                <el-tag v-if="row.roleCode === 'SUPER_ADMIN'" type="danger" effect="plain"
                  >内置</el-tag
                >
              </div>
            </template>
          </el-table-column>
          <el-table-column prop="roleCode" label="角色标识" width="160">
            <template #default="{ row }">
              <code class="rounded bg-[#f1f5f9] px-1.5 py-0.5 text-[#334155]">{{
                row.roleCode
              }}</code>
            </template>
          </el-table-column>
          <el-table-column prop="sort" label="排序" width="80" align="center" />
          <el-table-column label="状态" width="90" align="center">
            <template #default="{ row }">
              <el-switch
                :model-value="row.status === 1"
                :disabled="row.roleCode === 'SUPER_ADMIN'"
                @change="(val: string | number | boolean) => toggleStatus(row, val as boolean)"
              />
            </template>
          </el-table-column>
          <el-table-column prop="remark" label="备注" min-width="180" show-overflow-tooltip />
          <el-table-column prop="createdAt" label="创建时间" width="160" />
          <el-table-column label="操作" width="270" fixed="right" align="center">
            <template #default="{ row }">
              <el-button link type="primary" @click="openDialog(row)">编辑</el-button>
              <el-button link type="success" @click="openPermissionDrawer(row)">权限</el-button>
              <el-button link type="warning" @click="openUserDrawer(row)">用户</el-button>
              <el-button
                v-if="row.roleCode !== 'SUPER_ADMIN'"
                link
                type="danger"
                @click="openDelete(row)"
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
          @current-change="changePage"
        />
      </div>
    </section>

    <!-- 角色表单 -->
    <RoleFormDialog v-model="dialogVisible" :role="editingRole" @success="store.fetchList()" />

    <!-- 分配权限抽屉 -->
    <PermissionDrawer v-model="permDrawerVisible" :role="permRole" />

    <!-- 分配用户弹窗 -->
    <RoleUsersDialog v-model="userDialogVisible" :role="userRole" />

    <!-- 删除确认 -->
    <ConfirmDialog
      v-model="deleteVisible"
      title="确认删除该角色？"
      desc="删除后已分配该角色的用户将失去对应权限"
      type="danger"
      @confirm="handleDelete"
    />
  </div>
</template>

<script setup lang="ts">
import { useSystemRoleStore } from '@/stores/systemRole'
import type { Role } from '@/types'
import { rowIndex } from '@/utils/table'
import ConfirmDialog from '@/components/ConfirmDialog.vue'
import PermissionDrawer from './components/PermissionDrawer.vue'
import RoleFormDialog from './components/RoleFormDialog.vue'
import RoleUsersDialog from './components/RoleUsersDialog.vue'

const store = useSystemRoleStore()

const { query, list, loading, pageNum, pageSize, total } = storeToRefs(store)
const { search, reset, changePageSize, changePage, toggleStatus, remove } = store

// ---------- 新增 / 编辑 ----------
const dialogVisible = ref(false)
const editingRole = ref<Role | null>(null)
const openDialog = (row?: Role) => {
  editingRole.value = row ?? null
  dialogVisible.value = true
}

// ---------- 分配权限 ----------
const permDrawerVisible = ref(false)
const permRole = ref<Role | null>(null)
const openPermissionDrawer = (row: Role) => {
  permRole.value = row
  permDrawerVisible.value = true
}

// ---------- 分配用户 ----------
const userDialogVisible = ref(false)
const userRole = ref<Role | null>(null)
const openUserDrawer = (row: Role) => {
  userRole.value = row
  userDialogVisible.value = true
}

onMounted(store.fetchList)

// ---------- 删除 ----------
const deleteVisible = ref(false)
const deletingId = ref<number | null>(null)
const openDelete = (row: Role) => {
  deletingId.value = row.id
  deleteVisible.value = true
}
const handleDelete = () => {
  if (deletingId.value != null) remove(deletingId.value)
}
</script>
