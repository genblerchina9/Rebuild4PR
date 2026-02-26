import request from '@/utils/request'

/**
 * 落位管理 API
 */

/**
 * 获取落位概览统计
 * @param {number|string} floorId 楼层ID（可选）
 * @returns {Promise} 概览统计数据
 */
export function getPlacementOverview(floorId) {
  return request({
    url: '/merchant/placement/overview',
    method: 'get',
    params: { floorId }
  })
}

/**
 * 分页查询落位列表
 * @param {Object} params 查询参数
 * @param {number} params.page 页码
 * @param {number} params.size 每页大小
 * @param {string|number} params.floorId 楼层ID
 * @param {string} params.businessTypeName 业态名称
 * @param {boolean} params.placed 是否已落位
 * @param {string} params.brandLevel 品牌等级
 * @param {string} params.keyword 关键词
 * @returns {Promise} 分页列表
 */
export function getPlacementPage(params) {
  return request({
    url: '/merchant/placement/page',
    method: 'get',
    params
  })
}

/**
 * 分配落位（单个品牌落位）
 * @param {Object} data 落位数据
 * @param {number|string} data.shopId 铺位ID
 * @param {number|string} data.brandId 品牌ID
 * @param {number|string} data.businessTypeId 业态ID
 * @param {number|string} data.merchantId 商户ID
 * @param {number} data.proposedRent 建议租金
 * @returns {Promise} 分配结果
 */
export function assignPlacement(data) {
  return request({
    url: '/merchant/placement/assign',
    method: 'post',
    data
  })
}

/**
 * 替换品牌
 * @param {Object} data 替换数据
 * @param {number|string} data.shopId 铺位ID
 * @param {number|string} data.newBrandId 新品牌ID
 * @param {number|string} data.newBusinessTypeId 新业态ID
 * @param {number|string} data.newMerchantId 新商户ID
 * @param {number} data.proposedRent 建议租金
 * @returns {Promise} 替换结果
 */
export function replacePlacement(data) {
  return request({
    url: '/merchant/placement/replace',
    method: 'put',
    data
  })
}

/**
 * 清空落位
 * @param {number|string} shopId 铺位ID
 * @returns {Promise} 清空结果
 */
export function clearPlacement(shopId) {
  return request({
    url: `/merchant/placement/clear/${shopId}`,
    method: 'delete'
  })
}

/**
 * 获取候选品牌列表
 * @param {number|string} shopId 铺位ID
 * @returns {Promise} 候选品牌列表
 */
export function getCandidateBrands(shopId) {
  return request({
    url: `/merchant/placement/candidate-brands/${shopId}`,
    method: 'get'
  })
}

/**
 * 获取铺位的所有有效落位（含品牌信息）
 * @param {number|string} shopId 铺位ID
 * @returns {Promise} 落位VO列表
 */
export function getShopPlacements(shopId) {
  return request({
    url: `/merchant/placement/shop/${shopId}/placements`,
    method: 'get'
  })
}

/**
 * 批量分配落位（多品牌落位）
 * @param {Array} placements 落位数据数组
 * @param {number|string} placements[].shopId 铺位ID
 * @param {number|string} placements[].brandId 品牌ID
 * @param {number|string} placements[].businessTypeId 业态ID
 * @param {number|string} placements[].merchantId 商户ID
 * @param {number} placements[].proposedRent 建议租金
 * @param {number} placements[].priority 优先级 (1=首选, 2=次选, 3=备选)
 * @returns {Promise} 批量分配结果
 */
export function batchPlacement(placements) {
  return request({
    url: '/merchant/placement/batch',
    method: 'post',
    data: placements
  })
}

// ==================== 正式落位相关接口 ====================

/**
 * 分页查询正式落位记录
 * @param {Object} params 查询参数
 * @returns {Promise} 分页列表
 */
export function getFormalPlacementPage(params) {
  return request({
    url: '/merchant/placement/formal/page',
    method: 'get',
    params
  })
}

/**
 * 获取可落位意向列表
 * @returns {Promise} 可落位意向列表
 */
export function getCandidates() {
  return request({
    url: '/merchant/placement/formal/candidates',
    method: 'get'
  })
}

/**
 * 前置校验意向是否可以正式落位
 * @param {number|string} intentionId 意向ID
 * @param {number|string} shopId 铺位ID
 * @returns {Promise} 校验结果（null表示通过）
 */
export function validatePlacement(intentionId, shopId) {
  return request({
    url: '/merchant/placement/formal/validate',
    method: 'get',
    params: { intentionId, shopId }
  })
}

/**
 * 发起正式落位
 * @param {Object} data 落位数据
 * @param {number|string} data.intentionId 意向ID
 * @param {number|string} data.shopId 铺位ID
 * @param {string} data.startDate 计划进场日期
 * @param {string} data.engineeringRequirements 工程要求
 * @param {string} data.remark 备注
 * @returns {Promise} 创建结果
 */
export function createFormalPlacement(data) {
  return request({
    url: '/merchant/placement/formal/create',
    method: 'post',
    data
  })
}

/**
 * 落位生效
 * @param {number|string} id 落位ID
 * @returns {Promise} 生效结果
 */
export function effectPlacement(id) {
  return request({
    url: `/merchant/placement/formal/${id}/effect`,
    method: 'put'
  })
}

/**
 * 取消落位
 * @param {number|string} id 落位ID
 * @param {string} reason 取消原因
 * @returns {Promise} 取消结果
 */
export function cancelPlacement(id, reason) {
  return request({
    url: `/merchant/placement/formal/${id}/cancel`,
    method: 'put',
    params: { reason }
  })
}

/**
 * 生成正式落位编号
 * @returns {Promise} 落位编号
 */
export function generateFormalPlacementNo() {
  return request({
    url: '/merchant/placement/formal/generate-no',
    method: 'get'
  })
}
