import axios from 'axios'

// 统一的 axios 实例：自动携带 JWT，统一处理 401
const http = axios.create({
  baseURL: '/api',
  timeout: 10000
})

http.interceptors.request.use((config) => {
  const token = localStorage.getItem('venue_token')
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

http.interceptors.response.use(
  (response) => response.data,
  (error) => {
    const status = error.response ? error.response.status : 0
    const data = error.response ? error.response.data : null
    const message = (data && data.message) || '网络异常，请稍后重试'
    const url = (error.config && error.config.url) || ''
    // 令牌失效、被禁用、已退出：清空本地登录态并回到登录页
    if (status === 401 && !url.includes('/auth/login')) {
      localStorage.removeItem('venue_token')
      localStorage.removeItem('venue_user')
      if (!window.location.hash.startsWith('#/login')) {
        window.location.hash = '#/login'
      }
    }
    const err = new Error(message)
    err.status = status
    return Promise.reject(err)
  }
)

export default http
