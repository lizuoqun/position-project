import { defineStore } from 'pinia'
import { computed, ref } from 'vue'
import type { UserInfo } from '@/types'

const TOKEN_KEY = 'token'
const USER_INFO_KEY = 'userInfo'

const readCachedUserInfo = (): UserInfo => {
  try {
    return JSON.parse(localStorage.getItem(USER_INFO_KEY) || '{}') as UserInfo
  } catch {
    return {}
  }
}

export const useUserStore = defineStore('user', () => {
  const token = ref<string>(localStorage.getItem(TOKEN_KEY) || '')
  const userInfo = ref<UserInfo>(readCachedUserInfo())

  /** 是否超级管理员（决定管理类菜单/页面是否可见） */
  const isAdmin = computed(() => userInfo.value.admin === true)

  /** 当前用户权限标识集合（超级管理员为全部启用标识） */
  const permCodes = computed<string[]>(() => userInfo.value.permCodes ?? [])

  /** 是否拥有指定接口/按钮权限（超级管理员直接放行） */
  const hasPerm = (code: string) => isAdmin.value || permCodes.value.includes(code)

  /** 是否拥有任一权限标识（与后端 @RequirePerm 任一匹配语义一致） */
  const hasAnyPerm = (codes: string[]) =>
    isAdmin.value || codes.some(code => permCodes.value.includes(code))

  const setToken = (value: string) => {
    token.value = value
    localStorage.setItem(TOKEN_KEY, value)
  }

  const setUserInfo = (info: UserInfo) => {
    userInfo.value = info
    localStorage.setItem(USER_INFO_KEY, JSON.stringify(info))
  }

  const logout = () => {
    token.value = ''
    userInfo.value = {}
    localStorage.removeItem(TOKEN_KEY)
    localStorage.removeItem(USER_INFO_KEY)
  }

  return { token, userInfo, isAdmin, permCodes, hasPerm, hasAnyPerm, setToken, setUserInfo, logout }
})
