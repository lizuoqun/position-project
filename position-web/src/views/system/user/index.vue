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
        <el-form-item label="登录账号">
          <el-input
            v-model="query.username"
            placeholder="请输入账号"
            clearable
            class="w-[160px]!"
            @keyup.enter="search"
          />
        </el-form-item>
        <el-form-item label="昵称">
          <el-input
            v-model="query.nickname"
            placeholder="请输入昵称"
            clearable
            class="w-[140px]!"
            @keyup.enter="search"
          />
        </el-form-item>
        <el-form-item label="手机号">
          <el-input
            v-model="query.phone"
            placeholder="请输入手机号"
            clearable
            class="w-[150px]!"
            @keyup.enter="search"
          />
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="query.status" placeholder="全部" clearable class="w-[120px]!">
            <el-option label="正常" :value="1" />
            <el-option label="禁用" :value="0" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="search()">查询</el-button>
          <el-button @click="reset()">重置</el-button>
          <el-button type="primary" @click="openDialog()">新增用户</el-button>
        </el-form-item>
      </el-form>
    </section>

    <section
      class="flex min-h-0 flex-1 flex-col rounded-xl border border-[#eef2f7] bg-white px-[18px] py-4 shadow-[0_2px_10px_rgba(15,23,42,0.04)]"
    >
      <!-- 表格 -->
      <div class="min-h-0 flex-1">
        <el-table v-loading="loading" :data="list" height="100%" stripe empty-text="暂无用户">
          <el-table-column
            type="index"
            :index="rowIndex(pageNum, pageSize)"
            label="序号"
            width="70"
            align="center"
          />
          <el-table-column prop="username" label="登录账号" width="160" show-overflow-tooltip>
            <template #default="{ row }">
              <div class="flex items-center gap-2">
                <el-avatar :size="26" :src="row.avatar || undefined" class="shrink-0!">
                  {{ (row.nickname || row.username || '?').slice(0, 1).toUpperCase() }}
                </el-avatar>
                <span class="font-medium text-[#0f172a]">{{ row.username }}</span>
              </div>
            </template>
          </el-table-column>
          <el-table-column prop="nickname" label="昵称" min-width="110" show-overflow-tooltip />
          <el-table-column prop="phone" label="手机号" width="130" />
          <el-table-column prop="email" label="邮箱" min-width="150" show-overflow-tooltip />
          <el-table-column label="状态" width="90" align="center">
            <template #default="{ row }">
              <el-switch
                :model-value="row.status === 1"
                :disabled="row.username === 'admin'"
                @change="
                  (val: string | number | boolean) => toggleStatus(row as SysUser, val as boolean)
                "
              />
            </template>
          </el-table-column>
          <el-table-column
            prop="lastLoginIp"
            label="最后登录时间及IP"
            min-width="150"
            align="center"
            show-overflow-tooltip
          >
            <template #default="{ row }">
              <div v-if="row.lastLoginTime">
                <div class="text-[#64748b]">{{ row.lastLoginTime }}</div>
                <div class="text-[#409eff] mt-2">{{ row.lastLoginIp || '-' }}</div>
              </div>
              <span v-else class="text-[#cbd5e1]">未登录</span>
            </template>
          </el-table-column>
          <el-table-column prop="createdAt" label="创建时间" width="160" align="center" />
          <el-table-column label="操作" width="220" fixed="right" align="center">
            <template #default="{ row }">
              <el-button link type="primary" @click="openDialog(row as SysUser)">编辑</el-button>
              <el-button link type="warning" @click="openPasswordDialog(row as SysUser)"
                >改密</el-button
              >
              <el-button
                v-if="row.username !== 'admin'"
                link
                type="danger"
                @click="openDelete(row as SysUser)"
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

    <!-- 用户表单 -->
    <UserFormDialog v-model="dialogVisible" :user="editingUser" @success="store.fetchList()" />

    <!-- 重置密码 -->
    <ResetPasswordDialog v-model="pwdDialogVisible" :user="pwdTarget" />

    <!-- 删除确认 -->
    <ConfirmDialog
      v-model="deleteVisible"
      title="确认删除该用户？"
      desc="删除后该用户的角色关联、授权关系会一并被移除"
      type="danger"
      @confirm="handleDelete"
    />
  </div>
</template>

<script setup lang="ts">
import { useSystemUserStore } from '@/stores/systemUser'
import type { SysUser } from '@/types'
import { rowIndex } from '@/utils/table'
import ConfirmDialog from '@/components/ConfirmDialog.vue'
import ResetPasswordDialog from './components/ResetPasswordDialog.vue'
import UserFormDialog from './components/UserFormDialog.vue'

const store = useSystemUserStore()

const { query, list, loading, pageNum, pageSize, total } = storeToRefs(store)
const { search, reset, changePageSize, changePage, toggleStatus, remove } = store

// ---------- 新增 / 编辑 ----------
const dialogVisible = ref(false)
const editingUser = ref<SysUser | null>(null)
const openDialog = (row?: SysUser) => {
  editingUser.value = row ?? null
  dialogVisible.value = true
}

// ---------- 重置密码 ----------
const pwdDialogVisible = ref(false)
const pwdTarget = ref<SysUser | null>(null)
const openPasswordDialog = (row: SysUser) => {
  pwdTarget.value = row
  pwdDialogVisible.value = true
}

onMounted(store.fetchList)

// ---------- 删除 ----------
const deleteVisible = ref(false)
const deletingId = ref<number | null>(null)
const openDelete = (row: SysUser) => {
  deletingId.value = row.id
  deleteVisible.value = true
}
const handleDelete = () => {
  if (deletingId.value != null) remove(deletingId.value)
}
</script>
