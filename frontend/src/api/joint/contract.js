import request from '@/utils/request'

// ==================== 合同基础操作 ====================

// 分页查询合同列表
export function getContractPage(params) {
  return request({
    url: '/joint-contract/page',
    method: 'get',
    params
  })
}

// 获取合同详情
export function getContractDetail(id) {
  return request({
    url: `/joint-contract/${id}`,
    method: 'get'
  })
}

// 创建合同
export function createContract(data) {
  return request({
    url: '/joint-contract/create',
    method: 'post',
    data
  })
}

// 更新合同
export function updateContract(data) {
  return request({
    url: '/joint-contract/update',
    method: 'put',
    data
  })
}

// 删除合同
export function deleteContract(id) {
  return request({
    url: `/joint-contract/${id}`,
    method: 'delete'
  })
}

// 提交审批
export function submitForApproval(id) {
  return request({
    url: `/joint-contract/${id}/submit`,
    method: 'post'
  })
}

// ==================== 铺位关联操作 ====================

// 获取合同关联铺位列表
export function getContractShops(contractId) {
  return request({
    url: `/joint-contract/${contractId}/shops`,
    method: 'get'
  })
}

// 保存合同铺位关联
export function saveContractShops(contractId, shopIds) {
  return request({
    url: `/joint-contract/${contractId}/shops`,
    method: 'post',
    data: shopIds
  })
}

// ==================== 保底区段操作 ====================

// 获取保底区段列表
export function getGuaranteePeriods(contractId) {
  return request({
    url: `/joint-contract/${contractId}/periods`,
    method: 'get'
  })
}

// 保存保底区段
export function saveGuaranteePeriods(contractId, data) {
  return request({
    url: `/joint-contract/${contractId}/periods`,
    method: 'post',
    data
  })
}

// 生成月度分解
export function generateMonthlyBreakdown(contractId) {
  return request({
    url: `/joint-contract/${contractId}/generate-monthly`,
    method: 'post'
  })
}

// 获取月度分解列表
export function getMonthlyBreakdown(contractId) {
  return request({
    url: `/joint-contract/${contractId}/monthly`,
    method: 'get'
  })
}

// ==================== 扣率设置操作 ====================

// 获取扣率设置列表
export function getCommissionRates(contractId) {
  return request({
    url: `/joint-contract/${contractId}/rates`,
    method: 'get'
  })
}

// 保存扣率设置
export function saveCommissionRates(contractId, data) {
  return request({
    url: `/joint-contract/${contractId}/rates`,
    method: 'post',
    data
  })
}

// ==================== 费用管理操作 ====================

// 获取支付手续费列表
export function getPaymentFees(contractId) {
  return request({
    url: `/joint-contract/${contractId}/payment-fees`,
    method: 'get'
  })
}

// 保存支付手续费
export function savePaymentFees(contractId, data) {
  return request({
    url: `/joint-contract/${contractId}/payment-fees`,
    method: 'post',
    data
  })
}

// ==================== 续签/变更/终止 ====================

// 撤回审批
export function withdrawContract(id) {
  return request({
    url: `/joint-contract/${id}/withdraw`,
    method: 'post'
  })
}

// 续签合同
export function renewContract(contractId, data) {
  return request({
    url: `/joint-contract/${contractId}/renew`,
    method: 'post',
    data
  })
}

// 变更合同
export function changeContract(contractId, data) {
  return request({
    url: `/joint-contract/${contractId}/change`,
    method: 'post',
    data
  })
}

// 终止合同
export function terminateContract(contractId, reason) {
  return request({
    url: `/joint-contract/${contractId}/terminate`,
    method: 'post',
    data: reason,
    headers: { 'Content-Type': 'text/plain' }
  })
}
