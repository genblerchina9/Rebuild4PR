/**
 * 打印工具函数集合
 * 提供金额格式化、日期格式化、大写金额转换、打印触发等通用功能
 */
import { VuePrintNext } from 'vue-print-next'

/**
 * 格式化金额为千分位+2位小数
 * @param {number|string|null} val - 金额值
 * @returns {string} 格式化后的金额字符串，null 返回 '-'
 */
export function formatMoney(val) {
  if (val === null || val === undefined || val === '') return '-'
  const num = Number(val)
  if (isNaN(num)) return '-'
  return num.toLocaleString('zh-CN', {
    minimumFractionDigits: 2,
    maximumFractionDigits: 2
  })
}

/**
 * 格式化日期
 * @param {string|Date|null} date - 日期值
 * @param {string} fmt - 格式：'YYYY-MM-DD' 或 'YYYY年MM月DD日'
 * @returns {string} 格式化后的日期字符串
 */
export function formatDate(date, fmt = 'YYYY-MM-DD') {
  if (!date) return '-'
  const d = typeof date === 'string' ? new Date(date) : date
  if (isNaN(d.getTime())) return '-'

  const year = d.getFullYear()
  const month = String(d.getMonth() + 1).padStart(2, '0')
  const day = String(d.getDate()).padStart(2, '0')

  if (fmt === 'YYYY年MM月DD日') {
    return `${year}年${month}月${day}日`
  }
  return `${year}-${month}-${day}`
}

/**
 * 格式化日期范围
 * @param {string|Date|null} start - 起始日期
 * @param {string|Date|null} end - 结束日期
 * @returns {string} 格式化后的日期范围
 */
export function formatDateRange(start, end) {
  const s = formatDate(start, 'YYYY年MM月DD日')
  const e = formatDate(end, 'YYYY年MM月DD日')
  if (s === '-' && e === '-') return '-'
  return `${s} 至 ${e}`
}

/**
 * 数字转大写金额
 * @param {number|string|null} amount - 金额
 * @returns {string} 大写金额字符串
 */
export function chineseMoney(amount) {
  if (amount === null || amount === undefined || amount === '') return '-'
  const num = Number(amount)
  if (isNaN(num)) return '-'
  if (num === 0) return '零元整'

  const digits = ['零', '壹', '贰', '叁', '肆', '伍', '陆', '柒', '捌', '玖']
  const units = ['', '拾', '佰', '仟']
  const bigUnits = ['', '万', '亿', '兆']
  const decUnits = ['角', '分']

  let negative = ''
  let n = num
  if (n < 0) {
    negative = '负'
    n = -n
  }

  // 分离整数和小数部分
  const intPart = Math.floor(n)
  const decPart = Math.round((n - intPart) * 100)

  let result = negative

  // 处理整数部分
  if (intPart === 0) {
    if (decPart === 0) return '零元整'
    // 整数部分为0，小数部分不为0时不输出"零元"
  } else {
    const intStr = String(intPart)
    const len = intStr.length
    let lastWasZero = false
    let sectionResult = ''

    for (let i = 0; i < len; i++) {
      const digit = parseInt(intStr[i])
      const pos = len - 1 - i // 从右往左的位置
      const unitIndex = pos % 4
      const bigUnitIndex = Math.floor(pos / 4)

      if (digit === 0) {
        lastWasZero = true
        // 在万/亿节边界需要加大单位
        if (unitIndex === 0 && sectionResult !== '') {
          result += sectionResult + bigUnits[bigUnitIndex]
          sectionResult = ''
          lastWasZero = false
        }
      } else {
        if (lastWasZero) {
          sectionResult += '零'
          lastWasZero = false
        }
        sectionResult += digits[digit] + units[unitIndex]
        if (unitIndex === 0) {
          result += sectionResult + bigUnits[bigUnitIndex]
          sectionResult = ''
        }
      }
    }
    if (sectionResult) {
      result += sectionResult
    }
    result += '元'
  }

  // 处理小数部分
  if (decPart === 0) {
    result += '整'
  } else {
    const jiao = Math.floor(decPart / 10)
    const fen = decPart % 10
    if (jiao > 0) {
      result += digits[jiao] + decUnits[0]
    } else if (intPart > 0) {
      result += '零'
    }
    if (fen > 0) {
      result += digits[fen] + decUnits[1]
    }
  }

  return result
}

/**
 * 触发打印
 * @param {string} el - 打印区域的 CSS 选择器
 * @param {string} title - 打印标题
 */
export function triggerPrint(el, title) {
  new VuePrintNext({
    el,
    popTitle: title || '打印预览',
    noPrintSelector: '.no-print'
  })
}

/**
 * 安全取值，null/undefined 返回 '-'
 * @param {*} val - 值
 * @param {string} fallback - 默认值
 * @returns {string}
 */
export function safeText(val, fallback = '-') {
  if (val === null || val === undefined || val === '') return fallback
  return String(val)
}
