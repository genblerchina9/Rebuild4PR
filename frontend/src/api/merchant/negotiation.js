import request from '@/utils/request'

// 获取洽谈记录分页列表
export function getNegotiationPage(params) {
  return request({
    url: '/merchant/negotiation/page',
    method: 'get',
    params
  })
}

// 获取洽谈记录列表
export function getNegotiationList(params) {
  return request({
    url: '/merchant/negotiation/list',
    method: 'get',
    params
  })
}

// 根据ID获取洽谈记录详情
export function getNegotiationById(id) {
  return request({
    url: `/merchant/negotiation/${id}`,
    method: 'get'
  })
}

// 创建洽谈记录
export function createNegotiation(data) {
  return request({
    url: '/merchant/negotiation/create',
    method: 'post',
    data
  })
}

// 更新洽谈记录
export function updateNegotiation(data) {
  return request({
    url: '/merchant/negotiation/update',
    method: 'put',
    data
  })
}

// 删除洽谈记录
export function deleteNegotiation(id) {
  return request({
    url: `/merchant/negotiation/${id}`,
    method: 'delete'
  })
}

// 批量删除洽谈记录
export function deleteNegotiations(ids) {
  return request({
    url: '/merchant/negotiation/batch',
    method: 'delete',
    data: ids
  })
}

// 更新洽谈记录状态
export function updateNegotiationStatus(id, status) {
  return request({
    url: `/merchant/negotiation/${id}/status/${status}`,
    method: 'put'
  })
}

// 根据商户ID获取洽谈记录
export function getNegotiationsByMerchant(merchantId) {
  return request({
    url: `/merchant/negotiation/merchant/${merchantId}`,
    method: 'get'
  })
}

// 根据任务ID获取洽谈记录
export function getNegotiationsByTask(taskId) {
  return request({
    url: `/merchant/negotiation/task/${taskId}`,
    method: 'get'
  })
}

// 根据洽谈方式获取洽谈记录
export function getNegotiationsByType(negotiationType) {
  return request({
    url: `/merchant/negotiation/type/${negotiationType}`,
    method: 'get'
  })
}

// 根据洽谈结果获取洽谈记录
export function getNegotiationsByResult(result) {
  return request({
    url: `/merchant/negotiation/result/${result}`,
    method: 'get'
  })
}

// 获取今日洽谈记录
export function getTodayNegotiations() {
  return request({
    url: '/merchant/negotiation/today',
    method: 'get'
  })
}

// 获取待跟进洽谈记录
export function getPendingFollowUps() {
  return request({
    url: '/merchant/negotiation/pending-follow',
    method: 'get'
  })
}

// 获取洽谈统计信息
export function getNegotiationStatistics() {
  return request({
    url: '/merchant/negotiation/statistics',
    method: 'get'
  })
}

// 根据意向ID获取洽谈记录
export function getNegotiationsByIntention(intentionId) {
  return request({
    url: `/merchant/negotiation/intention/${intentionId}`,
    method: 'get'
  })
}
