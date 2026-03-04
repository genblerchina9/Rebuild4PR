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
export function getLeaseRateAnalysis() {
  return request({
    url: '/report/asset/lease-rate',
    method: 'get'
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
export function getLeasingProgress() {
  return request({
    url: '/report/leasing/progress',
    method: 'get'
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
export function getCollectionAlert() {
  return request({
    url: '/report/finance/collection-alert',
    method: 'get'
  })
}
