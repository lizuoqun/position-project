<template>
  <div class="flex h-full min-h-0 flex-col gap-4">
    <div class="flex shrink-0 items-center justify-between">
      <div>
        <h2 class="text-[18px] font-semibold text-[#0f172a]">用户管理</h2>
        <p class="mt-1 text-[13px] text-[#64748b]">
          管理系统用户账号、状态与密码，支持按账号、昵称、手机号筛选
        </p>
      </div>
      <el-tag type="info" effect="plain" round>共 {{ total }} 个用户</el-tag>
    </div>

    <section
      class="flex min-h-0 flex-1 flex-col overflow-hidden rounded-xl border border-[#eef2f7] bg-white shadow-[0_2px_10px_rgba(15,23,42,0.04)]"
    >
      <!-- 搜索栏 -->
      <div
        class="flex flex-wrap items-center gap-x-4 gap-y-3 border-b border-[#eef2f7] px-[18px] py-3.5"
      >
        <el-input
          v-model="query.username"
          placeholder="登录账号"
          clearable
          class="w-[160px]!"
          :prefix-icon="Search"
          @keyup.enter="handleSearch"
        />
        <el-input
          v-model="query.nickname"
          placeholder="昵称"
          clearable
          class="w-[140px]!"
          @keyup.enter="handleSearch"
        />
        <el-input
          v-model="query.phone"
          placeholder="手机号"
          clearable
          class="w-[150px]!"
          @keyup.enter="handleSearch"
        />
        <el-select v-model="query.status" placeholder="全部状态" clearable class="w-[120px]!">
          <el-option label="正常" :value="1" />
          <el-option label="禁用" :value="0" />
        </el-select>
        <el-button :icon="Search" @click="handleSearch">查询</el-button>
        <el-button :icon="RefreshLeft" @click="handleReset">重置</el-button>
        <el-button type="primary" :icon="Plus" @click="openDialog()">新增用户</el-button>
      </div>

      <!-- 表格 -->
      <div class="min-h-0 flex-1 px-[18px] py-3">
        <el-table v-loading="loading" :data="list" height="100%" stripe empty-text="暂无用户">
          <el-table-column prop="username" label="登录账号" width="140" show-overflow-tooltip>
            <template #default="{ row }">
              <div class="flex items-center gap-2">
                <el-avatar :size="26" :src="row.avatar || undefined" class="shrink-0!">
                  {{ (row.nickname || row.username || '?').slice(0, 1).toUpperCase() }}
                </el-avatar>
                <span class="font-medium text-[#0f172a]">{{ row.username }}</span>
                <el-tag v-if="row.username === 'admin'" type="danger" effect="plain" size="small"
                  >管理员</el-tag
                >
              </div>
            </template>
          </el-table-column>
          <el-table-column prop="nickname" label="昵称" min-width="110" show-overflow-tooltip>
            <template #default="{ row }">
              <span class="text-[#334155]">{{ row.nickname || '-' }}</span>
            </template>
          </el-table-column>
          <el-table-column prop="phone" label="手机号" width="130">
            <template #default="{ row }">
              <span class="text-[12px] text-[#64748b]">{{ row.phone || '-' }}</span>
            </template>
          </el-table-column>
          <el-table-column prop="email" label="邮箱" min-width="150" show-overflow-tooltip>
            <template #default="{ row }">
              <span class="text-[12px] text-[#64748b]">{{ row.email || '-' }}</span>
            </template>
          </el-table-column>
          <el-table-column label="状态" width="90" align="center">
            <template #default="{ row }">
              <el-switch
                :model-value="row.status === 1"
                :disabled="row.username === 'admin'"
                size="small"
                @change="(val: boolean) => handleToggleStatus(row, val)"
              />
            </template>
          </el-table-column>
          <el-table-column
            prop="lastLoginIp"
            label="最后登录"
            min-width="150"
            show-overflow-tooltip
          >
            <template #default="{ row }">
              <div v-if="row.lastLoginTime" class="text-[12px] leading-tight text-[#64748b]">
                <div>{{ row.lastLoginTime }}</div>
                <div class="text-[#94a3b8]">{{ row.lastLoginIp || '-' }}</div>
              </div>
              <span v-else class="text-[#cbd5e1]">未登录</span>
            </template>
          </el-table-column>
          <el-table-column prop="createdAt" label="创建时间" width="160">
            <template #default="{ row }">
              <span class="text-[12px] text-[#64748b]">{{ row.createdAt || '-' }}</span>
            </template>
          </el-table-column>
          <el-table-column label="操作" width="220" fixed="right" align="center">
            <template #default="{ row }">
              <el-button link type="primary" :icon="Edit" @click="openDialog(row)">编辑</el-button>
              <el-button link type="warning" :icon="Key" @click="openPasswordDialog(row)"
                >改密</el-button
              >
              <el-popconfirm
                v-if="row.username !== 'admin'"
                title="确认删除该用户？"
                width="160"
                @confirm="handleDelete(row.id)"
              >
                <template #reference>
                  <el-button link type="danger" :icon="Delete">删除</el-button>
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
          @size-change="handleSizeChange"
          @current-change="handlePageChange"
        />
      </div>
    </section>

    <!-- 用户表单 -->
    <el-dialog
      v-model="dialogVisible"
      :title="formMode === 'create' ? '新增用户' : '编辑用户'"
      width="520px"
      destroy-on-close
    >
      <el-form ref="formRef" :model="form" :rules="rules" label-width="90px">
        <el-form-item label="登录账号" prop="username">
          <el-input
            v-model="form.username"
            placeholder="字母、数字、下划线、连字符"
            maxlength="64"
            :disabled="formMode === 'edit'"
          />
        </el-form-item>
        <el-form-item label="昵称" prop="nickname">
          <el-input v-model="form.nickname" placeholder="显示名称" maxlength="64" />
        </el-form-item>
        <el-form-item label="手机号" prop="phone">
          <el-input v-model="form.phone" placeholder="选填" maxlength="20" />
        </el-form-item>
        <el-form-item label="邮箱" prop="email">
          <el-input v-model="form.email" placeholder="选填" maxlength="128" />
        </el-form-item>
        <el-form-item label="头像URL" prop="avatar">
          <el-input v-model="form.avatar" placeholder="选填" maxlength="255" />
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="form.status" class="w-full!">
            <el-option label="正常" :value="1" />
            <el-option label="禁用" :value="0" />
          </el-select>
        </el-form-item>
        <el-form-item v-if="formMode === 'create'" label="初始密码" prop="password">
          <el-input
            v-model="form.password"
            type="password"
            show-password
            placeholder="至少 6 位"
            maxlength="64"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submit">确定</el-button>
      </template>
    </el-dialog>

    <!-- 重置密码 -->
    <el-dialog v-model="pwdDialogVisible" title="重置密码" width="440px" destroy-on-close>
      <p class="mb-3 text-[13px] text-[#64748b]">
        为用户「{{ pwdTarget?.nickname || pwdTarget?.username }}」设置新密码
      </p>
      <el-form ref="pwdFormRef" :model="pwdForm" :rules="pwdRules" label-width="90px">
        <el-form-item label="新密码" prop="password">
          <el-input
            v-model="pwdForm.password"
            type="password"
            show-password
            placeholder="6~64 位"
            maxlength="64"
          />
        </el-form-item>
        <el-form-item label="确认密码" prop="confirmPassword">
          <el-input
            v-model="pwdForm.confirmPassword"
            type="password"
            show-password
            placeholder="再次输入新密码"
            maxlength="64"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="pwdDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="pwdSubmitting" @click="submitPassword">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { Delete, Edit, Key, Plus, RefreshLeft, Search } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import type { FormInstance } from 'element-plus'
