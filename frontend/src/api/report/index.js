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
