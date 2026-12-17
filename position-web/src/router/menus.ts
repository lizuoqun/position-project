export interface MenuItem {
  path: string
  title: string
  icon: string
}

/**
 * 左侧菜单配置
 * 后续接入后端 RBAC 权限后，可改为按用户权限动态生成
 */
export const menuItems: MenuItem[] = [
  { path: '/home', title: '首页', icon: 'House' },
  { path: '/monitor', title: '实时监控', icon: 'Location' },
  { path: '/track', title: '轨迹回放', icon: 'Route' },
  { path: '/device', title: '设备管理', icon: 'Cpu' },
  { path: '/screen', title: '数据大屏', icon: 'DataBoard' },
  { path: '/login-log', title: '登录日志', icon: 'Tickets' },
  { path: '/oper-log', title: '操作日志', icon: 'Document' }
]
