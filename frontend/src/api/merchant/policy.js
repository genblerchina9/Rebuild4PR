import request from '@/utils/request'

// 获取招商政策分页列表（支持 policyLevel、year 参数）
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

// ========== 资源政策相关 ==========

// 查询大政策下的资源政策列表
export function getAssetPolicies(parentId, params) {
  return request({
    url: `/merchant/policy/${parentId}/assets`,
    method: 'get',
    params
  })
}

// 从大政策快照创建资源政策
export function createAssetPolicy(parentId, assetId) {
  return request({
    url: `/merchant/policy/${parentId}/assets/create`,
    method: 'post',
    data: { assetId }
  })
}

// 批量创建资源政策
export function batchCreateAssetPolicies(parentId, assetIds) {
  return request({
    url: `/merchant/policy/${parentId}/assets/batch`,
    method: 'post',
    data: assetIds
  })
}

// 查询可用资源列表（排除已绑定的）
export function getAvailableAssets(parentId, params) {
  return request({
    url: `/merchant/policy/${parentId}/available-assets`,
    method: 'get',
    params
  })
}
