/**
 * 离线缓存工具
 * 缓存首页 KPI、待办等数据，断网时显示缓存，5分钟过期自动刷新
 */

var CACHE_EXPIRE = 5 * 60 * 1000 // 5分钟

/**
 * 写入缓存
 * @param {string} key 缓存 key
 * @param {any} data 数据
 */
export function setCache(key, data) {
  try {
    uni.setStorageSync('cache_' + key, {
      data: data,
      timestamp: Date.now()
    })
  } catch (e) {
    // 存储满时静默失败
  }
}

/**
 * 读取缓存（未过期则返回数据，过期返回 null）
 * @param {string} key 缓存 key
 * @returns {any|null}
 */
export function getCache(key) {
  try {
    var cached = uni.getStorageSync('cache_' + key)
    if (!cached || !cached.timestamp) return null
    if (Date.now() - cached.timestamp > CACHE_EXPIRE) return null
    return cached.data
  } catch (e) {
    return null
  }
}

/**
 * 读取缓存（忽略过期，断网降级使用）
 * @param {string} key
 * @returns {any|null}
 */
export function getCacheForce(key) {
  try {
    var cached = uni.getStorageSync('cache_' + key)
    if (!cached) return null
    return cached.data
  } catch (e) {
    return null
  }
}

/**
 * 删除指定缓存
 * @param {string} key
 */
export function removeCache(key) {
  try {
    uni.removeStorageSync('cache_' + key)
  } catch (e) { /* ignore */ }
}

/**
 * 检查缓存是否过期
 * @param {string} key
 * @returns {boolean}
 */
export function isCacheExpired(key) {
  try {
    var cached = uni.getStorageSync('cache_' + key)
    if (!cached || !cached.timestamp) return true
    return Date.now() - cached.timestamp > CACHE_EXPIRE
  } catch (e) {
    return true
  }
}

/**
 * 检查网络状态
 * @returns {Promise<boolean>}
 */
export function isOnline() {
  return new Promise(function(resolve) {
    uni.getNetworkType({
      success: function(res) {
        resolve(res.networkType !== 'none')
      },
      fail: function() {
        resolve(false)
      }
    })
  })
}

/**
 * 带缓存的数据加载
 * 1. 优先显示缓存（如有）实现秒开
 * 2. 网络正常时请求新数据并更新缓存
 * 3. 断网时使用缓存（即使过期）并提示
 *
 * @param {string} cacheKey 缓存标识
 * @param {Function} fetchFn 数据请求函数，返回 Promise
 * @param {Function} onData 数据回调 (data, fromCache)
 */
export async function loadWithCache(cacheKey, fetchFn, onData) {
  // 1. 先尝试展示缓存数据（秒开）
  var cached = getCache(cacheKey)
  if (cached) {
    onData(cached, true)
  }

  // 2. 检查网络
  var online = await isOnline()

  if (online) {
    // 有网：请求新数据
    try {
      var data = await fetchFn()
      setCache(cacheKey, data)
      onData(data, false)
    } catch (e) {
      // 请求失败，如果没有缓存则用强制缓存
      if (!cached) {
        var fallback = getCacheForce(cacheKey)
        if (fallback) {
          onData(fallback, true)
          uni.showToast({ title: '网络异常，显示缓存数据', icon: 'none' })
        }
      }
    }
  } else {
    // 无网：用强制缓存（即使过期）
    if (!cached) {
      var offlineData = getCacheForce(cacheKey)
      if (offlineData) {
        onData(offlineData, true)
      }
    }
    uni.showToast({ title: '当前无网络，显示缓存数据', icon: 'none' })
  }
}
