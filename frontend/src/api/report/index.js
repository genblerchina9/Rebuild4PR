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

// ==================== Phase 3: 销售分析报表 ====================

/**
 * R1 销售日报
 */
export function getR1Daily(params) {
  return request({ url: '/report/sales-analysis/r1-daily', method: 'get', params })
}

/**
 * R2 销售月报
 */
export function getR2Monthly(params) {
  return request({ url: '/report/sales-analysis/r2-monthly', method: 'get', params })
}

/**
 * R3 销售明细
 */
export function getR3Detail(params) {
  return request({ url: '/report/sales-analysis/r3-detail', method: 'get', params })
}

/**
 * R4 销售排行
 */
export function getR4Ranking(params) {
  return request({ url: '/report/sales-analysis/r4-ranking', method: 'get', params })
}

/**
 * R5 销售结构
 */
export function getR5Structure(params) {
  return request({ url: '/report/sales-analysis/r5-structure', method: 'get', params })
}

/**
 * R6 客单分析
 */
export function getR6Customer(params) {
  return request({ url: '/report/sales-analysis/r6-customer', method: 'get', params })
}

/**
 * R7 退货分析
 */
export function getR7Return(params) {
  return request({ url: '/report/sales-analysis/r7-return', method: 'get', params })
}

/**
 * R8 销售趋势
 */
export function getR8Trend(params) {
  return request({ url: '/report/sales-analysis/r8-trend', method: 'get', params })
}

// ==================== Phase 3: 联营分析报表 ====================

/**
 * R9 佣金点数分析
 */
export function getR9Commission(params) {
  return request({ url: '/report/joint-analysis/r9-commission', method: 'get', params })
}

/**
 * R10 履约保函跟踪
 */
export function getR10Guarantee(params) {
  return request({ url: '/report/joint-analysis/r10-guarantee', method: 'get', params })
}

/**
 * R11 月结算款监控
 */
export function getR11Settlement(params) {
  return request({ url: '/report/joint-analysis/r11-settlement', method: 'get', params })
}

/**
 * R12 商户经营驾驶舱
 */
export function getR12Dashboard(params) {
  return request({ url: '/report/joint-analysis/r12-dashboard', method: 'get', params })
}

// ==================== Phase 3C: 自营收支报表 ====================

export function getR13Stock(params) {
  return request({ url: '/self/report/r13', method: 'get', params })
}

export function getR14StockDetail(params) {
  return request({ url: '/self/report/r14', method: 'get', params })
}

export function getR15Purchase(params) {
  return request({ url: '/self/report/r15', method: 'get', params })
}

export function getR16PurchaseDetail(params) {
  return request({ url: '/self/report/r16', method: 'get', params })
}

export function getR17Sales(params) {
  return request({ url: '/self/report/r17', method: 'get', params })
}

export function getR18SalesDetail(params) {
  return request({ url: '/self/report/r18', method: 'get', params })
}

export function getR19Profit(params) {
  return request({ url: '/self/report/r19', method: 'get', params })
}

// ==================== Phase 4A: 综合报表 ====================

/**
 * R20 商场总销售对比
 */
export function getR20SalesComparison(params) {
  return request({ url: '/self/report/r20', method: 'get', params })
}

/**
 * R21 业务结构占比
 */
export function getR21BusinessStructure(params) {
  return request({ url: '/self/report/r21', method: 'get', params })
}

/**
 * R22 坪效综合分析
 */
export function getR22AreaEfficiency(params) {
  return request({ url: '/self/report/r22', method: 'get', params })
}

/**
 * R23 经营驾驶舱
 */
export function getR23ExecutiveDashboard(params) {
  return request({ url: '/self/report/r23', method: 'get', params })
}
