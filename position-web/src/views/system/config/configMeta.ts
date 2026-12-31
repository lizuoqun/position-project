import type { ConfigValueType, TagType } from '@/types'

/** 值类型下拉选项 */
export const VALUE_TYPE_OPTIONS: { label: string; value: ConfigValueType }[] = [
  { label: '字符串', value: 'STRING' },
  { label: '数字', value: 'NUMBER' },
  { label: '布尔', value: 'BOOLEAN' },
  { label: 'JSON', value: 'JSON' }
]

/** 预置配置分组（表单中支持输入自定义分组） */
export const CONFIG_GROUPS = ['登录安全', '页面刷新', '设备上报', '轨迹回放', '告警', '系统']

/** 值类型显示文本 */
export const valueTypeLabel = (type?: string): string =>
  VALUE_TYPE_OPTIONS.find(item => item.value === type)?.label ?? type ?? '-'

/** 值类型标签颜色 */
export const valueTypeTag = (type?: string): TagType => {
  switch (type) {
    case 'NUMBER':
      return 'primary'
    case 'BOOLEAN':
      return 'success'
    case 'JSON':
      return 'warning'
    default:
      return 'info'
  }
}
