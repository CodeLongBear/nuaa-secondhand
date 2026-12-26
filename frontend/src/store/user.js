import { defineStore } from 'pinia'
import { ref } from 'vue'
import { logout as apiLogout } from '../api'

export const useUserStore = defineStore('user', () => {
  const token = ref(localStorage.getItem('token') || '')
  const userInfo = ref(null)

  function setToken(t) {
    token.value = t
    localStorage.setItem('token', t)
  }

  function setUserInfo(u) {
    userInfo.value = u
  }

  async function logout() {
    try {
      await apiLogout()
    } catch (e) {
      // 后端调用失败也继续清理本地状态
    }
    token.value = ''
    userInfo.value = null
    localStorage.removeItem('token')
  }

  return { token, userInfo, setToken, setUserInfo, logout }
})
