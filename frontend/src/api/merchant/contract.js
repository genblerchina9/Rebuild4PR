import request from '@/utils/request'

// 分页查询合同列表（支持 keyword, contractStatus, merchantId, assetId）
export function getContractPage(params) {
  return request({
    url: '/merchant/contract/page',
    method: 'get',
    params
  })
}

// 获取合同详情
export function getContractDetail(id) {
  return request({
    url: `/merchant/contract/${id}`,
    method: 'get'
  })
}

// 创建合同
export function createContract(data) {
  return request({
    url: '/merchant/contract/create',
    method: 'post',
    data
  })
}

// 更新合同
export function updateContract(data) {
  return request({
    url: '/merchant/contract/update',
    method: 'put',
    data
  })
}

// 删除合同
export function deleteContract(id) {
  return request({
    url: `/merchant/contract/${id}`,
    method: 'delete'
  })
}

// 更新合同状态
export function updateContractStatus(id, status) {
  return request({
    url: `/merchant/contract/${id}/status/${status}`,
    method: 'put'
  })
}

// 查询所有生效合同列表（开业筹备用，支持关键字搜索）
export function getActiveContractList(keyword) {
  return request({
    url: '/merchant/contract/active-list',
    method: 'get',
    params: { keyword }
  })
}

// 根据铺位ID查询生效合同
export function getActiveContractByAssetId(assetId) {
  return request({
    url: `/merchant/contract/by-asset/${assetId}`,
    method: 'get'
  })
}

// 从意向结转创建合同
export function createContractFromIntention(intentionId) {
  return request({
    url: `/merchant/contract/from-intention/${intentionId}`,
    method: 'post'
  })
}

// ==================== 审批相关 ====================

// 提交合同审批
export function submitForApproval(contractId) {
  return request({
    url: `/merchant/contract/approval/submit/${contractId}`,
    method: 'post'
  })
}

// 审批通过（降级入口）
export function approveContract(contractId, remark) {
  return request({
    url: `/merchant/contract/approval/approve/${contractId}`,
    method: 'post',
    params: { remark }
  })
}

// 审批驳回（降级入口）
export function rejectContract(contractId, remark) {
  return request({
    url: `/merchant/contract/approval/reject/${contractId}`,
    method: 'post',
    params: { remark }
  })
}

// ==================== 续签相关 ====================

// 发起续签（创建续签合同草稿）
export function renewContract(contractId) {
  return request({
    url: `/merchant/contract/renew/${contractId}`,
    method: 'post'
  })
}

// 获取续签对比数据
export function getRenewalCompare(newId) {
  return request({
    url: `/merchant/contract/renewal-compare/${newId}`,
    method: 'get'
  })
}

// 查询合同链路
export function getContractChain(contractId) {
  return request({
    url: `/merchant/contract/chain/${contractId}`,
    method: 'get'
  })
}

// ==================== 历史版本相关 ====================

// 合同历史版本列表
export function getContractHistory(contractId) {
  return request({
    url: `/merchant/contract/history/${contractId}`,
    method: 'get'
  })
}

// 历史版本详情（只读快照）
export function getHistoryDetail(historyId) {
  return request({
    url: `/merchant/contract/history/detail/${historyId}`,
    method: 'get'
  })
}

// 与当前版本的差异对比
export function getHistoryCompare(historyId) {
  return request({
    url: `/merchant/contract/history/compare/${historyId}`,
    method: 'get'
  })
}
