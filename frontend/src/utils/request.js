import axios from 'axios'
import { ElMessage } from 'element-plus'
import router from '@/router'

const request = axios.create({
  baseURL: '/api',
  timeout: 30000,
  withCredentials: true  // 允许跨域发送Cookie（SSO免登必需）
})

// 请求拦截器
request.interceptors.request.use(
  config => {
    const token = localStorage.getItem('token')
    if (token) {
      config.headers.Authorization = `Bearer ${token}`
    }
    return config
  },
  error => {
    return Promise.reject(error)
  }
)

// 响应拦截器
request.interceptors.response.use(
  response => {
    // 处理blob响应（文件下载）
    if (response.config.responseType === 'blob') {
      return response.data
    }
    const res = response.data
    const isLoginPage = router.currentRoute.value.path === '/login'
    // 处理业务层401（未登录）
    if (res.code === 401) {
      if (!isLoginPage) {
        ElMessage.error({ message: res.message || '登录已过期，请重新登录', grouping: true })
        localStorage.removeItem('token')
        localStorage.removeItem('sso_token')
        localStorage.removeItem('user')
        localStorage.removeItem('permissions')
        router.push('/login')
      }
      return Promise.reject(new Error(res.message || '未登录'))
    }
    if (res.code !== 200) {
      ElMessage.error({ message: res.message || '请求失败', grouping: true })
      return Promise.reject(new Error(res.message || '请求失败'))
    }
    return res
  },
  error => {
    if (error.response) {
      switch (error.response.status) {
        case 401: {
          const onLogin = router.currentRoute.value.path === '/login'
          if (!onLogin) {
            ElMessage.error({ message: '登录已过期，请重新登录', grouping: true })
            localStorage.removeItem('token')
            localStorage.removeItem('sso_token')
            localStorage.removeItem('user')
            localStorage.removeItem('permissions')
            router.push('/login')
          }
          break
        }
        case 403:
          ElMessage.error({ message: '没有权限访问', grouping: true })
          break
        case 404:
          ElMessage.error({ message: '请求的资源不存在', grouping: true })
          break
        case 500:
          ElMessage.error({ message: '服务器错误', grouping: true })
          break
        default:
          ElMessage.error({ message: error.response.data.message || '请求失败', grouping: true })
      }
    } else {
      ElMessage.error('网络错误，请检查网络连接')
    }
    return Promise.reject(error)
  }
)

export default request
