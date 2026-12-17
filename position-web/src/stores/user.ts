import { defineStore } from 'pinia'
import { ref } from 'vue'

export interface UserInfo {
  id?: number
  username?: string
  nickname?: string
  avatar?: string
}

const TOKEN_KEY = 'token'
const USER_INFO_KEY = 'userInfo'

function readCachedUserInfo(): UserInfo {
  try {
    return JSON.parse(localStorage.getItem(USER_INFO_KEY) || '{}') as UserInfo
  } catch {
    return {}
  }
}

export const useUserStore = defineStore('user', () => {
  const token = ref<string>(localStorage.getItem(TOKEN_KEY) || '')
  const userInfo = ref<UserInfo>(readCachedUserInfo())

  function setToken(value: string) {
    token.value = value
    localStorage.setItem(TOKEN_KEY, value)
  }

  function setUserInfo(info: UserInfo) {
    userInfo.value = info
    localStorage.setItem(USER_INFO_KEY, JSON.stringify(info))
  }

  function logout() {
    token.value = ''
    userInfo.value = {}
    localStorage.removeItem(TOKEN_KEY)
    localStorage.removeItem(USER_INFO_KEY)
  }

  return { token, userInfo, setToken, setUserInfo, logout }
})
