/**
 * 格式化工具函数
 */

/**
 * 格式化日期
 * @param {Date|string|number} date - 日期对象/时间戳/日期字符串
 * @param {string} pattern - 格式模板，默认 'YYYY-MM-DD'
 * @returns {string}
 */
export function formatDate(date, pattern) {
  if (!date) return ''
  pattern = pattern || 'YYYY-MM-DD'
  const d = new Date(date)
  const year = d.getFullYear()
  const month = String(d.getMonth() + 1).padStart(2, '0')
  const day = String(d.getDate()).padStart(2, '0')
  const hours = String(d.getHours()).padStart(2, '0')
  const minutes = String(d.getMinutes()).padStart(2, '0')
  const seconds = String(d.getSeconds()).padStart(2, '0')

  return pattern
    .replace('YYYY', year)
    .replace('MM', month)
    .replace('DD', day)
    .replace('HH', hours)
    .replace('mm', minutes)
    .replace('ss', seconds)
}

/**
 * 格式化金额 (千分位 + 2位小数)
 * @param {number|string} amount
 * @returns {string} 如 "12,345.67"
 */
export function formatMoney(amount) {
  if (amount == null || amount === '') return '0.00'
  return Number(amount).toFixed(2).replace(/\B(?=(\d{3})+(?!\d))/g, ',')
}

/**
 * 相对时间 (刚刚 / n分钟前 / n小时前 / n天前 / 具体日期)
 * @param {Date|string|number} date
 * @returns {string}
 */
export function formatRelativeTime(date) {
  if (!date) return ''
  const now = Date.now()
  const target = new Date(date).getTime()
  const diff = now - target
  const minute = 60 * 1000
  const hour = 60 * minute
  const day = 24 * hour

  if (diff < minute) return '刚刚'
  if (diff < hour) return Math.floor(diff / minute) + '分钟前'
  if (diff < day) return Math.floor(diff / hour) + '小时前'
  if (diff < 30 * day) return Math.floor(diff / day) + '天前'
  return formatDate(date, 'YYYY-MM-DD')
}
