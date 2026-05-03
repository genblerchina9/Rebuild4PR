import request from '@/utils/request'

/**
 * 铺位台账总览
 */
export function getShopLedger(params) {
  return request({
    url: '/report/asset/shop-ledger',
    method: 'get',
    params
  })
}

/**
 * 出租率分析
 */
export function getLeaseRateAnalysis(params) {
  return request({
    url: '/report/asset/lease-rate',
    method: 'get',
    params
  })
}

/**
 * 空置铺位明细
 */
export function getVacantShops(params) {
  return request({
    url: '/report/asset/vacant-shops',
    method: 'get',
    params
  })
}

/**
 * 合同到期预警
 */
export function getContractExpiry(params) {
  return request({
    url: '/report/asset/contract-expiry',
    method: 'get',
    params
  })
}

/**
 * 招商进度总览
 */
export function getLeasingProgress(params) {
  return request({
    url: '/report/leasing/progress',
    method: 'get',
    params
  })
}

/**
 * 租金收入月报
 */
export function getRevenueMonthly(params) {
  return request({
    url: '/report/finance/revenue-monthly',
    method: 'get',
    params
  })
}

/**
 * 收缴率与欠租预警
 */
export function getCollectionAlert(params) {
  return request({
    url: '/report/finance/collection-alert',
    method: 'get',
    params
  })
}

// ==================== 营运报表 ====================

/**
 * 总经理驾驶舱KPI
 */
export function getDashboardKPI(params) {
  return request({
    url: '/report/dashboard/kpi',
    method: 'get',
    params
  })
}

/**
 * 销售坪效分析
 */
export function getSalesEfficiency(params) {
  return request({
    url: '/report/operation/sales-efficiency',
    method: 'get',
    params
  })
}

/**
 * 租户经营异动监控
 */
export function getMerchantAnomaly(params) {
  return request({
    url: '/report/operation/merchant-anomaly',
    method: 'get',
    params
  })
}

// ==================== P1报表 ====================

/**
 * 意向转化漏斗
 */
export function getConversionFunnel(params) {
  return request({
    url: '/report/leasing/conversion-funnel',
    method: 'get',
    params
  })
}

/**
 * 品牌与业态结构
 */
export function getBrandStructure(params) {
  return request({
    url: '/report/leasing/brand-structure',
    method: 'get',
    params
  })
}

/**
 * 业态规划及落位分析
 */
export function getPlanningAnalysis(params) {
  return request({
    url: '/report/leasing/planning-analysis',
    method: 'get',
    params
  })
}

/**
 * 销售额统计
 */
export function getSalesStatistics(params) {
  return request({
    url: '/report/operation/sales-statistics',
    method: 'get',
    params
  })
}

/**
 * 开业筹备进度
 */
export function getOpeningProgress(params) {
  return request({
    url: '/report/operation/opening-progress',
    method: 'get',
    params
  })
}

// ==================== 物业工单报表 ====================

/**
 * 物业工单统计
 */
export function getWorkOrderStatistics(params) {
  return request({
    url: '/report/property/work-order-statistics',
    method: 'get',
    params
  })
}

/**
 * 物业工单分布分析
 */
export function getWorkOrderDistribution(params) {
  return request({
    url: '/report/property/work-order-distribution',
    method: 'get',
    params
  })
}

/**
 * 物业工单效率分析
 */
export function getWorkOrderEfficiency(params) {
  return request({
    url: '/report/property/work-order-efficiency',
    method: 'get',
    params
  })
}

// ==================== 广告位经营报表 ====================

/**
 * 广告位经营概览
 */
export function getAdvertisingOverview(params) {
  return request({
    url: '/report/property/advertising-overview',
    method: 'get',
    params
  })
}

/**
 * 广告位经营分析
 */
export function getAdvertisingAnalysis(params) {
  return request({
    url: '/report/property/advertising-analysis',
    method: 'get',
    params
  })
}

// ==================== KPI考核报表 ====================

/**
 * 个人KPI
 */
export function getKpiPersonal(params) {
  return request({
    url: '/report/kpi/personal',
    method: 'get',
    params
  })
}

/**
 * 团队排名
 */
export function getKpiRanking(params) {
  return request({
    url: '/report/kpi/ranking',
    method: 'get',
    params
  })
}

/**
 * 管理层总览
 */
export function getKpiOverview(params) {
  return request({
    url: '/report/kpi/overview',
    method: 'get',
    params
  })
}

// ==================== P0: 新增报表 ====================

/**
 * 应收明细台账
 */
export function getReceivableDetail(params) {
  return request({
    url: '/report/finance/receivable-detail',
    method: 'get',
    params
  })
}

/**
 * 合同台账
 */
export function getContractLedger(params) {
  return request({
    url: '/report/asset/contract-ledger',
    method: 'get',
    params
  })
}

/**
 * 空置资产明细表
 */
export function getVacantAssetDetail(params) {
  return request({
    url: '/report/asset/vacant-asset-detail',
    method: 'get',
    params
  })
}

/**
 * 账龄分析表
 */
export function getAgingAnalysis(params) {
  return request({
    url: '/report/finance/aging-analysis',
    method: 'get',
    params
  })
}

// ==================== P1: 新增报表 ====================

/**
 * 收款对账表
 */
export function getPaymentReconciliation(params) {
  return request({
    url: '/report/finance/payment-reconciliation',
    method: 'get',
    params
  })
}

/**
 * 续签预警表
 */
export function getRenewalWarning(params) {
  return request({
    url: '/report/asset/renewal-warning',
    method: 'get',
    params
  })
}

/**
 * 洽谈跟进明细表
 */
export function getNegotiationDetail(params) {
  return request({
    url: '/report/leasing/negotiation-detail',
    method: 'get',
    params
  })
}

/**
 * 销售上报汇总表
 */
export function getSalesSummary(params) {
  return request({
    url: '/report/operation/sales-summary',
    method: 'get',
    params
  })
}

/**
 * 工单处理明细表
 */
export function getWorkOrderDetail(params) {
  return request({
    url: '/report/property/work-order-detail',
    method: 'get',
    params
  })
}

// ==================== P2: 新增报表 ====================

/**
 * 保证金台账
 */
export function getDepositLedger(params) {
  return request({
    url: '/report/finance/deposit-ledger',
    method: 'get',
    params
  })
}

/**
 * 意向转化明细表
 */
export function getIntentionConversion(params) {
  return request({
    url: '/report/leasing/intention-conversion',
    method: 'get',
    params
  })
}

/**
 * 租售比明细表
 */
export function getRentSalesRatio(params) {
  return request({
    url: '/report/operation/rent-sales-ratio',
    method: 'get',
    params
  })
}

/**
 * 能耗公摊分摊表
 */
export function getEnergyAllocation(params) {
  return request({
    url: '/report/property/energy-allocation',
    method: 'get',
    params
  })
}

/**
 * 逾期账款明细表
 */
export function getOverdueDetail(params) {
  return request({
    url: '/report/finance/overdue-detail',
    method: 'get',
    params
  })
}
