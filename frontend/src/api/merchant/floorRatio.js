import request from '@/utils/request'

/**
 * 楼层业态配比API接口
 */

/**
 * 获取楼层业态配比列表
 * @param {number} floorId 楼层ID
 * @param {number} year 年度
 * @returns {Promise} 配比列表
 */
export function getFloorRatioList(floorId, year) {
  return request({
    url: `/merchant/floor-ratio/list/${floorId}`,
    method: 'get',
    params: { year }
  })
}

/**
 * 批量保存楼层业态配比
 * @param {Array} list 配比列表
 * @returns {Promise} 保存结果
 */
export function batchSaveFloorRatio(list) {
  return request({
    url: '/merchant/floor-ratio/batch-save',
    method: 'post',
    data: list
  })
}

/**
 * 初始化楼层业态配比
 * @param {number} floorId 楼层ID
 * @param {number} orgId 项目ID
 * @param {boolean} copyFromOrg 是否从项目级复制
 * @returns {Promise} 初始化后的配比列表
 */
export function initFloorRatio(floorId, orgId, copyFromOrg = false) {
  return request({
    url: `/merchant/floor-ratio/init/${floorId}`,
    method: 'post',
    params: { orgId, copyFromOrg }
  })
}

/**
 * 刷新楼层业态实际占比
 * @param {number} floorId 楼层ID
 * @returns {Promise} 刷新结果
 */
export function refreshFloorRatio(floorId) {
  return request({
    url: `/merchant/floor-ratio/refresh/${floorId}`,
    method: 'post'
  })
}

/**
 * 重置为平均分配
 * @param {number} floorId 楼层ID
 * @returns {Promise} 重置后的配比列表
 */
export function resetFloorRatioToAverage(floorId) {
  return request({
    url: `/merchant/floor-ratio/reset/${floorId}`,
    method: 'post'
  })
}

/**
 * 获取楼层统计信息（铺位数、总面积等）
 * @param {number} floorId 楼层ID
 * @returns {Promise} 统计信息
 */
export function getFloorStats(floorId) {
  return request({
    url: `/merchant/floor-ratio/stats/${floorId}`,
    method: 'get'
  })
}

/**
 * 创建楼层业态配比
 * @param {Object} ratio 配比对象
 * @returns {Promise}
 */
export function createFloorRatio(ratio) {
  return request({
    url: '/merchant/floor-ratio/create',
    method: 'post',
    data: ratio
  })
}

/**
 * 删除楼层业态配比
 * @param {number|string} id 配比ID
 * @returns {Promise}
 */
export function deleteFloorRatio(id) {
  return request({
    url: `/merchant/floor-ratio/${id}`,
    method: 'delete'
  })
}
