/**
 * 月度费用 VO → hiprint 扁平数据映射
 */
import { formatMoney, formatDate, formatDateRange, safeText } from '../composables/usePrint'

var FEE_TYPE_MAP = {
  NORMAL: '正常',
  ADJUST: '调整',
  REDUCE: '减免',
  SUPPLEMENT: '补充',
}

var FEE_SOURCE_MAP = {
  CONTRACT: '合同',
  MANUAL: '手工',
  PLAN: '计划',
}

function formatDiscount(rate) {
  if (rate === null || rate === undefined || rate === '') return '-'
  var num = Number(rate)
  if (isNaN(num)) return '-'
  return (num * 100).toFixed(0) + '%'
}

export function mapMonthlyFeeData(contractInfo, fees) {
  var totalOriginal = (fees || []).reduce(function (sum, f) {
    var amount = Number(f.originalAmount)
    return sum + (isNaN(amount) ? 0 : amount)
  }, 0)

  var totalActual = (fees || []).reduce(function (sum, f) {
    var amount = Number(f.actualAmount)
    return sum + (isNaN(amount) ? 0 : amount)
  }, 0)

  var totalFree = (fees || []).reduce(function (sum, f) {
    if (f.isFree !== 1) return sum
    var amount = Number(f.actualAmount)
    return sum + (isNaN(amount) ? 0 : amount)
  }, 0)

  return {
    // 合同信息
    contractNo: safeText(contractInfo.contractNo),
    merchantName: safeText(contractInfo.merchantName),
    brandName: safeText(contractInfo.brandName),
    assetName: safeText(contractInfo.assetName),
    leaseArea: safeText(contractInfo.leaseArea),
    contractPeriod: formatDateRange(contractInfo.contractStart, contractInfo.contractEnd),
    // 金额汇总
    totalOriginal: formatMoney(totalOriginal),
    totalActual: formatMoney(totalActual),
    totalFree: formatMoney(totalFree),
    // 表格数据
    fees: (fees || []).map(function (f, idx) {
      return {
        index: idx + 1,
        yearMonth: safeText(f.yearMonth),
        periodNum: safeText(f.periodNum),
        feeItemName: safeText(f.feeItemName),
        feeTypeLabel: FEE_TYPE_MAP[f.feeType] || safeText(f.feeType),
        feeSourceLabel: FEE_SOURCE_MAP[f.feeSource] || safeText(f.feeSource),
        originalAmount: formatMoney(f.originalAmount),
        discountRate: formatDiscount(f.discountRate),
        actualAmount: formatMoney(f.actualAmount),
        isFreeLabel: f.isFree === 1 ? '是' : '',
        isIncreaseLabel: f.isIncreaseApplied === 1 ? '是' : '',
      }
    }),
  }
}
