import type { MenuItem } from '@/types'

/**
 * 左侧菜单配置
 * 后续接入后端 RBAC 权限后，可改为按用户权限动态生成
 */
export const menuItems: MenuItem[] = [
  { path: '/home', title: '首页', icon: 'House' },
  { path: '/monitor', title: '实时监控', icon: 'Location' },
  { path: '/monitor-single', title: '单设备监控', icon: 'Compass' },
  { path: '/track', title: '轨迹回放', icon: 'Route' },
  { path: '/device', title: '设备管理', icon: 'Cpu' },
  { path: '/report', title: '模拟上报', icon: 'Promotion' },
  { path: '/report-result', title: '上报结果管理', icon: 'DataLine' },
  {
    path: '/fence-alert',
    title: '围栏预警管理',
    icon: 'WarningFilled',
    children: [
      { path: '/geofence', title: '围栏管理', icon: 'Aim' },
      { path: '/alert', title: '预警管理', icon: 'Bell' }
    ]
  },
  { path: '/screen', title: '数据大屏', icon: 'DataBoard' },
  {
    path: '/system-log',
    title: '系统日志',
    icon: 'Document',
    adminOnly: true,
    children: [
      { path: '/login-log', title: '登录日志', icon: 'Tickets', adminOnly: true },
      { path: '/oper-log', title: '操作日志', icon: 'Notebook', adminOnly: true }
    ]
  },
  {
    path: '/system',
    title: '系统管理',
    icon: 'Setting',
    adminOnly: true,
    children: [
      { path: '/system/user', title: '用户管理', icon: 'User', adminOnly: true },
      { path: '/system/role', title: '角色管理', icon: 'UserFilled', adminOnly: true },
      { path: '/system/permission', title: '权限管理', icon: 'Lock', adminOnly: true },
      { path: '/system/dict', title: '字典管理', icon: 'Collection', adminOnly: true },
      { path: '/system/config', title: '配置管理', icon: 'Operation', adminOnly: true }
    ]
  }
]

/** 按角色过滤菜单：普通用户隐藏标注 adminOnly 的菜单 */
export const filterMenuItems = (items: MenuItem[], isAdmin: boolean): MenuItem[] => {
  if (isAdmin) return items
  return items
    .filter(item => !item.adminOnly)
    .map(item => ({
      ...item,
      children: item.children ? filterMenuItems(item.children, false) : undefined
    }))
    .filter(item => !item.children || item.children.length > 0)
}

/** 根据路由路径查找菜单标题链（用于面包屑展示，如 ['系统日志', '登录日志']） */
export const getMenuTrail = (path: string): string[] => {
  for (const item of menuItems) {
    if (item.path === path) return [item.title]
    const child = item.children?.find(c => c.path === path)
    if (child) return [item.title, child.title]
  }
  return []
}
