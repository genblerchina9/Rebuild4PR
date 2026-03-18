import request from '@/utils/request'

/**
 * 商户提交付款凭证
 * @param {Object} data - 凭证数据
 * @returns {Promise}
 */
export function submitVoucher(data) {
  return request.post('/merchant/payment-voucher/submit', data)
}

/**
 * 根据账单ID查询凭证列表
 * @param {Number} planId - 账单ID
 * @returns {Promise}
 */
export function getVouchersByPlan(planId) {
  return request.get('/merchant/payment-voucher/plan/' + planId)
}
