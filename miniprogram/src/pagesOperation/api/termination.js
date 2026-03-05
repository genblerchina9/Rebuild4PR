import request from '@/utils/request'

/**
 * 商户退场记录列表
 * @param {Object} params - { page, size, status }
 */
export function getTerminationList(params) {
  return request.get('/mobile/termination/my-list', params)
}

/**
 * 退场详情 + 审批时间线
 * @param {string|number} id
 */
export function getTerminationDetail(id) {
  return request.get('/mobile/termination/' + id)
}

/**
 * 费用结算明细
 * @param {string|number} id
 */
export function getTerminationSettlement(id) {
  return request.get('/mobile/termination/' + id + '/settlement')
}

/**
 * 确认物品交还
 * @param {string|number} id
 * @param {Object} data - { images, remark }
 */
export function confirmHandover(id, data) {
  return request.post('/mobile/termination/' + id + '/handover', data)
}
