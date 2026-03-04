/**
 * 合同 VO → hiprint 扁平数据映射
 */
import { formatMoney, formatDate, formatDateRange, chineseMoney, safeText } from '../composables/usePrint'

export function mapContractData(contractData, paymentPlans) {
  const totalPlanAmount = (paymentPlans || []).reduce(function (sum, p) {
    var amount = Number(p.planAmount)
    return sum + (isNaN(amount) ? 0 : amount)
  }, 0)

  return {
    // 甲方信息
    orgName: safeText(contractData.orgName),
    deptName: safeText(contractData.deptName),
    signPerson: safeText(contractData.signPerson),
    // 乙方信息
    merchantName: safeText(contractData.merchantName),
    brandName: safeText(contractData.brandName),
    signCompany: safeText(contractData.signCompany),
    // 合同基本信息
    contractNo: safeText(contractData.contractNo),
    assetName: safeText(contractData.assetName),
    leaseArea: safeText(contractData.leaseArea),
    businessType: safeText(contractData.businessType),
    // 合同期限
    contractStart: formatDate(contractData.contractStart, 'YYYY年MM月DD日'),
    contractEnd: formatDate(contractData.contractEnd, 'YYYY年MM月DD日'),
    contractPeriod: formatDateRange(contractData.contractStart, contractData.contractEnd),
    renovationStart: formatDate(contractData.renovationStart, 'YYYY年MM月DD日'),
    renovationEnd: formatDate(contractData.renovationEnd, 'YYYY年MM月DD日'),
    openingDate: formatDate(contractData.openingDate, 'YYYY年MM月DD日'),
    // 租金与费用
    rentCalculation: safeText(contractData.rentCalculation),
    standardRent: formatMoney(contractData.standardRent),
    managementFee: formatMoney(contractData.managementFee),
    promotionFund: formatMoney(contractData.promotionFund),
    commissionRate: safeText(contractData.commissionRate),
    guaranteedAmount: formatMoney(contractData.guaranteedAmount),
    salesCollectionMethod: safeText(contractData.salesCollectionMethod),
    // 优惠与递增
    rentFreePeriod: safeText(contractData.rentFreePeriod),
    operationFreePeriod: safeText(contractData.operationFreePeriod),
    annualIncreaseRate: safeText(contractData.annualIncreaseRate),
    increaseCycle: safeText(contractData.increaseCycle),
    // 押金与付款
    depositAmount: formatMoney(contractData.depositAmount),
    depositAmountCN: chineseMoney(contractData.depositAmount),
    depositMonths: safeText(contractData.depositMonths),
    paymentMethod: safeText(contractData.paymentMethod),
    paymentCollectionType: safeText(contractData.paymentCollectionType),
    // 其他
    specialTerms: safeText(contractData.specialTerms),
    totalPlanAmount: formatMoney(totalPlanAmount),
    totalPlanAmountCN: chineseMoney(totalPlanAmount),
    // 表格数据
    paymentPlans: (paymentPlans || []).map(function (p) {
      return {
        periodNum: safeText(p.periodNum),
        periodRange: formatDateRange(p.periodStart, p.periodEnd),
        planAmount: formatMoney(p.planAmount),
        dueDate: formatDate(p.dueDate),
      }
    }),
  }
}
