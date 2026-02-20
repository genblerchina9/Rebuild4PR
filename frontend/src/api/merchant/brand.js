import request from '@/utils/request'

// 获取品牌分页列表
export function getBrandPage(params) {
  return request({
    url: '/merchant/brand/page',
    method: 'get',
    params
  })
}

// 获取品牌列表
export function getBrandList(params) {
  return request({
    url: '/merchant/brand/list',
    method: 'get',
    params
  })
}

// 根据ID获取品牌详情
export function getBrandById(id) {
  return request({
    url: `/merchant/brand/${id}`,
    method: 'get'
  })
}

// 创建品牌
export function createBrand(data) {
  return request({
    url: '/merchant/brand/create',
    method: 'post',
    data
  })
}

// 更新品牌
export function updateBrand(data) {
  return request({
    url: '/merchant/brand/update',
    method: 'put',
    data
  })
}

// 删除品牌
export function deleteBrand(id) {
  return request({
    url: `/merchant/brand/${id}`,
    method: 'delete'
  })
}

// 批量删除品牌
export function deleteBrands(ids) {
  return request({
    url: '/merchant/brand/batch',
    method: 'delete',
    data: ids
  })
}

// 更新品牌状态
export function updateBrandStatus(id, status) {
  return request({
    url: `/merchant/brand/${id}/status/${status}`,
    method: 'put'
  })
}

// 检查品牌编码是否存在
export function checkBrandCodeExists(params) {
  return request({
    url: '/merchant/brand/check-code',
    method: 'get',
    params
  })
}

// 根据品牌等级获取品牌列表
export function getBrandsByLevel(brandLevel) {
  return request({
    url: `/merchant/brand/level/${brandLevel}`,
    method: 'get'
  })
}

// 根据行业ID获取品牌列表
export function getBrandsByIndustry(industryId) {
  return request({
    url: `/merchant/brand/industry/${industryId}`,
    method: 'get'
  })
}

// 获取首选品牌列表
export function getPreferredBrands() {
  return request({
    url: '/merchant/brand/preferred',
    method: 'get'
  })
}

// 获取备选品牌列表
export function getAlternativeBrands() {
  return request({
    url: '/merchant/brand/alternative',
    method: 'get'
  })
}

// 获取品牌统计信息
export function getBrandStatistics() {
  return request({
    url: '/merchant/brand/statistics',
    method: 'get'
  })
}

// 批量更新品牌状态
export function batchUpdateStatus(brandIds, status) {
  return request({
    url: '/merchant/brand/batch-status',
    method: 'put',
    params: { status },
    data: brandIds
  })
}

// 根据业务场景获取可选品牌列表
// scene: PLANNING(规划落位) / INTENTION(招商意向) / CONTRACT(签订合同) / MERCHANT(商户维护)
export function getBrandsByScene(scene) {
  return request({
    url: `/merchant/brand/scene/${scene}`,
    method: 'get'
  })
}

// 更新品牌审核状态
export function updateApprovalStatus(id, approvalStatus) {
  return request({
    url: `/merchant/brand/${id}/approval/${approvalStatus}`,
    method: 'put'
  })
}

// 更新品牌合作状态
export function updateCooperationStatus(id, cooperationStatus) {
  return request({
    url: `/merchant/brand/${id}/cooperation/${cooperationStatus}`,
    method: 'put'
  })
}
