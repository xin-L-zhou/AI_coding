/**
 * Axios实例与全局拦截器：统一API前缀、Bearer认证、响应解包和401跳转。
 */
import axios from 'axios'

/** 浏览器本地存储访问令牌的键名。 */
export const TOKEN_STORAGE_KEY = 'libraryAccessToken'

const request = axios.create({
  baseURL: '/api',
  timeout: 10000,
})

// 每次请求自动附带有效令牌，登录接口无令牌时直接放行。
request.interceptors.request.use((config) => {
  const token = localStorage.getItem(TOKEN_STORAGE_KEY)
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

request.interceptors.response.use(
  (response) => {
    const { code, msg, data } = response.data
    if (code === 200) {
      return data
    }
    return Promise.reject(new Error(msg || '请求失败'))
  },
  (error) => {
    // 非登录请求认证失效时清理令牌，并保留原地址用于重新登录后回跳。
    if (error.response?.status === 401 && error.config?.url !== '/login') {
      localStorage.removeItem(TOKEN_STORAGE_KEY)
      if (window.location.pathname !== '/login') {
        const currentPath = `${window.location.pathname}${window.location.search}`
        window.location.replace(`/login?redirect=${encodeURIComponent(currentPath)}`)
      }
    }
    const message = error.response?.data?.msg || error.message || '网络异常'
    return Promise.reject(new Error(message))
  },
)

export default request