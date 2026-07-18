/**
 * DataMapper 注册中心
 * 根据业务类型返回对应的数据映射函数
 */
import { mapContractData } from './contractMapper'
import { mapBillData } from './billMapper'
import { mapMonthlyFeeData } from './monthlyFeeMapper'
import { mapRenovationData } from './renovationMapper'
import { mapCollectionData } from './collectionMapper'
import { mapIntentionData } from './intentionMapper'
import { mapPurchaseOrderData } from './purchaseOrderMapper'

/**
 * templateKey → mapper 函数映射
 * 每个 mapper 接收业务数据，返回 hiprint 需要的扁平对象
 */
var MAPPER_MAP = {
  CONTRACT: mapContractData,
  BILL: mapBillData,
  MONTHLY_FEE: mapMonthlyFeeData,
  RENOVATION_NOTICE: mapRenovationData,
  COLLECTION_NOTICE: mapCollectionData,
  INTENTION: mapIntentionData,
  PURCHASE_ORDER: mapPurchaseOrderData,
}

/**
 * 根据业务类型获取数据映射函数
 * @param {string} templateKey - 业务类型 key
 * @returns {Function|null} 映射函数
 */
export function getDataMapper(templateKey) {
  return MAPPER_MAP[templateKey] || null
}
