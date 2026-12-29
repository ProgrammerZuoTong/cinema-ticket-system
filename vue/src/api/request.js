import axios from 'axios'
import { ElMessage } from 'element-plus'
import router from '../router'
import { useUserStore } from '../stores/useUserStore'

/**
 * Axios 实例：baseURL=/api，由 Vite 代理转发到 Spring Boot
 * 请求拦截：自动携带 JWT
 * 响应拦截：统一处理业务码（200 成功 / 401 未登录 / 其他弹错）
 */
const request = axios.create({
  baseURL: '/api',
  timeout: 15000
})

request.interceptors.request.use(
  (config) => {
    try {
      const raw = localStorage.getItem('gy_member')
      if (raw) {
        const { token } = JSON.parse(raw)
        if (token) {
          config.headers.Authorization = 'Bearer ' + token
        }
      }
    } catch (e) {
      // ignore
    }
    return config
  },
  (error) => Promise.reject(error)
)

function handleUnauthorized(msg) {
  const store = useUserStore()
  store.logout()
  ElMessage.error(msg || '登录状态已失效，请重新登录')
  const current = router.currentRoute.value
  if (current.path !== '/login') {
    router.push({ path: '/login', query: { redirect: current.fullPath } })
  }
}

request.interceptors.response.use(
  (response) => {
    const res = response.data
    if (res && res.code === 200) {
      return res
    }
    const msg = (res && res.msg) || '操作失败'
    if (res && res.code === 401) {
      handleUnauthorized(msg)
      return Promise.reject(new Error(msg))
    }
    if (res && res.code === 403 && /禁用|封禁/.test(msg)) {
      handleUnauthorized(msg)
      return Promise.reject(new Error(msg))
    }
    ElMessage.error(msg)
    return Promise.reject(new Error(msg))
  },
  (error) => {
    const status = error?.response?.status
    let msg = '网络异常，请检查后端服务是否启动'
    if (status === 401) {
      handleUnauthorized('请先登录')
      return Promise.reject(error)
    }
    if (status === 403 && /禁用|封禁/.test(error?.response?.data?.msg || '')) {
      handleUnauthorized(error.response.data.msg)
      return Promise.reject(error)
    }
    if (error?.code === 'ECONNABORTED') {
      msg = '请求超时，请稍后重试'
    } else if (status === 404) {
      msg = '接口不存在'
    } else if (status >= 500) {
      msg = '服务器繁忙，请稍后重试'
    } else if (error?.response?.data?.msg) {
      msg = error.response.data.msg
    }
    ElMessage.error(msg)
    return Promise.reject(error)
  }
)

export default request
