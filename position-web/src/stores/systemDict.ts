import { defineStore } from 'pinia'
import { computed, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { dictApi } from '@/api'
import type { DictData, DictDataQuery, DictType, TagType } from '@/types'

export const useSystemDictStore = defineStore('systemDict', () => {
  // ---------- 字典类型 ----------
  const allTypes = ref<DictType[]>([])
  const typesLoading = ref(false)
  const typeKeyword = ref('')
  const selectedTypeId = ref<number | null>(null)

  const filteredTypes = computed(() => {
    const keyword = typeKeyword.value.trim().toLowerCase()
    if (!keyword) return allTypes.value
    return allTypes.value.filter(
      item =>
        item.dictName.toLowerCase().includes(keyword) ||
        item.dictType.toLowerCase().includes(keyword)
    )
  })

  const selectedType = computed(
    () => allTypes.value.find(item => item.id === selectedTypeId.value) ?? null
  )

  const loadTypes = async () => {
    typesLoading.value = true
    try {
      allTypes.value = await dictApi.listAllTypes()
      if (!allTypes.value.some(item => item.id === selectedTypeId.value)) {
        selectedTypeId.value = allTypes.value[0]?.id ?? null
      }
    } catch {
      allTypes.value = []
    } finally {
      typesLoading.value = false
    }
  }

  const selectType = (item: DictType) => {
    selectedTypeId.value = item.id
    fetchList()
  }

  const deleteType = async (item: DictType) => {
    try {
      await ElMessageBox.confirm(
        `确认删除字典类型「${item.dictName}」？若其下还有字典项需先删除。`,
        '提示',
        { type: 'warning' }
      )
    } catch {
      return
    }
    await dictApi.deleteType(item.id)
    ElMessage.success('删除成功')
    if (selectedTypeId.value === item.id) selectedTypeId.value = null
    await loadTypes()
    if (selectedTypeId.value) fetchList()
  }

  // ---------- 字典项 ----------
  const query = reactive<{ dictLabel: string; status?: number }>({
    dictLabel: '',
    status: undefined
  })
  const list = ref<DictData[]>([])
  const dataLoading = ref(false)

  const cssClassToTagType = (cssClass?: string): TagType => {
    const allowed: TagType[] = ['primary', 'success', 'info', 'warning', 'danger']
    return cssClass && allowed.includes(cssClass as TagType) ? (cssClass as TagType) : 'info'
  }

  const buildQuery = (): DictDataQuery => ({
    dictType: selectedType.value!.dictType,
    dictLabel: query.dictLabel.trim() || undefined,
    status: query.status ?? undefined
  })

  const fetchList = async () => {
    if (!selectedType.value) {
      list.value = []
      return
    }
    dataLoading.value = true
    try {
      list.value = await dictApi.listDatas(buildQuery())
    } catch {
      list.value = []
    } finally {
      dataLoading.value = false
    }
  }

  const search = () => {
    fetchList()
  }

  const reset = () => {
    query.dictLabel = ''
    query.status = undefined
    search()
  }

  const deleteData = async (id: number) => {
    await dictApi.deleteData(id)
    ElMessage.success('删除成功')
    await fetchList()
  }

  return {
    allTypes,
    typesLoading,
    typeKeyword,
    filteredTypes,
    selectedTypeId,
    selectedType,
    loadTypes,
    selectType,
    deleteType,
    query,
    list,
    dataLoading,
    cssClassToTagType,
    fetchList,
    search,
    reset,
    deleteData
  }
})
