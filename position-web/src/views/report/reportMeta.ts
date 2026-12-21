export const STATUS_META: Record<
  number,
  { label: string; tag: 'info' | 'success' | 'danger' | 'warning' }
> = {
  0: { label: '离线', tag: 'info' },
  1: { label: '在线', tag: 'success' },
  2: { label: '故障', tag: 'danger' },
  3: { label: '停用', tag: 'warning' }
}

export const statusMeta = (status?: number) => STATUS_META[status ?? 0] ?? STATUS_META[0]

export const batteryColor = (battery?: number) => {
  if (battery == null) return '#94a3b8'
  if (battery <= 20) return '#f56c6c'
  if (battery <= 50) return '#e6a23c'
  return '#67c23a'
}
