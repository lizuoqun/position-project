import type { TagType } from '@/types'

export const FENCE_TYPES = [
  { value: 1, label: '圆形' },
  { value: 2, label: '多边形' }
]
export const ALERT_TYPES = [
  { value: 1, label: '进入时告警' },
  { value: 2, label: '离开时告警' },
  { value: 3, label: '进出都告警' }
]
export const DEFAULT_COLOR = '#409EFF'
export const COLOR_PRESETS = [
  '#409EFF',
  '#67C23A',
  '#E6A23C',
  '#F56C6C',
  '#909399',
  '#722ED1',
  '#13C2C2',
  '#EB2F96'
]

export const fenceTypeLabel = (type: number) =>
  FENCE_TYPES.find(t => t.value === type)?.label ?? '-'
export const fenceTypeTag = (type: number): TagType => (type === 1 ? 'primary' : 'success')
export const alertTypeLabel = (type: number) =>
  ALERT_TYPES.find(t => t.value === type)?.label ?? '-'
export const alertTypeTag = (type: number): TagType => {
  if (type === 1) return 'primary'
  if (type === 2) return 'warning'
  return 'danger'
}
export const pointCount = (points?: string) => {
  if (!points) return 0
  try {
    const arr = JSON.parse(points)
    return Array.isArray(arr) ? arr.length : 0
  } catch {
    return 0
  }
}
export const formatTime = (value?: string) => (value ? value.replace('T', ' ').slice(0, 19) : '-')
