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
                @change="(val: boolean) => toggleStatus(row, val)"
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
              <el-button link type="primary" @click="openDialog(row)">编辑</el-button>
              <el-button link type="success" @click="openPermissionDrawer(row)">权限</el-button>
              <el-button link type="warning" @click="openUserDrawer(row)">用户</el-button>
              <el-popconfirm
                v-if="row.roleCode !== 'SUPER_ADMIN'"
                title="确认删除该角色？"
                width="160"
                @confirm="remove(row.id)"
              >
                <template #reference>
                  <el-button link type="danger">删除</el-button>
                </template>
              </el-popconfirm>
            </template>
          </el-table-column>
        </el-table>
      </div>

      <div class="mt-4 flex shrink-0 justify-end">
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
import { ElMessage } from 'element-plus'
import type { FormInstance } from 'element-plus'
import { roleApi, userApi } from '@/api'
import { useSystemRoleStore } from '@/stores/systemRole'
import type { PermissionNode, Role, RoleSaveData, TreeNode, UserOption } from '@/types'

const store = useSystemRoleStore()

const { query, list, loading, pageNum, pageSize, total } = storeToRefs(store)
const { search, reset, changePageSize, changePage, toggleStatus, remove } = store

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

const openDialog = (row?: Role) => {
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

const submit = async () => {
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
    await store.fetchList()
  } finally {
    submitting.value = false
  }
}

// ---------- 分配权限 ----------
const permDrawerVisible = ref(false)
const permSubmitting = ref(false)
const permRole = ref<Role | null>(null)
const permTreeRef = ref()
const permTree = ref<TreeNode[]>([])
const allPermIds = ref<number[]>([])
const treeProps = { children: 'children', label: 'label' }

const buildTree = (nodes: PermissionNode[]): TreeNode[] => {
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

const openPermissionDrawer = async (row: Role) => {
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

const toggleCheckAll = () => {
  const tree = permTreeRef.value
  if (!tree) return
  const currentlyChecked = tree.getCheckedKeys().length
  tree.setCheckedKeys(currentlyChecked ? [] : allPermIds.value)
}

const submitPermissions = async () => {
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
const userDrawerVisible = ref(false)
const userSubmitting = ref(false)
const userRole = ref<Role | null>(null)
const userOptions = ref<UserOption[]>([])
const selectedUserIds = ref<number[]>([])

const openUserDrawer = async (row: Role) => {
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

const submitUsers = async () => {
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

onMounted(store.fetchList)
</script>
