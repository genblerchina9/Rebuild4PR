/**
 * 图片 URL 处理工具
 */

const BASE_URL = 'http://localhost:9092/api'

/**
 * 解析图片 URL
 * - 以 /uploads/ 开头 -> 拼接后端地址
 * - 以 http/https 开头 -> 原样返回
 * - 空值 -> 返回空字符串
 * @param {string} url
 * @returns {string}
 */
export function resolveImageUrl(url) {
  if (!url) return ''
  if (url.startsWith('http://') || url.startsWith('https://')) return url
  if (url.startsWith('/uploads/')) return BASE_URL + url
  return url
}
