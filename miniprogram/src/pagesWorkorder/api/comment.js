import request from '@/utils/request'

/**
 * 获取工单评论列表
 * @param {string|number} orderId - 工单ID
 */
export function getWorkOrderComments(orderId) {
  return request.get('/mobile/wo/' + orderId + '/comments')
}

/**
 * 添加工单评论
 * @param {string|number} orderId - 工单ID
 * @param {Object} data - { content, images }
 */
export function addWorkOrderComment(orderId, data) {
  return request.post('/mobile/wo/' + orderId + '/comment', data)
}