import { userApi, type SysUser, type UserQuery, type UserSaveData } from '@/api'

const query = reactive<UserQuery>({ username: '', nickname: '', phone: '', status: undefined })
const list = ref<SysUser[]>([])
const loading = ref(false)
const pageNum = ref(1)
const pageSize = ref(10)
const total = ref(0)

async function fetchList() {
  loading.value = true
  try {
    const res = await userApi.page({
      username: query.username?.trim() || undefined,
      nickname: query.nickname?.trim() || undefined,
      phone: query.phone?.trim() || undefined,
      status: query.status ?? undefined,
      pageNum: pageNum.value,
      pageSize: pageSize.value
    })
    list.value = res.records || []
    total.value = res.total || 0
  } catch {
    list.value = []
    total.value = 0
  } finally {
    loading.value = false
  }
}

function handleSearch() {
  pageNum.value = 1
  fetchList()
}

function handleReset() {
  query.username = ''
  query.nickname = ''
  query.phone = ''
  query.status = undefined
  pageNum.value = 1
  fetchList()
}

function handleSizeChange(size: number) {
  pageSize.value = size
  pageNum.value = 1
  fetchList()
}

function handlePageChange(page: number) {
  pageNum.value = page
  fetchList()
}

// ---------- 新增 / 编辑 ----------
const dialogVisible = ref(false)
const formMode = ref<'create' | 'edit'>('create')
const submitting = ref(false)
const formRef = ref<FormInstance>()
const form = reactive<UserSaveData>({
  username: '',
  nickname: '',
  phone: '',
  email: '',
  avatar: '',
  status: 1,
  password: ''
})
const rules = {
  username: [
    { required: true, message: '请输入登录账号', trigger: 'blur' },
    { pattern: /^[A-Za-z0-9_.-]+$/, message: '仅支持字母、数字、_ . -', trigger: 'blur' }
  ],
  password: [{ required: true, message: '请输入初始密码', trigger: 'blur' }]
}

