/**
 * 意向单 VO → hiprint 扁平数据映射
 */
import { formatMoney, formatDate, safeText, chineseMoney } from '../composables/usePrint'

export function mapIntentionData(intentionData, feeItems) {
  var totalFeeAmount = (feeItems || []).reduce(function (sum, f) {
    var amount = Number(f.amount)
    return sum + (isNaN(amount) ? 0 : amount)
  }, 0)

  return {
    // 意向基本信息
    intentionNo: safeText(intentionData.intentionNo),
    confirmationNo: safeText(intentionData.confirmationNo),
    confirmationStatus: safeText(intentionData.confirmationStatus),
    intentionStatus: safeText(intentionData.intentionStatus),
    intentionDate: formatDate(intentionData.intentionDate, 'YYYY年MM月DD日'),
    expiryDate: formatDate(intentionData.expiryDate, 'YYYY年MM月DD日'),
    // 商户信息
    merchantName: safeText(intentionData.merchantName),
    brandName: safeText(intentionData.brandName),
    signCompany: safeText(intentionData.signCompany),
    brandContact: safeText(intentionData.brandContact),
    brandPhone: safeText(intentionData.brandPhone),
    // 铺位信息
    assetName: safeText(intentionData.assetName),
    proposedArea: safeText(intentionData.proposedArea),
    // 租赁条件
    proposedRent: formatMoney(intentionData.proposedRent),
    rentCalculation: safeText(intentionData.rentCalculation),
    managementFee: formatMoney(intentionData.managementFee),
    commissionRate: safeText(intentionData.commissionRate),
    guaranteedAmount: formatMoney(intentionData.guaranteedAmount),
    proposedStartDate: formatDate(intentionData.proposedStartDate, 'YYYY年MM月DD日'),
    proposedEndDate: formatDate(intentionData.proposedEndDate, 'YYYY年MM月DD日'),
    rentFreePeriod: safeText(intentionData.rentFreePeriod),
    annualIncreaseRate: safeText(intentionData.annualIncreaseRate),
    // 费用信息
    totalFeeAmount: formatMoney(totalFeeAmount),
    totalFeeAmountChinese: chineseMoney(totalFeeAmount),
    // 其他
    businessPlan: safeText(intentionData.businessPlan),
    specialRequirements: safeText(intentionData.specialRequirements),
    remark: safeText(intentionData.remark),
    // 费用明细表
    feeItems: (feeItems || []).map(function (f, idx) {
      return {
        index: idx + 1,
        feeItemName: safeText(f.feeItemName),
        amount: formatMoney(f.amount),
        status: safeText(f.status),
        remark: safeText(f.remark),
      }
    }),
  }
}
