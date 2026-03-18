/**
 * uni.request 封装
 * - 自动注入 Authorization: Bearer {token}
 * - 自动注入 X-Active-Identity 身份标识
 * - 解析 Result<T> 格式 (code / message / data)
 * - 401 静默刷新 accessToken，刷新期间请求入队列
 * - 刷新失败清除 Token 并跳转登录页
 */

import { getToken, setToken, getRefreshToken, clearAll, getActiveIdentity } from './auth'

// 从环境变量读取 API 基础地址
export const BASE_URL = import.meta.env.VITE_API_BASE_URL || 'http://localhost:9092/api'

let isRefreshing = false
let pendingRequests = []

function onRefreshed(newToken) {
  pendingRequests.forEach(cb => cb(newToken))
  pendingRequests = []
}

function request(options) {
  return new Promise((resolve, reject) => {
    const token = getToken()
    const activeIdentity = getActiveIdentity()
    const header = {
      'Content-Type': 'application/json',
      ...(options.header || {})
    }
    if (token) {
      header['Authorization'] = 'Bearer ' + token
    }
    // 添加当前身份标识到请求头
    if (activeIdentity) {
      header['X-Active-Identity'] = activeIdentity
    }

    uni.request({
      url: BASE_URL + options.url,
      method: options.method || 'GET',
      data: options.data,
      header,
      timeout: 15000,
      success: (res) => {
        if (res.statusCode === 200) {
          const data = res.data
          if (data.code === 200) {
            resolve(data)
          } else if (data.code === 401) {
            handleUnauthorized(options, resolve, reject)
          } else {
            const errMsg = data.message || '请求失败'
            uni.showToast({ title: errMsg, icon: 'none' })
            reject(new Error(errMsg))
          }
        } else if (res.statusCode === 401) {
          handleUnauthorized(options, resolve, reject)
        } else {
          uni.showToast({ title: '服务器错误(' + res.statusCode + ')', icon: 'none' })
          reject(res)
        }
      },
      fail: (err) => {
        uni.showToast({ title: '网络连接失败', icon: 'none' })
        reject(err)
      }
    })
  })
}

function handleUnauthorized(originalOptions, resolve, reject) {
  const rtToken = getRefreshToken()
  if (!rtToken) {
    goLogin()
    return reject(new Error('未登录'))
  }

  if (isRefreshing) {
    return new Promise((res) => {
      pendingRequests.push((newToken) => {
        originalOptions.header = originalOptions.header || {}
        originalOptions.header['Authorization'] = 'Bearer ' + newToken
        res(request(originalOptions))
      })
    }).then(resolve).catch(reject)
  }

  isRefreshing = true

  uni.request({
    url: BASE_URL + '/auth/refresh',
    method: 'POST',
    data: { refreshToken: rtToken },
    header: { 'Content-Type': 'application/json' },
    success: (res) => {
      if (res.statusCode === 200 && res.data.code === 200) {
        const newAccessToken = res.data.data.accessToken
        setToken(newAccessToken)
        onRefreshed(newAccessToken)
        originalOptions.header = originalOptions.header || {}
        originalOptions.header['Authorization'] = 'Bearer ' + newAccessToken
        request(originalOptions).then(resolve).catch(reject)
      } else {
        goLogin()
        reject(new Error('Token刷新失败'))
      }
    },
    fail: () => {
      goLogin()
      reject(new Error('Token刷新失败'))
    },
    complete: () => {
      isRefreshing = false
    }
  })
}

function goLogin() {
  clearAll()
  uni.reLaunch({ url: '/pages/login/index' })
}

// 便捷方法
request.get = (url, data) => request({ url, method: 'GET', data })
request.post = (url, data) => request({ url, method: 'POST', data })
request.put = (url, data) => request({ url, method: 'PUT', data })
request.delete = (url, data) => request({ url, method: 'DELETE', data })

export default request
