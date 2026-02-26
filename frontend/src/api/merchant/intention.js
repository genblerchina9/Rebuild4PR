import request from '@/utils/request'

// 获取意向管理分页列表
export function getIntentionPage(params) {
  return request({
    url: '/merchant/intention/page',
    method: 'get',
    params
  })
}

// 获取意向管理列表
export function getIntentionList(params) {
  return request({
    url: '/merchant/intention/list',
    method: 'get',
    params
  })
}

// 根据ID获取意向管理详情
export function getIntentionById(id) {
  return request({
    url: `/merchant/intention/${id}`,
    method: 'get'
  })
}

// 创建意向管理
export function createIntention(data) {
  return request({
    url: '/merchant/intention/create',
    method: 'post',
    data
  })
}

// 更新意向管理
export function updateIntention(data) {
  return request({
    url: '/merchant/intention/update',
    method: 'put',
    data
  })
}

// 删除意向管理
export function deleteIntention(id) {
  return request({
    url: `/merchant/intention/${id}`,
    method: 'delete'
  })
}

// 批量删除意向管理
export function deleteIntentions(ids) {
  return request({
    url: '/merchant/intention/batch',
    method: 'delete',
    data: ids
  })
}

// 更新意向管理状态
export function updateIntentionStatus(id, status) {
  return request({
    url: `/merchant/intention/${id}/status/${status}`,
    method: 'put'
  })
}

// 更新意向状态
export function updateIntentionBusinessStatus(id, intentionStatus) {
  return request({
    url: `/merchant/intention/${id}/intention-status/${intentionStatus}`,
    method: 'put'
  })
}

// 转合同
export function convertToContract(id, contractId) {
  return request({
    url: `/merchant/intention/${id}/convert`,
    method: 'put',
    params: { contractId }
  })
}

// 取消意向
export function cancelIntention(id) {
  return request({
    url: `/merchant/intention/${id}/cancel`,
    method: 'put'
  })
}

// 根据商户ID获取意向列表
export function getIntentionsByMerchant(merchantId) {
  return request({
    url: `/merchant/intention/merchant/${merchantId}`,
    method: 'get'
  })
}

// 根据资产ID获取意向列表
export function getIntentionsByAsset(assetId) {
  return request({
    url: `/merchant/intention/asset/${assetId}`,
    method: 'get'
  })
}

// 根据意向状态获取意向列表
export function getIntentionsByStatus(intentionStatus) {
  return request({
    url: `/merchant/intention/status/${intentionStatus}`,
    method: 'get'
  })
}

// 获取有效意向列表
export function getActiveIntentions() {
  return request({
    url: '/merchant/intention/active',
    method: 'get'
  })
}

// 获取即将到期意向列表
export function getExpiringIntentions() {
  return request({
    url: '/merchant/intention/expiring',
    method: 'get'
  })
}

// 获取意向统计信息
export function getIntentionStatistics() {
  return request({
    url: '/merchant/intention/statistics',
    method: 'get'
  })
}

// ==================== 意向确认相关接口 ====================

// 生成确认单编号
export function generateConfirmNo() {
  return request({
    url: '/merchant/intention/confirm/generate-no',
    method: 'get'
  })
}

// 提交确认单审核
export function submitConfirm(id) {
  return request({
    url: `/merchant/intention/${id}/confirm/submit`,
    method: 'put'
  })
}

// 审核通过确认单
export function approveConfirm(id) {
  return request({
    url: `/merchant/intention/${id}/confirm/approve`,
    method: 'put'
  })
}

// 拒绝确认单
export function rejectConfirm(id, reason) {
  return request({
    url: `/merchant/intention/${id}/confirm/reject`,
    method: 'put',
    params: { reason }
  })
}

// 品牌方确认
export function brandConfirm(id, data) {
  return request({
    url: `/merchant/intention/${id}/confirm/brand`,
    method: 'put',
    data
  })
}

// 作废确认单
export function voidConfirm(id) {
  return request({
    url: `/merchant/intention/${id}/confirm/void`,
    method: 'put'
  })
}

// 检查确认单编号
export function checkConfirmNo(confirmNo) {
  return request({
    url: '/merchant/intention/confirm/check-no',
    method: 'get',
    params: { confirmNo }
  })
}
