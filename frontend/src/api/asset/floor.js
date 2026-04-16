import request from '@/utils/request'

// 获取楼层分页列表
export function getFloorPage(params) {
  return request({
    url: '/asset/floor/page',
    method: 'get',
    params
  })
}

// 获取楼层列表
export function getFloorList(params) {
  return request({
    url: '/asset/floor/list',
    method: 'get',
    params
  })
}

// 根据ID获取楼层详情
export function getFloorById(id) {
  return request({
    url: `/asset/floor/${id}`,
    method: 'get'
  })
}

// 创建楼层
export function createFloor(data) {
  return request({
    url: '/asset/floor/create',
    method: 'post',
    data
  })
}

// 更新楼层
export function updateFloor(data) {
  return request({
    url: '/asset/floor/update',
    method: 'put',
    data
  })
}

// 删除楼层
export function deleteFloor(id) {
  return request({
    url: `/asset/floor/${id}`,
    method: 'delete'
  })
}

// 批量删除楼层
export function deleteFloors(ids) {
  return request({
    url: '/asset/floor/batch',
    method: 'delete',
    data: ids
  })
}

// 更新楼层状态
export function updateFloorStatus(id, status) {
  return request({
    url: `/asset/floor/${id}/status/${status}`,
    method: 'put'
  })
}

// 检查楼层编码是否存在
export function checkFloorCodeExists(params) {
  return request({
    url: '/asset/floor/check-code',
    method: 'get',
    params
  })
}

// 检查楼层号是否存在（同一建筑物下楼层号唯一）
export function checkFloorNumberExists(buildingId, floorNumber, excludeId) {
  return request({
    url: '/asset/floor/check-number',
    method: 'get',
    params: { buildingId, floorNumber, excludeId }
  })
}

// 根据建筑物ID获取楼层列表
export function getFloorsByBuildingId(buildingId) {
  return request({
    url: `/asset/floor/building/${buildingId}`,
    method: 'get'
  })
}

// 获取建筑物楼层列表
export function getBuildingFloors(buildingId) {
  return request({
    url: `/asset/building/${buildingId}/floors`,
    method: 'get'
  })
}

// 获取楼层统计信息
export function getFloorStatistics(params) {
  return request({
    url: '/asset/floor/statistics',
    method: 'get',
    params
  })
}

// 批量更新楼层状态
export function batchUpdateFloorStatus(floorIds, status) {
  return request({
    url: '/asset/floor/batch-status',
    method: 'put',
    params: { status },
    data: floorIds
  })
}
