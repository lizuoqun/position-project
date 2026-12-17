/** 角色 */
export interface Role {
  id: number
  roleName: string
  roleCode: string
  sort?: number
  status?: number
  remark?: string
  createdAt?: string
  updatedAt?: string
}

export interface RoleQuery {
  roleName?: string
  roleCode?: string
  status?: number
  pageNum?: number
  pageSize?: number
}

export interface RoleSaveData {
  id?: number
  roleName: string
  roleCode: string
  sort?: number
  status?: number
  remark?: string
}

/** 权限树节点（对应 sys_permission，角色分配权限用） */
export interface PermissionNode {
  id: number
  parentId: number
  permName: string
  permType: number
  permCode?: string
  path?: string
  icon?: string
  sort?: number
  visible?: number
  status?: number
}

/** 权限抽屉的树节点 */
export interface TreeNode {
  id: number
  label: string
  children?: TreeNode[]
}

/** 角色分配用户的选项 */
export interface UserOption {
  id: number
  label: string
}
