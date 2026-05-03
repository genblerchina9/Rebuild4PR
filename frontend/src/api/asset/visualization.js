import request from '@/utils/request'

/**
 * 获取楼层内所有资产的可视化数据
 * @param {number} floorId 楼层ID
 * @param {string} assetTypes 资产类型筛选，逗号分隔（可选）
 * @returns {Promise} 资产可视化数据列表
 */
export function getFloorAssets(floorId, assetTypes, enrichPlacement) {
  const params = {}
  if (assetTypes) params.assetTypes = assetTypes
  if (enrichPlacement) params.enrichPlacement = true
  return request({
    url: `/asset/visualization/floor/${floorId}`,
    method: 'get',
    params
  })
}

/**
 * 批量更新资产位置
 * @param {Array} positions 位置更新数组 [{id, assetType, position: {x, y, width, height}}]
 * @returns {Promise} 更新结果
 */
export function batchUpdatePositions(positions) {
  return request({
    url: '/asset/visualization/positions',
    method: 'put',
    data: { positions }
  })
}

/**
 * 获取资产类型配置
 * @returns {Promise} 资产类型配置列表
 */
export function getAssetTypes() {
  return request({
    url: '/asset/visualization/asset-types',
    method: 'get'
  })
}

/**
 * 获取状态颜色配置
 * @returns {Promise} 状态颜色配置
 */
export function getStatusColors() {
  return request({
    url: '/asset/visualization/status-colors',
    method: 'get'
  })
}

/**
 * 批量创建资产（SVG导入用）
 * @param {Array} items 资产创建项数组 [{assetType, buildingId, floorId, position, name?, code?}]
 * @returns {Promise} 创建结果 {successCount, failCount, errors[], createdIds[]}
 */
export function batchCreateAssets(items) {
  return request({
    url: '/asset/visualization/batch-create',
    method: 'post',
    data: { items },
    timeout: 60000
  })
}

/**
 * 清除楼层内所有资产
 * @param {number} floorId 楼层ID
 * @returns {Promise} 清除结果 {deletedCount}
 */
export function clearFloorAssets(floorId) {
  return request({
    url: `/asset/visualization/floor/${floorId}/clear`,
    method: 'delete'
  })
}

/**
 * 获取楼层底图
 * @param {number} floorId 楼层ID
 * @returns {Promise} SVG内容字符串
 */
export function getFloorBackground(floorId) {
  return request({
    url: `/asset/visualization/floor/${floorId}/background`,
    method: 'get'
  })
}

/**
 * 保存楼层底图
 * @param {number} floorId 楼层ID
 * @param {string} svgContent SVG内容
 * @returns {Promise} 保存结果
 */
export function saveFloorBackground(floorId, svgContent) {
  return request({
    url: `/asset/visualization/floor/${floorId}/background`,
    method: 'put',
    data: { svgContent },
    timeout: 30000
  })
}

/**
 * 删除楼层底图
 * @param {number} floorId 楼层ID
 * @returns {Promise} 删除结果
 */
export function deleteFloorBackground(floorId) {
  return request({
    url: `/asset/visualization/floor/${floorId}/background`,
    method: 'delete'
  })
}
