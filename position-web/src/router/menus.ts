import type { MenuItem } from '@/types'

/**
 * 左侧菜单配置
 * 后续接入后端 RBAC 权限后，可改为按用户权限动态生成
 */
export const menuItems: MenuItem[] = [
  { path: '/home', title: '首页', icon: 'House' },
  { path: '/monitor', title: '实时监控', icon: 'Location' },
  { path: '/track', title: '轨迹回放', icon: 'Route' },
  { path: '/device', title: '设备管理', icon: 'Cpu' },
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
    children: [
      { path: '/login-log', title: '登录日志', icon: 'Tickets' },
      { path: '/oper-log', title: '操作日志', icon: 'Notebook' }
    ]
  },
  {
    path: '/system',
    title: '系统管理',
    icon: 'Setting',
    children: [
      { path: '/system/user', title: '用户管理', icon: 'User' },
      { path: '/system/role', title: '角色管理', icon: 'UserFilled' },
      { path: '/system/permission', title: '权限管理', icon: 'Lock' },
      { path: '/system/dict', title: '字典管理', icon: 'Collection' }
    ]
  }
]

/** 根据路由路径查找菜单标题链（用于面包屑展示，如 ['系统日志', '登录日志']） */
export const getMenuTrail = (path: string): string[] => {
  for (const item of menuItems) {
    if (item.path === path) return [item.title]
    const child = item.children?.find(c => c.path === path)
    if (child) return [item.title, child.title]
  }
  return []
}
