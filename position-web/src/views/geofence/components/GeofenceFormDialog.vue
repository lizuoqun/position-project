<template>
  <el-dialog
    v-model="visible"
    :title="geofence ? '编辑围栏' : '新增围栏'"
    width="620px"
    destroy-on-close
  >
    <el-form ref="formRef" :model="form" :rules="rules" label-width="100px">
      <el-form-item label="围栏名称" prop="fenceName">
        <el-input v-model="form.fenceName" placeholder="请输入围栏名称" maxlength="128" />
      </el-form-item>
      <el-form-item v-if="isAdmin" label="所属用户" prop="userId">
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
      <el-form-item label="颜色" prop="color">
        <el-color-picker v-model="form.color" :predefine="COLOR_PRESETS" />
        <el-button link type="primary" class="ml-3" @click="form.color = DEFAULT_COLOR">
          恢复默认
        </el-button>
        <span class="ml-3 text-[#94a3b8]">用于实时监控地图展示</span>
      </el-form-item>
      <el-form-item label="状态">
        <el-switch v-model="form.status" :active-value="1" :inactive-value="0" />
        <span class="ml-3 text-[#94a3b8]">停用后该围栏不参与告警判断</span>
      </el-form-item>
      <el-form-item label="备注" prop="remark">
        <el-input
          v-model="form.remark"
          type="textarea"
          :rows="3"
          maxlength="500"
          show-word-limit
          placeholder="请输入备注信息"
        />
      </el-form-item>
    </el-form>
    <template #footer>
      <el-button @click="visible = false">取消</el-button>
      <el-button type="primary" :loading="submitting" @click="submit">确定</el-button>
    </template>
  </el-dialog>
</template>

<script setup lang="ts">
import { ElMessage } from 'element-plus'
import type { FormInstance } from 'element-plus'
import { geofenceApi } from '@/api'
import { useUserStore } from '@/stores/user'
import type { FencePoint, Geofence, GeofenceSaveData } from '@/types'
import { ALERT_TYPES, COLOR_PRESETS, DEFAULT_COLOR } from '../geofenceMeta'

const props = defineProps<{
  /** 传入围栏为编辑，空为新增 */
  geofence: Geofence | null
  userOptions: { id: number; label: string }[]
}>()
const visible = defineModel<boolean>({ required: true })
const emit = defineEmits<{ success: [] }>()

const userStore = useUserStore()
const isAdmin = computed(() => userStore.isAdmin)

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
  status: 1,
  color: DEFAULT_COLOR,
  remark: ''
})
const polygonPoints = reactive<FencePoint[]>([])

const rules = {
  fenceName: [{ required: true, message: '请输入围栏名称', trigger: 'blur' }],
  userId: [
    {
      validator: (_rule: unknown, value: number | undefined, callback: (e?: Error) => void) => {
        if (isAdmin.value && !value) {
          callback(new Error('请选择所属用户'))
        } else {
          callback()
        }
      },
      trigger: 'change'
    }
  ],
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

const fillForm = (geofence: Geofence | null) => {
  form.id = geofence?.id
  form.fenceName = geofence?.fenceName ?? ''
  form.userId = geofence?.userId ?? props.userOptions[0]?.id ?? userStore.userInfo.id ?? 0
  form.fenceType = geofence?.fenceType ?? 1
  form.centerLng = geofence?.centerLng ?? undefined
  form.centerLat = geofence?.centerLat ?? undefined
  form.radius = geofence?.radius ?? 100
  form.alertType = geofence?.alertType ?? 3
  form.status = geofence?.status ?? 1
  form.color = geofence?.color || DEFAULT_COLOR
  form.remark = geofence?.remark ?? ''

  polygonPoints.splice(0, polygonPoints.length)
  if (geofence?.fenceType === 2 && geofence.points) {
    try {
      const parsed = JSON.parse(geofence.points)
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
}

watch(visible, val => {
  if (!val) return
  fillForm(props.geofence)
  nextTick(() => formRef.value?.clearValidate())
})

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
      status: form.status,
      color: form.color || DEFAULT_COLOR,
      remark: form.remark?.trim() || undefined
    }
    if (props.geofence) {
      await geofenceApi.update(props.geofence.id, payload)
      ElMessage.success('修改成功')
    } else {
      await geofenceApi.create(payload)
      ElMessage.success('新增成功')
    }
    visible.value = false
    emit('success')
  } finally {
    submitting.value = false
  }
}
</script>
