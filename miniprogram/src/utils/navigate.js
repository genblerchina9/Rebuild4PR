/**
 * 小程序安全跳转工具
 * - tabBar 页面使用 switchTab
 * - 其它页面使用 navigateTo
 * - 避免对非 tab 页调用 switchTab 导致控制台报错
 */

/** @type {string[]} tabBar 页面路径（与 pages.json 保持一致） */
const TAB_PAGES = [
  '/pages/home/index',
  '/pages/workorder/list',
  '/pages/message/index',
  '/pages/profile/index'
]

/**
 * 去掉 query 后判断是否为 tabBar 页
 * @param {string} url
 * @returns {boolean}
 */
export function isTabPage(url) {
  if (!url) return false
  const path = url.split('?')[0]
  return TAB_PAGES.indexOf(path) >= 0
}

/**
 * 按页面类型选择 switchTab / navigateTo
 * @param {string} url 目标路径，可带 query（tab 页会自动去掉 query）
 */
export function safeNavigate(url) {
  if (!url) return
  if (isTabPage(url)) {
    uni.switchTab({ url: url.split('?')[0] })
  } else {
    uni.navigateTo({ url })
  }
}
