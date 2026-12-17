/** 权限（对应 sys_permission） */
export interface SysPermission {
  id: number
  parentId: number
  permName: string
  /** 类型: 1目录 2菜单 3按钮 */
  permType: number
  permCode?: string
  path?: string
  component?: string
  icon?: string
  sort?: number
  visible?: number
  status?: number
  createdAt?: string
  updatedAt?: string
}

export interface PermissionSaveData {
  id?: number
  parentId: number
  permName: string
  permType: number
  permCode?: string
  path?: string
  component?: string
  icon?: string
  sort?: number
  visible?: number
  status?: number
}

/** 前端组树后的权限节点 */
export interface PermTreeNode extends SysPermission {
  children?: PermTreeNode[]
}
