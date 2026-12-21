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

  return { token, userInfo, isAdmin, setToken, setUserInfo, logout }
})
