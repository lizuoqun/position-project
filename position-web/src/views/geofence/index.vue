<template>
  <div class="flex h-full min-h-0 flex-col gap-4">
    <!-- 搜索栏 -->
    <section
      class="rounded-xl border border-[#eef2f7] bg-white px-[18px] py-4 shadow-[0_2px_10px_rgba(15,23,42,0.04)]"
    >
      <el-form
        :inline="true"
        :model="query"
        class="flex flex-wrap items-center gap-x-4 gap-y-3 [&_.el-form-item]:m-0!"
        @submit.prevent="search"
      >
        <el-form-item label="围栏名称">
          <el-input
            v-model="query.keyword"
            placeholder="请输入围栏名称"
            clearable
            class="w-[170px]!"
            @keyup.enter="search"
          />
        </el-form-item>
        <el-form-item label="类型">
          <el-select v-model="query.fenceType" placeholder="全部" clearable class="w-[120px]!">
            <el-option
              v-for="item in FENCE_TYPES"
              :key="item.value"
              :label="item.label"
              :value="item.value"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="query.status" placeholder="全部" clearable class="w-[120px]!">
            <el-option label="启用" :value="1" />
            <el-option label="停用" :value="0" />
          </el-select>
        </el-form-item>
        <el-form-item label="所属用户">
          <el-select
            v-model="query.userId"
            placeholder="全部"
            clearable
            filterable
            class="w-[150px]!"
          >
            <el-option
              v-for="user in userOptions"
              :key="user.id"
              :label="user.label"
              :value="user.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="search()">查询</el-button>
          <el-button @click="reset()">重置</el-button>
          <el-button type="primary" @click="openDialog()">新增围栏</el-button>
        </el-form-item>
      </el-form>
    </section>

    <!-- 表格 -->
    <section
      class="flex min-h-0 flex-1 flex-col overflow-hidden rounded-xl border border-[#eef2f7] bg-white shadow-[0_2px_10px_rgba(15,23,42,0.04)]"
    >
      <div class="min-h-0 flex-1 px-[18px] py-3">
        <el-table v-loading="loading" :data="list" height="100%" stripe empty-text="暂无围栏数据">
          <el-table-column
            type="index"
            :index="rowIndex(pageNum, pageSize)"
            label="序号"
            width="70"
            align="center"
          />
          <el-table-column prop="id" label="ID" width="70" align="center" />
          <el-table-column prop="fenceName" label="围栏名称" min-width="150" show-overflow-tooltip>
            <template #default="{ row }">
              <span class="font-medium text-[#0f172a]">{{ row.fenceName }}</span>
            </template>
          </el-table-column>
          <el-table-column prop="fenceType" label="类型" width="90" align="center">
            <template #default="{ row }">
              <el-tag :type="fenceTypeTag(row.fenceType)" effect="light">
                {{ fenceTypeLabel(row.fenceType) }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column label="范围" min-width="210">
            <template #default="{ row }">
              <span v-if="row.fenceType === 1" class="text-[#475569]">
                圆心 ({{ row.centerLng }}, {{ row.centerLat }}) · {{ row.radius }} 米
              </span>
              <span v-else class="text-[#475569]"> {{ pointCount(row.points) }} 个顶点 </span>
            </template>
          </el-table-column>
          <el-table-column prop="userName" label="所属用户" width="120" />
          <el-table-column prop="alertType" label="告警方式" width="100" align="center">
            <template #default="{ row }">
              <el-tag :type="alertTypeTag(row.alertType)" effect="light">
                {{ alertTypeLabel(row.alertType) }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column label="状态" width="90" align="center">
            <template #default="{ row }">
              <el-switch
                :model-value="row.status === 1"
                :loading="statusLoadingId === row.id"
                @change="(val: boolean | string | number) => changeStatus(row, val)"
              />
            </template>
          </el-table-column>
          <el-table-column prop="createdAt" label="创建时间" width="165">
            <template #default="{ row }">
              <span class="text-[#94a3b8]">{{ formatTime(row.createdAt) }}</span>
            </template>
          </el-table-column>
          <el-table-column label="操作" width="130" fixed="right" align="center">
            <template #default="{ row }">
              <el-button link type="primary" @click="openDialog(row)">编辑</el-button>
              <el-popconfirm title="确认删除该围栏？" width="150" @confirm="remove(row.id)">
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
          :page-sizes="[20, 50, 100]"
          layout="total, sizes, prev, pager, next, jumper"
          background
          @size-change="changePageSize"
          @current-change="changePage"
        />
      </div>
    </section>

    <!-- 新增 / 编辑弹窗 -->
    <el-dialog
      v-model="dialogVisible"
      :title="formMode === 'create' ? '新增围栏' : '编辑围栏'"
      width="620px"
      destroy-on-close
    >
      <el-form ref="formRef" :model="form" :rules="rules" label-width="100px">
        <el-form-item label="围栏名称" prop="fenceName">
          <el-input v-model="form.fenceName" placeholder="请输入围栏名称" maxlength="128" />
        </el-form-item>
        <el-form-item label="所属用户" prop="userId">
          <el-select v-model="form.userId" placeholder="请选择所属用户" filterable class="w-full!">
            <el-option
              v-for="user in userOptions"
              :key="user.id"
              :label="user.label"
              :value="user.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="围栏类型" prop="fenceType">
          <el-radio-group v-model="form.fenceType" @change="onFenceTypeChange">
            <el-radio-button :value="1">圆形</el-radio-button>
            <el-radio-button :value="2">多边形</el-radio-button>
          </el-radio-group>
        </el-form-item>

        <!-- 圆形参数 -->
        <template v-if="form.fenceType === 1">
          <div class="mb-3 rounded-lg bg-[#f8fafc] px-3 py-2 text-[#64748b]">
            圆形围栏由圆心坐标和半径确定，坐标采用 WGS84。
          </div>
          <el-form-item label="圆心经度" prop="centerLng">
            <el-input-number
              v-model="form.centerLng"
              :min="-180"
              :max="180"
              :precision="7"
              :step="0.0001"
              class="w-full!"
              controls-position="right"
              placeholder="如：121.4737000"
            />
          </el-form-item>
          <el-form-item label="圆心纬度" prop="centerLat">
            <el-input-number
              v-model="form.centerLat"
              :min="-90"
              :max="90"
              :precision="7"
              :step="0.0001"
              class="w-full!"
              controls-position="right"
              placeholder="如：31.2304000"
            />
          </el-form-item>
          <el-form-item label="半径(米)" prop="radius">
            <el-input-number
              v-model="form.radius"
              :min="1"
              :max="1000000"
              :step="10"
              class="w-full!"
              controls-position="right"
            />
          </el-form-item>
        </template>

        <!-- 多边形参数 -->
        <template v-else>
          <div class="mb-3 flex items-center justify-between rounded-lg bg-[#f8fafc] px-3 py-2">
            <span class="text-[#64748b]">按顺序填写顶点坐标，至少 3 个点（WGS84）</span>
            <el-button type="primary" link @click="addPoint">+ 添加顶点</el-button>
          </div>
          <div class="max-h-[220px] overflow-auto pr-1">
            <div
              v-for="(point, index) in polygonPoints"
              :key="index"
              class="mb-2 flex items-center gap-2"
            >
              <span class="w-[52px] shrink-0 text-[#94a3b8]">点 {{ index + 1 }}</span>
              <el-input-number
                v-model="point.lng"
                :min="-180"
                :max="180"
                :precision="7"
                :step="0.0001"
                class="flex-1!"
                controls-position="right"
                placeholder="经度"
              />
              <el-input-number
                v-model="point.lat"
                :min="-90"
                :max="90"
                :precision="7"
                :step="0.0001"
                class="flex-1!"
                controls-position="right"
                placeholder="纬度"
              />
              <el-button link type="danger" @click="removePoint(index)">删除</el-button>
            </div>
            <el-empty v-if="!polygonPoints.length" description="暂无顶点" :image-size="48" />
          </div>
        </template>

        <el-form-item label="告警方式" prop="alertType">
          <el-select v-model="form.alertType" class="w-full!">
            <el-option
              v-for="item in ALERT_TYPES"
              :key="item.value"
              :label="item.label"
              :value="item.value"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="状态">
          <el-switch v-model="form.status" :active-value="1" :inactive-value="0" />
          <span class="ml-3 text-[#94a3b8]">停用后该围栏不参与告警判断</span>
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
import { geofenceApi, userApi } from '@/api'
import type { FencePoint, Geofence, GeofenceQuery, GeofenceSaveData, SysUser } from '@/types'
import { rowIndex } from '@/utils/table'

const FENCE_TYPES = [
  { value: 1, label: '圆形' },
  { value: 2, label: '多边形' }
]
const ALERT_TYPES = [
  { value: 1, label: '进入时告警' },
  { value: 2, label: '离开时告警' },
  { value: 3, label: '进出都告警' }
]

const query = reactive<GeofenceQuery>({
  keyword: '',
  fenceType: undefined,
  status: undefined,
  userId: undefined
})
const list = ref<Geofence[]>([])
const loading = ref(false)
const pageNum = ref(1)
const pageSize = ref(20)
const total = ref(0)
const statusLoadingId = ref<number | null>(null)

const userOptions = ref<{ id: number; label: string }[]>([])

const loadUsers = async () => {
  try {
    const res = await userApi.page({ pageNum: 1, pageSize: 100 })
    userOptions.value = (res.records || []).map((u: SysUser) => ({
      id: u.id,
      label: u.nickname ? `${u.nickname}（${u.username}）` : u.username
    }))
  } catch {
    userOptions.value = []
  }
}

const fetchList = async () => {
  loading.value = true
  try {
    const res = await geofenceApi.page({
      ...query,
      pageNum: pageNum.value,
      pageSize: pageSize.value
    })
    list.value = res.records || []
    total.value = res.total || 0
  } finally {
    loading.value = false
  }
}

const search = () => {
  pageNum.value = 1
  fetchList()
}
const reset = () => {
  query.keyword = ''
  query.fenceType = undefined
  query.status = undefined
  query.userId = undefined
  pageNum.value = 1
  fetchList()
}
const changePageSize = () => {
  pageNum.value = 1
  fetchList()
}
const changePage = () => fetchList()

const changeStatus = async (row: Geofence, val: boolean | string | number) => {
  const status = val ? 1 : 0
  statusLoadingId.value = row.id
  try {
    await geofenceApi.changeStatus(row.id, status)
    ElMessage.success(status === 1 ? '已启用' : '已停用')
    row.status = status
  } finally {
    statusLoadingId.value = null
  }
}

const remove = async (id: number) => {
  await geofenceApi.remove(id)
  ElMessage.success('删除成功')
  if (list.value.length === 1 && pageNum.value > 1) {
    pageNum.value -= 1
  }
  fetchList()
}

// ---------- 表单 ----------
const dialogVisible = ref(false)
const formMode = ref<'create' | 'edit'>('create')
const submitting = ref(false)
const formRef = ref<FormInstance>()
const form = reactive<GeofenceSaveData>({
  fenceName: '',
  userId: 0,
  fenceType: 1,
  centerLng: undefined,
  centerLat: undefined,
  radius: 100,
  points: undefined,
  alertType: 3,
  status: 1
})
const polygonPoints = reactive<FencePoint[]>([])

const rules = {
  fenceName: [{ required: true, message: '请输入围栏名称', trigger: 'blur' }],
  userId: [{ required: true, message: '请选择所属用户', trigger: 'change' }],
  fenceType: [{ required: true, message: '请选择围栏类型', trigger: 'change' }],
  centerLng: [
    {
      validator: (_rule: unknown, value: number | undefined, callback: (e?: Error) => void) => {
        if (form.fenceType === 1 && (value === undefined || value === null)) {
          callback(new Error('请输入圆心经度'))
        } else {
          callback()
        }
      },
      trigger: 'blur'
    }
  ],
  centerLat: [
    {
      validator: (_rule: unknown, value: number | undefined, callback: (e?: Error) => void) => {
        if (form.fenceType === 1 && (value === undefined || value === null)) {
          callback(new Error('请输入圆心纬度'))
        } else {
          callback()
        }
      },
      trigger: 'blur'
    }
  ],
  radius: [
    {
      validator: (_rule: unknown, value: number | undefined, callback: (e?: Error) => void) => {
        if (form.fenceType === 1 && (!value || value <= 0)) {
          callback(new Error('请输入大于0的半径'))
        } else {
          callback()
        }
      },
      trigger: 'blur'
    }
  ],
  alertType: [{ required: true, message: '请选择告警方式', trigger: 'change' }]
}

const onFenceTypeChange = () => {
  formRef.value?.clearValidate()
}

const addPoint = () => {
  polygonPoints.push({ lng: 0, lat: 0 })
}
const removePoint = (index: number) => {
  polygonPoints.splice(index, 1)
}

const openDialog = (row?: Geofence) => {
  formMode.value = row ? 'edit' : 'create'
  form.id = row?.id
  form.fenceName = row?.fenceName ?? ''
  form.userId = row?.userId ?? userOptions.value[0]?.id ?? 0
  form.fenceType = row?.fenceType ?? 1
  form.centerLng = row?.centerLng ?? undefined
  form.centerLat = row?.centerLat ?? undefined
  form.radius = row?.radius ?? 100
  form.alertType = row?.alertType ?? 3
  form.status = row?.status ?? 1

  polygonPoints.splice(0, polygonPoints.length)
  if (row?.fenceType === 2 && row.points) {
    try {
      const parsed = JSON.parse(row.points)
      if (Array.isArray(parsed)) {
        parsed.forEach((p: { lng?: number; lat?: number }) => {
          polygonPoints.push({
            lng: Number(p.lng) || 0,
            lat: Number(p.lat) || 0
          })
        })
      }
    } catch {
      polygonPoints.splice(0, polygonPoints.length)
    }
  }
  form.points = undefined

  formRef.value?.clearValidate()
  dialogVisible.value = true
}

const submit = async () => {
  try {
    await formRef.value?.validate()
  } catch {
    return
  }
  if (form.fenceType === 2) {
    if (polygonPoints.length < 3) {
      ElMessage.warning('多边形围栏至少需要 3 个顶点')
      return
    }
    form.points = JSON.stringify(
      polygonPoints.map(p => ({ lng: Number(p.lng), lat: Number(p.lat) }))
    )
  } else {
    form.points = undefined
  }

  submitting.value = true
  try {
    const payload: GeofenceSaveData = {
      fenceName: form.fenceName.trim(),
      userId: form.userId,
      fenceType: form.fenceType,
      centerLng: form.fenceType === 1 ? Number(form.centerLng) : undefined,
      centerLat: form.fenceType === 1 ? Number(form.centerLat) : undefined,
      radius: form.fenceType === 1 ? Number(form.radius) : undefined,
      points: form.points,
      alertType: form.alertType,
      status: form.status
    }
    if (formMode.value === 'create') {
      await geofenceApi.create(payload)
      ElMessage.success('新增成功')
    } else {
      await geofenceApi.update(form.id!, payload)
      ElMessage.success('修改成功')
    }
    dialogVisible.value = false
    fetchList()
  } finally {
    submitting.value = false
  }
}

// ---------- 展示辅助 ----------
const fenceTypeLabel = (type: number) => FENCE_TYPES.find(t => t.value === type)?.label ?? '-'
const fenceTypeTag = (type: number) => (type === 1 ? 'primary' : 'success')
const alertTypeLabel = (type: number) => ALERT_TYPES.find(t => t.value === type)?.label ?? '-'
const alertTypeTag = (type: number) => {
  if (type === 1) return 'primary'
  if (type === 2) return 'warning'
  return 'danger'
}
const pointCount = (points?: string) => {
  if (!points) return 0
  try {
    const arr = JSON.parse(points)
    return Array.isArray(arr) ? arr.length : 0
  } catch {
    return 0
  }
}
const formatTime = (value?: string) => (value ? value.replace('T', ' ').slice(0, 19) : '-')

onMounted(() => {
  loadUsers().then(fetchList)
})
</script>
