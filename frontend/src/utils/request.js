import axios from 'axios'
import { ElMessage, ElMessageBox } from 'element-plus'
import { useUserStore } from '@/stores/user'
import { getToken, getRefreshToken, setToken } from '@/utils/auth'
import router from '@/router'

// 用于刷新token的独立axios实例（不经过拦截器，避免循环）
function doRefreshToken(refreshToken) {
  const baseURL = import.meta.env.VITE_API_BASE_URL
  return axios.create({ baseURL, timeout: 10000 }).post('/auth/refresh', { refreshToken })
}

// 创建axios实例
const service = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL, // api的base_url
  timeout: 10000 // 请求超时时间
})

// Token刷新状态控制
let isRefreshing = false
let pendingRequests = []

// 执行排队中的请求
function onRefreshed(newToken) {
  pendingRequests.forEach(cb => cb(newToken))
  pendingRequests = []
}

// 将请求加入等待队列
function addPendingRequest(cb) {
  pendingRequests.push(cb)
}

// request拦截器
service.interceptors.request.use(
  config => {
    // 在发送请求之前做些什么
    const token = getToken()

    if (token) {
      // 让每个请求携带token-- ['X-Token']为自定义key 请根据实际情况自行修改
      config.headers['Authorization'] = 'Bearer ' + token
    }

    // 添加时间戳防止缓存
    if (config.method === 'get') {
      config.params = {
        ...config.params,
        _t: Date.now()
      }
    }

    return config
  },
  error => {
    // 对请求错误做些什么
    console.log(error) // for debug
    return Promise.reject(error)
  }
)

// 消息去重：防止同一消息短时间内重复弹出
let lastMessageInfo = { text: '', time: 0 }
function showMessage(options) {
  const now = Date.now()
  const text = options.message || ''
  // 同样的消息2秒内不重复弹出
  if (text === lastMessageInfo.text && now - lastMessageInfo.time < 2000) {
    return
  }
  lastMessageInfo = { text, time: now }
  ElMessage({
    ...options,
    grouping: true,  // Element Plus 内置去重
    duration: options.duration || 3000,
    zIndex: 10000    // 确保在所有弹窗遮罩之上（overlay=9000）
  })
}

// response 拦截器
service.interceptors.response.use(
  response => {
    // 如果是blob类型响应（文件下载），直接返回
    if (response.config.responseType === 'blob') {
      return response.data
    }

    const res = response.data

    // 如果自定义code不是200，则判断为错误
    if (res.code !== 200) {
      // 401 登录过期 → 触发重新登录
      if (res.code === 401) {
        handleLogout()
      } else if (res.code === 403) {
        // 403 权限不足 → 仅提示，不登出
        showMessage({
          message: res.message || '权限不足，拒绝访问',
          type: 'warning'
        })
      } else {
        showMessage({
          message: res.message || '系统错误',
          type: 'error'
        })
      }

      return Promise.reject(new Error(res.message || '系统错误'))
    } else {
      return res
    }
  },
  error => {
    const originalRequest = error.config

    // 处理HTTP 401：尝试用refreshToken自动刷新
    if (error.response && error.response.status === 401 && !originalRequest._isRetry) {
      const rtToken = getRefreshToken()

      if (rtToken) {
        if (isRefreshing) {
          // 已有刷新请求在进行中，将当前请求排队等待
          return new Promise(resolve => {
            addPendingRequest(newToken => {
              originalRequest.headers['Authorization'] = 'Bearer ' + newToken
              resolve(service(originalRequest))
            })
          })
        }

        isRefreshing = true
        originalRequest._isRetry = true

        return doRefreshToken(rtToken)
          .then(response => {
            const data = response.data?.data || response.data
            const newAccessToken = data.accessToken

            if (newAccessToken) {
              setToken(newAccessToken)
              const userStore = useUserStore()
              userStore.token = newAccessToken
              originalRequest.headers['Authorization'] = 'Bearer ' + newAccessToken
              onRefreshed(newAccessToken)
              return service(originalRequest)
            } else {
              handleLogout()
              return Promise.reject(error)
            }
          })
          .catch(() => {
            handleLogout()
            return Promise.reject(error)
          })
          .finally(() => {
            isRefreshing = false
          })
      } else {
        handleLogout()
        return Promise.reject(error)
      }
    }

    // 401 已在上面处理，不再重复弹消息
    if (error.response && error.response.status === 401) {
      return Promise.reject(error)
    }

    let message = error.message
    if (error.response) {
      switch (error.response.status) {
        case 400:
          message = '请求参数错误'
          break
        case 403:
          message = '拒绝访问'
          break
        case 404:
          message = '请求地址出错'
          break
        case 408:
          message = '请求超时'
          break
        case 500:
          message = '服务器内部错误'
          break
        case 502:
          message = '网关错误'
          break
        case 503:
          message = '服务不可用'
          break
        case 504:
          message = '网关超时'
          break
        default:
          message = `连接出错(${error.response.status})`
      }
    } else if (error.code === 'ECONNABORTED') {
      message = '请求超时'
    } else if (error.message && error.message.includes('Network Error')) {
      message = '网络连接异常'
    }

    showMessage({
      message: message,
      type: 'error'
    })

    return Promise.reject(error)
  }
)

// 统一处理登出跳转
let isLoggingOut = false
function handleLogout() {
  if (isLoggingOut) return
  isLoggingOut = true

  const userStore = useUserStore()
  userStore.resetToken()

  ElMessageBox.confirm(
    '登录状态已过期，请重新登录',
    '系统提示',
    {
      confirmButtonText: '重新登录',
      showCancelButton: false,
      type: 'warning'
    }
  ).then(() => {
    router.push('/login')
  }).finally(() => {
    isLoggingOut = false
  })
}

export default service
