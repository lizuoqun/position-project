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
          <el-table-column prop="permName" label="权限名称" min-width="220">
            <template #default="{ row }">
              <span class="font-medium text-[#0f172a]">{{ row.permName }}</span>
            </template>
          </el-table-column>
          <el-table-column label="类型" width="90" align="center">
            <template #default="{ row }">
              <el-tag :type="typeTag(row.permType)" effect="plain" size="small">{{
                typeLabel(row.permType)
              }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column label="权限标识" width="150">
            <template #default="{ row }">
              <code
                v-if="row.permCode"
                class="rounded bg-[#f1f5f9] px-1.5 py-0.5 text-[12px] text-[#334155]"
                >{{ row.permCode }}</code
              >
              <span v-else class="text-[12px] text-[#94a3b8]">-</span>
            </template>
          </el-table-column>
          <el-table-column label="路由路径" width="160">
            <template #default="{ row }">
              <span class="text-[12px] text-[#64748b]">{{ row.path || '-' }}</span>
            </template>
          </el-table-column>
          <el-table-column prop="sort" label="排序" width="70" align="center" />
          <el-table-column label="显示" width="80" align="center">
            <template #default="{ row }">
              <span
                class="text-[12px]"
                :class="row.visible === 1 ? 'text-[#16a34a]' : 'text-[#94a3b8]'"
                >{{ row.visible === 1 ? '显示' : '隐藏' }}</span
              >
            </template>
          </el-table-column>
          <el-table-column label="状态" width="90" align="center">
            <template #default="{ row }">
              <el-switch
                :model-value="row.status === 1"
                size="small"
                @change="(val: boolean) => toggleStatus(row, val)"
              />
            </template>
          </el-table-column>
          <el-table-column label="操作" width="240" fixed="right" align="center">
            <template #default="{ row }">
              <el-button link type="primary" @click="openCreate(row)">子级</el-button>
              <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
              <el-popconfirm title="确认删除该权限？" width="170" @confirm="remove(row.id)">
                <template #reference>
                  <el-button link type="danger">删除</el-button>
                </template>
              </el-popconfirm>
            </template>
          </el-table-column>
        </el-table>
      </div>
    </section>

    <!-- 权限表单 -->
    <el-dialog
      v-model="dialogVisible"
      :title="formMode === 'create' ? '新增权限' : '编辑权限'"
      width="560px"
      destroy-on-close
    >
      <el-form ref="formRef" :model="form" :rules="rules" label-width="90px">
        <el-form-item label="上级权限">
          <el-tree-select
            v-model="form.parentId"
            :data="parentOptions"
            :props="{ value: 'id', label: 'permName', children: 'children' }"
            check-strictly
            default-expand-all
            :render-after-expand="false"
            placeholder="顶级（无上级）"
            class="w-full!"
          />
        </el-form-item>
        <el-form-item label="权限名称" prop="permName">
          <el-input v-model="form.permName" placeholder="如：设备列表" maxlength="64" />
        </el-form-item>
        <el-form-item label="权限类型" prop="permType">
          <el-radio-group v-model="form.permType">
            <el-radio-button :value="1">目录</el-radio-button>
            <el-radio-button :value="2">菜单</el-radio-button>
            <el-radio-button :value="3">按钮</el-radio-button>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="权限标识">
          <el-input
            v-model="form.permCode"
            placeholder="如：device:add（菜单/按钮填写）"
            maxlength="128"
          />
        </el-form-item>
        <el-form-item label="路由路径">
          <el-input v-model="form.path" placeholder="如：/device/list（目录/菜单填写）" />
        </el-form-item>
        <el-form-item label="组件路径">
          <el-input v-model="form.component" placeholder="选填，前端组件路径" />
        </el-form-item>
        <el-form-item label="菜单图标">
          <el-input v-model="form.icon" placeholder="选填，如：device" maxlength="64" />
        </el-form-item>
        <el-form-item label="排序">
          <el-input-number v-model="form.sort" :min="0" :max="9999" />
        </el-form-item>
        <el-form-item label="是否显示">
          <el-switch v-model="form.visible" :active-value="1" :inactive-value="0" />
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="form.status" class="w-full!">
            <el-option label="正常" :value="1" />
            <el-option label="停用" :value="0" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submit">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ElMessage } from 'element-plus'
import type { FormInstance } from 'element-plus'
import { permissionApi } from '@/api'
import { useSystemPermissionStore } from '@/stores/systemPermission'
import type { PermissionSaveData, PermTreeNode, SysPermission } from '@/types'

const store = useSystemPermissionStore()

const { query, tree, tableKey, displayTree, loading } = storeToRefs(store)
const { search, reset, typeLabel, typeTag, remove, toggleStatus } = store

// ---------- 新增 / 编辑 ----------
const dialogVisible = ref(false)
const formMode = ref<'create' | 'edit'>('create')
const submitting = ref(false)
const formRef = ref<FormInstance>()
const form = reactive<PermissionSaveData>({
  parentId: 0,
  permName: '',
  permType: 1,
  permCode: '',
  path: '',
  component: '',
  icon: '',
  sort: 0,
  visible: 1,
  status: 1
})

const rules = {
  permName: [{ required: true, message: '请输入权限名称', trigger: 'blur' }],
  permType: [{ required: true, message: '请选择权限类型', trigger: 'change' }]
}

const removeSubtree = (nodes: PermTreeNode[], id: number): PermTreeNode[] =>
  nodes
    .filter(n => n.id !== id)
    .map(n => ({
      ...n,
      children: n.children ? removeSubtree(n.children, id) : undefined
    }))

/** 上级权限选项：顶级节点 + 整棵权限树（编辑时排除自身及子孙，避免成环） */
const parentOptions = computed(() => {
  let nodes = tree.value
  if (formMode.value === 'edit' && form.id != null) {
    nodes = removeSubtree(nodes, form.id)
  }
  return [{ id: 0, permName: '顶级（无上级）', children: nodes }]
})

const resetForm = () => {
  form.id = undefined
  form.parentId = 0
  form.permName = ''
  form.permType = 1
  form.permCode = ''
  form.path = ''
  form.component = ''
  form.icon = ''
  form.sort = 0
  form.visible = 1
  form.status = 1
}

const openCreate = (parent?: PermTreeNode) => {
  formMode.value = 'create'
  resetForm()
  if (parent) {
    form.parentId = parent.id
    // 目录下默认建菜单，菜单下默认建按钮，方便连续录入
    form.permType = parent.permType === 1 ? 2 : 3
  }
  formRef.value?.clearValidate()
  dialogVisible.value = true
}

const openEdit = (row: SysPermission) => {
  formMode.value = 'edit'
  resetForm()
  form.id = row.id
  form.parentId = row.parentId ?? 0
  form.permName = row.permName
  form.permType = row.permType
  form.permCode = row.permCode ?? ''
  form.path = row.path ?? ''
  form.component = row.component ?? ''
  form.icon = row.icon ?? ''
  form.sort = row.sort ?? 0
  form.visible = row.visible ?? 1
  form.status = row.status ?? 1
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
      await permissionApi.create(form)
      ElMessage.success('新增成功')
    } else {
      await permissionApi.update(form.id!, form)
      ElMessage.success('修改成功')
    }
    dialogVisible.value = false
    await store.fetchList()
  } finally {
    submitting.value = false
  }
}

onMounted(store.fetchList)
</script>
