import axios from 'axios'
import { ElMessage } from 'element-plus'

const request = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL || window.location.origin,
  timeout: 30000
})

// 请求拦截器：自动携带 token
request.interceptors.request.use((config) => {
  const token = localStorage.getItem('token')
  if (token) {
    config.headers.authorization = token
  }
  return config
})

// 响应拦截器：统一处理后端 Result 结构
request.interceptors.response.use(
  (res) => {
    const data = res.data
    if (data && data.success === false) {
      ElMessage.error(data.errorMsg || '操作失败')
      return Promise.reject(new Error(data.errorMsg || '操作失败'))
    }
    return data
  },
  (err) => {
    const status = err.response && err.response.status
    const msg = err.response && err.response.data && err.response.data.errorMsg
    if (status === 401) {
      ElMessage.error('请先登录')
      localStorage.removeItem('token')
      window.location.replace(import.meta.env.VITE_ROUTER_MODE === 'hash' ? '/#/login' : '/login')
      if (import.meta.env.VITE_ROUTER_MODE === 'hash') window.location.reload()
    } else if (msg) {
      // 从非 2xx 响应读取业务提示（400/403/404/409/429/500）
      ElMessage.error(msg)
    } else if (err.code === 'ECONNABORTED') {
      ElMessage.error('请求超时，请重试')
    } else {
      ElMessage.error('网络请求失败，请检查网络')
    }
    return Promise.reject(err)
  }
)

export default request
