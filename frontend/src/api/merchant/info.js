import request from '@/utils/request'

// 获取商户分页列表
export function getMerchantPage(params) {
  return request({
    url: '/merchant/info/page',
    method: 'get',
    params
  })
}

// 获取商户列表
export function getMerchantList(params) {
  return request({
    url: '/merchant/info/list',
    method: 'get',
    params
  })
}

// 根据ID获取商户详情
export function getMerchantById(id) {
  return request({
    url: `/merchant/info/${id}`,
    method: 'get'
  })
}

// 根据商户ID获取关联的品牌ID列表
export function getMerchantBrands(merchantId) {
  return request({
    url: `/merchant/info/brands/${merchantId}`,
    method: 'get'
  })
}

// 创建商户
export function createMerchant(data) {
  return request({
    url: '/merchant/info/create',
    method: 'post',
    data
  })
}

// 更新商户
export function updateMerchant(data) {
  return request({
    url: '/merchant/info/update',
    method: 'put',
    data
  })
}

// 删除商户
export function deleteMerchant(id) {
  return request({
    url: `/merchant/info/${id}`,
    method: 'delete'
  })
}

// 批量删除商户
export function deleteMerchants(ids) {
  return request({
    url: '/merchant/info/batch',
    method: 'delete',
    data: ids
  })
}

// 更新商户状态
export function updateMerchantStatus(id, status) {
  return request({
    url: `/merchant/info/${id}/status/${status}`,
    method: 'put'
  })
}

// 更新商户业务状态
export function updateMerchantBusinessStatus(id, merchantStatus) {
  return request({
    url: `/merchant/info/${id}/business-status/${merchantStatus}`,
    method: 'put'
  })
}

// 检查商户编码是否存在
export function checkMerchantCodeExists(params) {
  return request({
    url: '/merchant/info/check-code',
    method: 'get',
    params
  })
}

// 根据业务状态获取商户列表
export function getMerchantsByStatus(merchantStatus) {
  return request({
    url: `/merchant/info/status/${merchantStatus}`,
    method: 'get'
  })
}

// 根据品牌ID获取商户列表
export function getMerchantsByBrand(brandId) {
  return request({
    url: `/merchant/info/brand/${brandId}`,
    method: 'get'
  })
}

// 根据行业ID获取商户列表
export function getMerchantsByIndustry(industryId) {
  return request({
    url: `/merchant/info/industry/${industryId}`,
    method: 'get'
  })
}

// 获取商户统计信息
export function getMerchantStatistics() {
  return request({
    url: '/merchant/info/statistics',
    method: 'get'
  })
}

// 批量更新商户状态
export function batchUpdateStatus(merchantIds, status) {
  return request({
    url: '/merchant/info/batch-status',
    method: 'put',
    params: { status },
    data: merchantIds
  })
}
