/**
 * 账单 VO → hiprint 扁平数据映射
 */
import { formatMoney, formatDate, formatDateRange, chineseMoney, safeText } from '../composables/usePrint'

var FEE_TYPE_MAP = {
  NORMAL: '正常',
  ADJUST: '调整',
  REDUCE: '减免',
  SUPPLEMENT: '补充',
}

export function mapBillData(bill, fees) {
  var totalOriginal = (fees || []).reduce(function (sum, f) {
    var amount = Number(f.originalAmount)
    return sum + (isNaN(amount) ? 0 : amount)
  }, 0)

  var totalActual = (fees || []).reduce(function (sum, f) {
    if (f.isFree === 1) return sum
    var amount = Number(f.actualAmount)
    return sum + (isNaN(amount) ? 0 : amount)
  }, 0)

  var totalPaid = (fees || []).reduce(function (sum, f) {
    var amount = Number(f.paidAmount)
    return sum + (isNaN(amount) ? 0 : amount)
  }, 0)

  return {
    // 账单信息
    billNo: safeText(bill.billNo),
    billDate: formatDate(bill.billDate, 'YYYY年MM月DD日'),
    dueDate: formatDate(bill.dueDate, 'YYYY年MM月DD日'),
    periodNum: safeText(bill.periodNum),
    periodRange: formatDateRange(bill.periodStart, bill.periodEnd),
    // 商户信息
    merchantName: safeText(bill.merchantName),
    brandName: safeText(bill.brandName),
    contractNo: safeText(bill.contractNo),
    assetName: safeText(bill.assetName),
    signCompanyName: safeText(bill.signCompanyName),
    // 金额汇总
    totalOriginal: formatMoney(totalOriginal),
    totalActual: formatMoney(totalActual),
    totalPaid: formatMoney(totalPaid),
    totalUnpaid: formatMoney(totalActual - totalPaid),
    totalActualCN: chineseMoney(totalActual),
    // 表格数据
    fees: (fees || []).map(function (f, idx) {
      return {
        index: idx + 1,
        feeItemCode: safeText(f.feeItemCode),
        feeItemName: safeText(f.feeItemName),
        yearMonth: safeText(f.yearMonth),
        calcDesc: safeText(f.calcDesc),
        actualAmount: f.isFree === 1 ? '0.00 (免租)' : formatMoney(f.actualAmount),
        paidAmount: formatMoney(f.paidAmount),
        unpaidAmount: formatMoney(Number(f.actualAmount || 0) - Number(f.paidAmount || 0)),
      }
    }),
  }
}
