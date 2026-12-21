import type { TagType } from '@/types'

export const ALERT_TYPES = [
  { value: 1, label: '设备离线' },
  { value: 2, label: '超速' },
  { value: 3, label: '越界' },
  { value: 4, label: '静止超时' },
  { value: 5, label: '低电量' }
]
export const HANDLE_STATUSES = [
  { value: 0, label: '未处理' },
  { value: 1, label: '已处理' },
  { value: 2, label: '已忽略' }
]
const NOTICE_WAY_LABELS: Record<string, string> = {
  station: '站内信',
  sms: '短信',
  email: '邮件'
}

export const alertTypeLabel = (type: number) =>
  ALERT_TYPES.find(t => t.value === type)?.label ?? '-'
export const alertTypeTag = (type: number): TagType => {
  if (type === 1) return 'info'
  if (type === 2) return 'warning'
  if (type === 3) return 'danger'
  if (type === 4) return 'warning'
  return 'warning'
}
export const handleStatusLabel = (status: number) =>
  HANDLE_STATUSES.find(s => s.value === status)?.label ?? '-'
export const handleStatusTag = (status: number): TagType => {
  if (status === 0) return 'danger'
  if (status === 1) return 'success'
  return 'info'
}
export const deviceIdCount = (deviceIds?: string) => {
  if (!deviceIds) return 0
  try {
    const arr = JSON.parse(deviceIds)
    return Array.isArray(arr) ? arr.length : 0
  } catch {
    return 0
  }
}
export const noticeWayLabel = (noticeWay?: string) => {
  if (!noticeWay) return '-'
  return noticeWay
    .split(',')
    .filter(Boolean)
    .map(w => NOTICE_WAY_LABELS[w] || w)
    .join('、')
}
export const formatTime = (value?: string) => (value ? value.replace('T', ' ').slice(0, 19) : '-')
