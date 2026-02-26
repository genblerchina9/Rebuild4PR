import request from '@/utils/request'

// ==================== 意向金费用配置接口 ====================

// 获取费用项目列表（从fee_item配置）
export function getFeeItemList(intentionId) {
  return request({
    url: `/merchant/intention-deposit/fee-item-list/${intentionId}`,
    method: 'get'
  })
}

// 获取已配置的费用列表
export function getConfiguredFees(intentionId) {
  return request({
    url: `/merchant/intention-deposit/fee-list/${intentionId}`,
    method: 'get'
  })
}

// 保存费用配置
export function saveFees(intentionId, data) {
  return request({
    url: `/merchant/intention-deposit/fee-save/${intentionId}`,
    method: 'post',
    data
  })
}

// 删除费用配置
export function deleteFees(intentionId) {
  return request({
    url: `/merchant/intention-deposit/fee-delete/${intentionId}`,
    method: 'delete'
  })
}

// 计算意向金总额
export function calculateTotalAmount(intentionId) {
  return request({
    url: `/merchant/intention-deposit/fee-total/${intentionId}`,
    method: 'get'
  })
}

// ==================== 收款记录接口 ====================

// 分页查询收款记录
export function getRecordPage(params) {
  return request({
    url: '/merchant/intention-deposit/record/page',
    method: 'get',
    params
  })
}

// 获取收款记录列表
export function getRecordList(intentionId) {
  return request({
    url: `/merchant/intention-deposit/record/list/${intentionId}`,
    method: 'get'
  })
}

// 录入收款
export function receivePayment(data) {
  return request({
    url: '/merchant/intention-deposit/record/receive',
    method: 'post',
    data
  })
}

// 获取可抵扣金额
export function getAvailableDeduct(intentionId) {
  return request({
    url: `/merchant/intention-deposit/record/available-deduct/${intentionId}`,
    method: 'get'
  })
}

// 发起抵扣
export function deductDeposit(id, data) {
  return request({
    url: `/merchant/intention-deposit/record/${id}/deduct`,
    method: 'put',
    data
  })
}

// 申请退款
export function applyRefund(id, data) {
  return request({
    url: `/merchant/intention-deposit/record/${id}/refund-apply`,
    method: 'put',
    data
  })
}

// 批准退款
export function approveRefund(id) {
  return request({
    url: `/merchant/intention-deposit/record/${id}/refund-approve`,
    method: 'put'
  })
}

// 完成退款
export function completeRefund(id, data) {
  return request({
    url: `/merchant/intention-deposit/record/${id}/refund-complete`,
    method: 'put',
    data
  })
}
