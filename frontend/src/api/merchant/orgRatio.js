import request from '@/utils/request'

/**
 * 项目(组织)级业态配比API接口
 */

/**
 * 获取项目级业态配比列表
 * @param {number|string} orgId 组织ID
 * @param {number} year 年度
 * @returns {Promise} 配比列表
 */
export function getOrgRatioList(orgId, year) {
  return request({
    url: `/merchant/business-ratio/list/${orgId}`,
    method: 'get',
    params: { year }
  })
}

/**
 * 批量保存项目级业态配比
 * @param {number|string} orgId 组织ID
 * @param {number} year 年度
 * @param {Array} list 配比列表
 * @returns {Promise} 保存结果
 */
export function batchSaveOrgRatio(orgId, year, list) {
  return request({
    url: '/merchant/business-ratio/batch-save',
    method: 'post',
    params: { orgId, year },
    data: list
  })
}

/**
 * 初始化项目级业态配比
 * @param {number|string} orgId 组织ID
 * @param {number} year 年度
 * @returns {Promise} 初始化后的配比列表
 */
export function initOrgRatio(orgId, year) {
  return request({
    url: `/merchant/business-ratio/init/${orgId}`,
    method: 'post',
    params: { year }
  })
}

/**
 * 刷新项目级业态实际占比
 * @param {number|string} orgId 组织ID
 * @param {number} year 年度
 * @returns {Promise} 刷新结果
 */
export function refreshOrgRatio(orgId, year) {
  return request({
    url: `/merchant/business-ratio/refresh/${orgId}`,
    method: 'post',
    params: { year }
  })
}

/**
 * 获取项目铺位汇总统计（总面积、总数量）
 * @param {number|string} orgId 组织ID
 * @returns {Promise} { totalArea, totalCount }
 */
export function getShopSummary(orgId) {
  return request({
    url: `/merchant/business-ratio/shop-summary/${orgId}`,
    method: 'get'
  })
}

/**
 * 创建项目级业态配比
 * @param {Object} ratio 配比对象
 * @returns {Promise}
 */
export function createOrgRatio(ratio) {
  return request({
    url: '/merchant/business-ratio/create',
    method: 'post',
    data: ratio
  })
}

/**
 * 删除项目级业态配比
 * @param {number|string} id 配比ID
 * @returns {Promise}
 */
export function deleteOrgRatio(id) {
  return request({
    url: `/merchant/business-ratio/${id}`,
    method: 'delete'
  })
}
