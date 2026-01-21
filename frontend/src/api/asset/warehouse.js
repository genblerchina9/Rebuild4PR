import request from '@/utils/request'

// 获取仓库分页列表
export function getWarehousePage(params) {
  return request({
    url: '/asset/warehouse/page',
    method: 'get',
    params
  })
}

// 获取仓库列表
export function getWarehouseList(params) {
  return request({
    url: '/asset/warehouse/list',
    method: 'get',
    params
  })
}

// 根据ID获取仓库详情
export function getWarehouseById(id) {
  return request({
    url: `/asset/warehouse/${id}`,
    method: 'get'
  })
}

// 创建仓库
export function createWarehouse(data) {
  return request({
    url: '/asset/warehouse/create',
    method: 'post',
    data
  })
}

// 更新仓库
export function updateWarehouse(data) {
  return request({
    url: '/asset/warehouse/update',
    method: 'put',
    data
  })
}

// 删除仓库
export function deleteWarehouse(id) {
  return request({
    url: `/asset/warehouse/${id}`,
    method: 'delete'
  })
}

// 批量删除仓库
export function deleteWarehouseBatch(ids) {
  return request({
    url: '/asset/warehouse/batch',
    method: 'delete',
    data: ids
  })
}

// 更新仓库状态
export function updateWarehouseStatus(id, status) {
  return request({
    url: `/asset/warehouse/${id}/status/${status}`,
    method: 'put'
  })
}

// 检查仓库编码是否存在
export function checkWarehouseCodeExists(params) {
  return request({
    url: '/asset/warehouse/check-code',
    method: 'get',
    params
  })
}

// 根据楼层ID获取仓库列表
export function getWarehouseByFloorId(floorId) {
  return request({
    url: `/asset/warehouse/floor/${floorId}`,
    method: 'get'
  })
}

// 根据建筑物ID获取仓库列表
export function getWarehouseByBuildingId(buildingId) {
  return request({
    url: `/asset/warehouse/building/${buildingId}`,
    method: 'get'
  })
}

// 获取仓库统计信息
export function getWarehouseStatistics(params) {
  return request({
    url: '/asset/warehouse/statistics',
    method: 'get',
    params
  })
}

// 更新仓库坐标信息
export function updateWarehousePosition(id, position) {
  return request({
    url: `/asset/warehouse/${id}/position`,
    method: 'put',
    data: { position }
  })
}