function openDialog(row?: SysUser) {
  formMode.value = row ? 'edit' : 'create'
  form.id = row?.id
  form.username = row?.username ?? ''
  form.nickname = row?.nickname ?? ''
  form.phone = row?.phone ?? ''
  form.email = row?.email ?? ''
  form.avatar = row?.avatar ?? ''
  form.status = row?.status ?? 1
  form.password = ''
  formRef.value?.clearValidate()
  dialogVisible.value = true
}

async function submit() {
  try {
    await formRef.value?.validate()
  } catch {
    return
  }
  submitting.value = true
  try {
    if (formMode.value === 'create') {
      await userApi.create(form)
      ElMessage.success('新增成功')
    } else {
      await userApi.update(form.id!, form)
      ElMessage.success('修改成功')
    }
    dialogVisible.value = false
    await fetchList()
  } finally {
    submitting.value = false
  }
}

async function handleDelete(id: number) {
  await userApi.remove(id)
  ElMessage.success('删除成功')
  await fetchList()
}

async function handleToggleStatus(row: SysUser, val: boolean) {
  const target = val ? 1 : 0
  try {
    await userApi.changeStatus(row.id, target)
    row.status = target
    ElMessage.success(target === 1 ? '已启用' : '已禁用')
  } catch {
    // 接口失败时 el-switch 由 :model-value 绑定回原值
    await fetchList()
  }
}

// ---------- 重置密码 ----------
const pwdDialogVisible = ref(false)
const pwdSubmitting = ref(false)
const pwdTarget = ref<SysUser | null>(null)
const pwdFormRef = ref<FormInstance>()
const pwdForm = reactive({ password: '', confirmPassword: '' })
const pwdRules = {
  password: [{ required: true, min: 6, message: '密码至少 6 位', trigger: 'blur' }],
  confirmPassword: [
    { required: true, message: '请再次输入新密码', trigger: 'blur' },
    {
      validator: (_rule: unknown, value: string, callback: (e?: Error) => void) => {
        if (value !== pwdForm.password) callback(new Error('两次输入的密码不一致'))
        else callback()
      },
      trigger: 'blur'
    }
  ]
}

function openPasswordDialog(row: SysUser) {
  pwdTarget.value = row
  pwdForm.password = ''
  pwdForm.confirmPassword = ''
  pwdFormRef.value?.clearValidate()
  pwdDialogVisible.value = true
}

async function submitPassword() {
  try {
    await pwdFormRef.value?.validate()
  } catch {
    return
  }
  if (!pwdTarget.value) return
  pwdSubmitting.value = true
  try {
    await userApi.resetPassword(pwdTarget.value.id, pwdForm.password)
    ElMessage.success('密码已重置')
    pwdDialogVisible.value = false
  } finally {
    pwdSubmitting.value = false
  }
}

onMounted(fetchList)
</script>
