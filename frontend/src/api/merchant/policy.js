import request from '@/utils/request'

// 获取招商政策分页列表
export function getPolicyPage(params) {
  return request({
    url: '/merchant/policy/page',
    method: 'get',
    params
  })
}

// 获取招商政策列表
export function getPolicyList(params) {
  return request({
    url: '/merchant/policy/list',
    method: 'get',
    params
  })
}

// 根据ID获取招商政策详情
export function getPolicyById(id) {
  return request({
    url: `/merchant/policy/${id}`,
    method: 'get'
  })
}

// 创建招商政策
export function createPolicy(data) {
  return request({
    url: '/merchant/policy/create',
    method: 'post',
    data
  })
}

// 更新招商政策
export function updatePolicy(data) {
  return request({
    url: '/merchant/policy/update',
    method: 'put',
    data
  })
}

// 删除招商政策
export function deletePolicy(id) {
  return request({
    url: `/merchant/policy/${id}`,
    method: 'delete'
  })
}

// 批量删除招商政策
export function deletePolicies(ids) {
  return request({
    url: '/merchant/policy/batch',
    method: 'delete',
    data: ids
  })
}

// 更新招商政策状态
export function updatePolicyStatus(id, status) {
  return request({
    url: `/merchant/policy/${id}/status/${status}`,
    method: 'put'
  })
}

// 根据业态ID获取政策列表
export function getPoliciesByBusinessType(businessTypeId) {
  return request({
    url: `/merchant/policy/business-type/${businessTypeId}`,
    method: 'get'
  })
}

// 根据政策类型获取政策列表
export function getPoliciesByType(policyType) {
  return request({
    url: `/merchant/policy/type/${policyType}`,
    method: 'get'
  })
}

// 获取有效政策列表
export function getActivePolicies() {
  return request({
    url: '/merchant/policy/active',
    method: 'get'
  })
}
