/** 左侧菜单项 */
export interface MenuItem {
  path: string
  title: string
  icon: string
  /** 仅超级管理员可见/可访问 */
  adminOnly?: boolean
  /** 子菜单（二级菜单） */
  children?: MenuItem[]
}
