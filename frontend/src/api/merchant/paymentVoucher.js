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
  return request.get(`/merchant/payment-voucher/plan/${planId}`)
}

/**
 * 处理凭证（标记为已处理）
 * @param {Number} id - 凭证ID
 * @param {Object} data - 处理数据
 * @returns {Promise}
 */
export function processVoucher(id, data) {
  return request.put(`/merchant/payment-voucher/process/${id}`, data)
}

/**
 * 驳回凭证
 * @param {Number} id - 凭证ID
 * @param {Object} data - 驳回数据
 * @returns {Promise}
 */
export function rejectVoucher(id, data) {
  return request.put(`/merchant/payment-voucher/reject/${id}`, data)
}

/**
 * 分页查询待处理凭证
 * @param {Object} params - 查询参数
 * @returns {Promise}
 */
export function getPendingVoucherPage(params) {
  return request.get('/merchant/payment-voucher/pending-page', { params })
}
