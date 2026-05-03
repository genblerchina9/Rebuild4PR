/**
 * 催缴通知 VO → hiprint 扁平数据映射
 */
import { formatMoney, formatDate, formatDateRange, chineseMoney, safeText } from '../composables/usePrint'

export function mapCollectionData(bills) {
  var list = bills || []
  var firstBill = list[0] || {}

  var totalAmount = list.reduce(function (sum, b) {
    var amount = Number(b.planAmount)
    return sum + (isNaN(amount) ? 0 : amount)
  }, 0)

  var totalLateFee = list.reduce(function (sum, b) {
    var amount = Number(b.lateFeeAmount)
    return sum + (isNaN(amount) ? 0 : amount)
  }, 0)

  var totalPaid = list.reduce(function (sum, b) {
    var amount = Number(b.paidAmount)
    return sum + (isNaN(amount) ? 0 : amount)
  }, 0)

  var totalOwed = totalAmount + totalLateFee - totalPaid

  var maxOverdueDays = list.reduce(function (max, b) {
    var days = Number(b.overdueDays) || 0
    return days > max ? days : max
  }, 0)

  return {
    // 商户信息
    merchantName: safeText(firstBill.merchantName),
    contractNo: safeText(firstBill.contractNo),
    brandName: safeText(firstBill.brandName),
    signCompanyName: safeText(firstBill.signCompanyName),
    assetName: safeText(firstBill.assetName),
    // 金额汇总
    totalAmount: formatMoney(totalAmount),
    totalLateFee: formatMoney(totalLateFee),
    totalPaid: formatMoney(totalPaid),
    totalOwed: formatMoney(totalOwed),
    totalOwedCN: chineseMoney(totalOwed),
    maxOverdueDays: String(maxOverdueDays),
    // 表格数据
    bills: list.map(function (b, idx) {
      return {
        index: idx + 1,
        billNo: safeText(b.billNo),
        periodRange: formatDateRange(b.periodStart, b.periodEnd),
        planAmount: formatMoney(b.planAmount),
        dueDate: formatDate(b.dueDate),
        overdueDays: safeText(b.overdueDays),
        lateFeeAmount: formatMoney(b.lateFeeAmount),
      }
    }),
  }
}
