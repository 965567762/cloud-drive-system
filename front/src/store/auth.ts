import { defineStore } from 'pinia'
import { ref } from 'vue'
import { authApi } from '@/api'

export const useAuthStore = defineStore('auth', () => {
  // 从localStorage初始化
  const token = ref<string | null>(localStorage.getItem('token') || null)
  const userId = ref<number | null>(
    localStorage.getItem('userId') ? parseInt(localStorage.getItem('userId')!) : null
  )
  const username = ref<string>(localStorage.getItem('username') || '')
  const email = ref<string>(localStorage.getItem('email') || '')
  const storageQuota = ref<number>(
    localStorage.getItem('storageQuota') ? parseInt(localStorage.getItem('storageQuota')!) : 0
  )
  const storageUsed = ref<number>(
    localStorage.getItem('storageUsed') ? parseInt(localStorage.getItem('storageUsed')!) : 0
  )

  async function fetchUserInfo() {
    if (!token.value) return

    try {
      const response = await authApi.getCurrentUser()
      const data = response.data
      setUserInfo({
        userId: data.userId,
        username: data.username,
        email: data.email,
        storageQuota: data.storageQuota,
        storageUsed: data.storageUsed
      })
    } catch (error) {
      console.error('获取用户信息失败', error)
    }
  }

  function setToken(newToken: string) {
    token.value = newToken
    localStorage.setItem('token', newToken)
  }

  function setUserInfo(info: {
    userId: number
    username: string
    email: string
    storageQuota: number
    storageUsed: number
  }) {
    userId.value = info.userId
    username.value = info.username
    email.value = info.email
    storageQuota.value = info.storageQuota
    storageUsed.value = info.storageUsed

    // 持久化到localStorage
    localStorage.setItem('userId', info.userId.toString())
    localStorage.setItem('username', info.username)
    localStorage.setItem('email', info.email)
    localStorage.setItem('storageQuota', info.storageQuota.toString())
    localStorage.setItem('storageUsed', info.storageUsed.toString())
  }

  function logout() {
    token.value = null
    userId.value = null
    username.value = ''
    email.value = ''
    storageQuota.value = 0
    storageUsed.value = 0

    // 清除所有用户相关数据
    localStorage.removeItem('token')
    localStorage.removeItem('userId')
    localStorage.removeItem('username')
    localStorage.removeItem('email')
    localStorage.removeItem('storageQuota')
    localStorage.removeItem('storageUsed')
  }

  function getStorageUsedPercent() {
    if (storageQuota.value === 0) return 0
    return Math.round((storageUsed.value / storageQuota.value) * 100)
  }

  return {
    token,
    userId,
    username,
    email,
    storageQuota,
    storageUsed,
    setToken,
    setUserInfo,
    logout,
    getStorageUsedPercent,
    fetchUserInfo
  }
})
