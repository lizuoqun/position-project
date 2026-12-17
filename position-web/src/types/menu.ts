/** 左侧菜单项 */
export interface MenuItem {
  path: string
  title: string
  icon: string
  /** 子菜单（二级菜单） */
  children?: MenuItem[]
}
