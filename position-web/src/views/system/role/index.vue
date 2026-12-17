<template>
  <div class="flex h-full min-h-0 flex-col gap-4">
    <div class="flex shrink-0 items-center justify-between">
      <div>
        <h2 class="text-[18px] font-semibold text-[#0f172a]">角色管理</h2>
        <p class="mt-1 text-[13px] text-[#64748b]">
          管理角色及其权限、所属用户，角色是权限分配的核心载体
        </p>
      </div>
      <el-tag type="info" effect="plain" round>共 {{ total }} 个角色</el-tag>
    </div>

    <section
      class="flex min-h-0 flex-1 flex-col overflow-hidden rounded-xl border border-[#eef2f7] bg-white shadow-[0_2px_10px_rgba(15,23,42,0.04)]"
    >
      <!-- 搜索栏 -->
      <div
        class="flex flex-wrap items-center gap-x-4 gap-y-3 border-b border-[#eef2f7] px-[18px] py-3.5"
      >
        <el-input
          v-model="query.roleName"
          placeholder="角色名称"
          clearable
          class="w-[160px]!"
          :prefix-icon="Search"
          @keyup.enter="handleSearch"
        />
        <el-input
          v-model="query.roleCode"
          placeholder="角色标识"
          clearable
          class="w-[150px]!"
          @keyup.enter="handleSearch"
        />
        <el-select v-model="query.status" placeholder="全部状态" clearable class="w-[120px]!">
          <el-option label="正常" :value="1" />
          <el-option label="停用" :value="0" />
        </el-select>
        <el-button :icon="Search" @click="handleSearch">查询</el-button>
        <el-button :icon="RefreshLeft" @click="handleReset">重置</el-button>
        <el-button type="primary" :icon="Plus" @click="openDialog()">新增角色</el-button>
      </div>

      <!-- 表格 -->
      <div class="min-h-0 flex-1 px-[18px] py-3">
        <el-table v-loading="loading" :data="list" height="100%" stripe empty-text="暂无角色">
          <el-table-column prop="roleName" label="角色名称" min-width="150">
            <template #default="{ row }">
              <div class="flex items-center gap-2">
                <span class="font-medium text-[#0f172a]">{{ row.roleName }}</span>
                <el-tag
                  v-if="row.roleCode === 'SUPER_ADMIN'"
                  type="danger"
                  effect="plain"
                  size="small"
                  >内置</el-tag
                >
              </div>
            </template>
          </el-table-column>
          <el-table-column prop="roleCode" label="角色标识" width="160">
            <template #default="{ row }">
              <code class="rounded bg-[#f1f5f9] px-1.5 py-0.5 text-[12px] text-[#334155]">{{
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
                size="small"
                @change="(val: boolean) => handleToggleStatus(row, val)"
              />
            </template>
          </el-table-column>
          <el-table-column prop="remark" label="备注" min-width="180" show-overflow-tooltip>
            <template #default="{ row }">
              <span class="text-[12px] text-[#64748b]">{{ row.remark || '-' }}</span>
            </template>
          </el-table-column>
          <el-table-column prop="createdAt" label="创建时间" width="160">
            <template #default="{ row }">
              <span class="text-[12px] text-[#64748b]">{{ row.createdAt || '-' }}</span>
            </template>
          </el-table-column>
          <el-table-column label="操作" width="270" fixed="right" align="center">
            <template #default="{ row }">
              <el-button link type="primary" :icon="Edit" @click="openDialog(row)">编辑</el-button>
              <el-button link type="success" :icon="Lock" @click="openPermissionDrawer(row)"
                >权限</el-button
              >
              <el-button link type="warning" :icon="User" @click="openUserDrawer(row)"
                >用户</el-button
              >
              <el-popconfirm
                v-if="row.roleCode !== 'SUPER_ADMIN'"
                title="确认删除该角色？"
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

    <!-- 角色表单 -->
    <el-dialog
      v-model="dialogVisible"
      :title="formMode === 'create' ? '新增角色' : '编辑角色'"
      width="500px"
      destroy-on-close
    >
      <el-form ref="formRef" :model="form" :rules="rules" label-width="90px">
        <el-form-item label="角色名称" prop="roleName">
          <el-input v-model="form.roleName" placeholder="如：运维人员" maxlength="64" />
        </el-form-item>
        <el-form-item label="角色标识" prop="roleCode">
          <el-input
            v-model="form.roleCode"
            placeholder="如：OPERATOR（大写字母/数字/下划线）"
            maxlength="64"
            :disabled="form.roleCode === 'SUPER_ADMIN'"
          />
        </el-form-item>
        <el-form-item label="排序">
          <el-input-number v-model="form.sort" :min="0" :max="9999" />
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="form.status" class="w-full!">
            <el-option label="正常" :value="1" />
            <el-option label="停用" :value="0" />
          </el-select>
        </el-form-item>
        <el-form-item label="备注">
          <el-input
            v-model="form.remark"
            type="textarea"
            :rows="2"
            maxlength="255"
            placeholder="选填"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submit">确定</el-button>
      </template>
    </el-dialog>

    <!-- 分配权限抽屉 -->
    <el-drawer
      v-model="permDrawerVisible"
      :title="`分配权限 - ${permRole?.roleName ?? ''}`"
      size="420px"
    >
      <div class="mb-3 flex items-center justify-between">
        <span class="text-[13px] text-[#64748b]">勾选该角色可访问的菜单与操作权限</span>
        <el-button link type="primary" @click="toggleCheckAll">全选/取消</el-button>
      </div>
      <el-tree
        ref="permTreeRef"
        :data="permTree"
        :props="treeProps"
        show-checkbox
        node-key="id"
        :default-expand-all="true"
        :check-strictly="false"
        class="mb-4"
      />
      <div class="flex justify-end gap-2">
        <el-button @click="permDrawerVisible = false">取消</el-button>
        <el-button type="primary" :loading="permSubmitting" @click="submitPermissions"
          >保存权限</el-button
        >
      </div>
    </el-drawer>

    <!-- 分配用户抽屉 -->
    <el-drawer
      v-model="userDrawerVisible"
      :title="`分配用户 - ${userRole?.roleName ?? ''}`"
      size="520px"
    >
      <el-transfer
        v-model="selectedUserIds"
        :data="userOptions"
        :titles="['可选用户', '已选用户']"
        :props="{ key: 'id', label: 'label' }"
        filterable
        filter-placeholder="搜索用户"
        class="mb-4"
      />
      <div class="flex justify-end gap-2">
        <el-button @click="userDrawerVisible = false">取消</el-button>
        <el-button type="primary" :loading="userSubmitting" @click="submitUsers"
          >保存用户</el-button
        >
      </div>
    </el-drawer>
  </div>
</template>

<script setup lang="ts">
import { Delete, Edit, Lock, User } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import type { FormInstance } from 'element-plus'
import {
  roleApi,
  userApi,
  type PermissionNode,
  type Role,
  type RoleQuery,
  type RoleSaveData
} from '@/api'

const query = reactive<RoleQuery>({ roleName: '', roleCode: '', status: undefined })
const list = ref<Role[]>([])
const loading = ref(false)
const pageNum = ref(1)
const pageSize = ref(10)
const total = ref(0)

async function fetchList() {
  loading.value = true
  try {
    const res = await roleApi.page({
      roleName: query.roleName?.trim() || undefined,
      roleCode: query.roleCode?.trim() || undefined,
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
  query.roleName = ''
  query.roleCode = ''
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
const form = reactive<RoleSaveData>({ roleName: '', roleCode: '', sort: 0, status: 1, remark: '' })
const rules = {
  roleName: [{ required: true, message: '请输入角色名称', trigger: 'blur' }],
  roleCode: [
    { required: true, message: '请输入角色标识', trigger: 'blur' },
    { pattern: /^[A-Za-z0-9_]+$/, message: '只能字母、数字、下划线（自动转大写）', trigger: 'blur' }
  ]
}

function openDialog(row?: Role) {
  formMode.value = row ? 'edit' : 'create'
  form.id = row?.id
  form.roleName = row?.roleName ?? ''
  form.roleCode = row?.roleCode ?? ''
  form.sort = row?.sort ?? 0
  form.status = row?.status ?? 1
  form.remark = row?.remark ?? ''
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
      await roleApi.create(form)
      ElMessage.success('新增成功')
    } else {
      await roleApi.update(form.id!, form)
      ElMessage.success('修改成功')
    }
    dialogVisible.value = false
    await fetchList()
  } finally {
    submitting.value = false
  }
}

async function handleDelete(id: number) {
  await roleApi.remove(id)
  ElMessage.success('删除成功')
  await fetchList()
}

async function handleToggleStatus(row: Role, val: boolean) {
  const target = val ? 1 : 0
  try {
    await roleApi.changeStatus(row.id, target)
    row.status = target
    ElMessage.success(target === 1 ? '已启用' : '已停用')
  } catch {
    await fetchList()
  }
}

// ---------- 分配权限 ----------
interface TreeNode {
  id: number
  label: string
  children?: TreeNode[]
}
const permDrawerVisible = ref(false)
const permSubmitting = ref(false)
const permRole = ref<Role | null>(null)
const permTreeRef = ref()
const permTree = ref<TreeNode[]>([])
const allPermIds = ref<number[]>([])
const treeProps = { children: 'children', label: 'label' }

function buildTree(nodes: PermissionNode[]): TreeNode[] {
  const map = new Map<number, TreeNode>()
  nodes.forEach(n => map.set(n.id, { id: n.id, label: n.permName }))
  const roots: TreeNode[] = []
  nodes.forEach(n => {
    const node = map.get(n.id)!
    if (n.parentId && n.parentId !== 0 && map.has(n.parentId)) {
      const parent = map.get(n.parentId)!
      ;(parent.children ||= []).push(node)
    } else {
      roots.push(node)
    }
  })
  return roots
}

async function openPermissionDrawer(row: Role) {
  permRole.value = row
  permDrawerVisible.value = true
  permTree.value = []
  try {
    const nodes = await roleApi.listPermissions()
    permTree.value = buildTree(nodes)
    allPermIds.value = nodes.map(n => n.id)
    const checked = await roleApi.getPermissionIds(row.id)
    await nextTick()
    permTreeRef.value?.setCheckedKeys(checked)
  } catch {
    permTree.value = []
  }
}

function toggleCheckAll() {
  const tree = permTreeRef.value
  if (!tree) return
  const currentlyChecked = tree.getCheckedKeys().length
  tree.setCheckedKeys(currentlyChecked ? [] : allPermIds.value)
}

async function submitPermissions() {
  if (!permRole.value || !permTreeRef.value) return
  permSubmitting.value = true
  try {
    // 提交全选 + 半选的父节点，保证父菜单权限也写入（后端按全量覆盖）
    const ids = [
      ...(permTreeRef.value.getCheckedKeys() as number[]),
      ...(permTreeRef.value.getHalfCheckedKeys() as number[])
    ]
    await roleApi.assignPermissions(permRole.value.id, { ids })
    ElMessage.success('权限已保存')
    permDrawerVisible.value = false
  } finally {
    permSubmitting.value = false
  }
}

// ---------- 分配用户 ----------
interface UserOption {
  id: number
  label: string
}
const userDrawerVisible = ref(false)
const userSubmitting = ref(false)
const userRole = ref<Role | null>(null)
const userOptions = ref<UserOption[]>([])
const selectedUserIds = ref<number[]>([])

async function openUserDrawer(row: Role) {
  userRole.value = row
  userDrawerVisible.value = true
  try {
    const [userPage, assigned] = await Promise.all([
      userApi.page({ pageNum: 1, pageSize: 100 }),
      roleApi.getUserIds(row.id)
    ])
    userOptions.value = (userPage.records || []).map(u => ({
      id: u.id,
      label: `${u.username}${u.nickname ? `（${u.nickname}）` : ''}`
    }))
    selectedUserIds.value = assigned
  } catch {
    userOptions.value = []
    selectedUserIds.value = []
  }
}

async function submitUsers() {
  if (!userRole.value) return
  userSubmitting.value = true
  try {
    await roleApi.assignUsers(userRole.value.id, selectedUserIds.value)
    ElMessage.success('用户已保存')
    userDrawerVisible.value = false
  } finally {
    userSubmitting.value = false
  }
}

onMounted(fetchList)
</script>
