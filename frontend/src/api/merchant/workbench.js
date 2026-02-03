import request from '@/utils/request'

/**
 * 招商工作台API接口
 */

/**
 * 获取楼层数据（带图层颜色）
 * @param {number} floorId 楼层ID
 * @param {string} layerType 图层类型（BASIC/PLANNING/PROGRESS/OPERATION）
 * @returns {Promise} 楼层数据
 */
export function getFloorDataByLayer(floorId, layerType) {
  return request({
    url: `/merchant/workbench/floor/${floorId}`,
    method: 'get',
    params: { layerType }
  })
}

/**
 * 获取资产详情
 * @param {number} assetId 资产ID
 * @returns {Promise} 资产详情
 */
export function getAssetDetail(assetId) {
  return request({
    url: `/merchant/workbench/asset/${assetId}`,
    method: 'get'
  })
}

/**
 * 获取生命周期数据
 * @param {number} assetId 资产ID
 * @returns {Promise} 生命周期数据
 */
export function getLifecycleData(assetId) {
  return request({
    url: `/merchant/workbench/lifecycle/${assetId}`,
    method: 'get'
  })
}

/**
 * 快速创建意向
 * @param {Object} data 意向数据
 * @returns {Promise} 创建结果
 */
export function quickCreateIntention(data) {
  return request({
    url: '/merchant/workbench/intention/quick',
    method: 'post',
    data
  })
}

/**
 * 获取楼层统计数据
 * @param {number} floorId 楼层ID
 * @returns {Promise} 统计数据
 */
export function getFloorStatistics(floorId) {
  return request({
    url: `/merchant/workbench/statistics/${floorId}`,
    method: 'get'
  })
}
