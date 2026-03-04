/**
 * Token 与用户信息存取工具
 */

const TOKEN_KEY = 'token'
const REFRESH_TOKEN_KEY = 'refreshToken'
const USER_INFO_KEY = 'userInfo'

// ---- Access Token ----
export function getToken() {
  return uni.getStorageSync(TOKEN_KEY)
}

export function setToken(token) {
  uni.setStorageSync(TOKEN_KEY, token)
}

export function removeToken() {
  uni.removeStorageSync(TOKEN_KEY)
}

// ---- Refresh Token ----
export function getRefreshToken() {
  return uni.getStorageSync(REFRESH_TOKEN_KEY)
}

export function setRefreshToken(token) {
  uni.setStorageSync(REFRESH_TOKEN_KEY, token)
}

// ---- User Info ----
export function getUserInfo() {
  const info = uni.getStorageSync(USER_INFO_KEY)
  return info ? (typeof info === 'string' ? JSON.parse(info) : info) : null
}

export function setUserInfo(info) {
  uni.setStorageSync(USER_INFO_KEY, typeof info === 'string' ? info : JSON.stringify(info))
}

// ---- Clear All ----
export function clearAll() {
  uni.removeStorageSync(TOKEN_KEY)
  uni.removeStorageSync(REFRESH_TOKEN_KEY)
  uni.removeStorageSync(USER_INFO_KEY)
}
