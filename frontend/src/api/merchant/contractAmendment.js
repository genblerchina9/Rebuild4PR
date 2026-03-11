import request from '@/utils/request'

// 创建变更申请（只返回 amendmentId）
export function createAmendment(contractId) {
  return request({
    url: `/merchant/contract/amendment/create/${contractId}`,
    method: 'post'
  })
}

// 修改变更申请
export function updateAmendment(data) {
  return request({
    url: '/merchant/contract/amendment/update',
    method: 'put',
    data
  })
}

// 获取变更详情
export function getAmendmentDetail(amendmentId) {
  return request({
    url: `/merchant/contract/amendment/${amendmentId}`,
    method: 'get'
  })
}

// 获取合同的变更记录列表
export function getAmendmentList(contractId) {
  return request({
    url: `/merchant/contract/amendment/list/${contractId}`,
    method: 'get'
  })
}

// 提交变更审批
export function submitAmendment(amendmentId) {
  return request({
    url: `/merchant/contract/amendment/submit/${amendmentId}`,
    method: 'post'
  })
}

// 删除变更草稿
export function deleteAmendment(amendmentId) {
  return request({
    url: `/merchant/contract/amendment/${amendmentId}`,
    method: 'delete'
  })
}

// 获取合同变更页面数据（独立页面）
export function getAmendmentPage(contractId) {
  return request({
    url: `/merchant/contract/amendment/page/${contractId}`,
    method: 'get'
  })
}

// 获取变更详情（独立页面）
export function getAmendmentPageDetail(amendmentId) {
  return request({
    url: `/merchant/contract/amendment/detail/${amendmentId}`,
    method: 'get'
  })
}

// 保存变更（完整数据）
export function saveAmendment(data) {
  return request({
    url: '/merchant/contract/amendment/save',
    method: 'post',
    data
  })
}

// 获取合同详情（用于变更页面展示原合同信息）
export function getContractForAmendment(contractId) {
  return request({
    url: `/merchant/contract/amendment/contract/${contractId}`,
    method: 'get'
  })
}

// 撤回变更审批
export function withdrawAmendment(amendmentId) {
  return request({
    url: `/merchant/contract/amendment/withdraw/${amendmentId}`,
    method: 'post'
  })
}
