/**
 * 装修通知 VO → hiprint 扁平数据映射
 */
import { formatMoney, formatDate, formatDateRange, safeText } from '../composables/usePrint'

var RENOVATION_TYPE_MAP = {
  STANDARD: '标准装修',
  SIMPLE: '简易装修',
  MAJOR: '重大改造',
}

export function mapRenovationData(renovation) {
  return {
    // 商户信息
    merchantName: safeText(renovation.merchantName),
    contractNo: safeText(renovation.contractNo),
    brandName: safeText(renovation.brandName),
    shopName: safeText(renovation.shopName),
    // 装修信息
    renovationTypeLabel: RENOVATION_TYPE_MAP[renovation.renovationType] || safeText(renovation.renovationType),
    renovationDescription: safeText(renovation.renovationDescription),
    renovationBudget: formatMoney(renovation.renovationBudget),
    renovationCompany: safeText(renovation.renovationCompany),
    constructionPermit: safeText(renovation.constructionPermit),
    // 时间安排
    plannedStartDate: formatDate(renovation.plannedStartDate, 'YYYY年MM月DD日'),
    plannedEndDate: formatDate(renovation.plannedEndDate, 'YYYY年MM月DD日'),
    renovationPeriod: formatDateRange(renovation.plannedStartDate, renovation.plannedEndDate),
    // 联系方式
    merchantContact: safeText(renovation.merchantContact),
    merchantContactPhone: safeText(renovation.merchantContactPhone),
    renovationManager: safeText(renovation.renovationManager),
    renovationManagerPhone: safeText(renovation.renovationManagerPhone),
    // 其他
    remark: safeText(renovation.remark),
  }
}
