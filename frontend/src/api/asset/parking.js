import request from '@/utils/request'

// 获取车位分页列表
export function getParkingPage(params) {
  return request({
    url: '/asset/parking/page',
    method: 'get',
    params
  })
}

// 获取车位列表
export function getParkingList(params) {
  return request({
    url: '/asset/parking/list',
    method: 'get',
    params
  })
}

// 根据ID获取车位详情
export function getParkingById(id) {
  return request({
    url: `/asset/parking/${id}`,
    method: 'get'
  })
}

// 创建车位
export function createParking(data) {
  return request({
    url: '/asset/parking/create',
    method: 'post',
    data
  })
}

// 更新车位
export function updateParking(data) {
  return request({
    url: '/asset/parking/update',
    method: 'put',
    data
  })
}

// 删除车位
export function deleteParking(id) {
  return request({
    url: `/asset/parking/${id}`,
    method: 'delete'
  })
}

// 批量删除车位
export function deleteParkingBatch(ids) {
  return request({
    url: '/asset/parking/batch',
    method: 'delete',
    data: ids
  })
}

// 更新车位状态
export function updateParkingStatus(id, status) {
  return request({
    url: `/asset/parking/${id}/status/${status}`,
    method: 'put'
  })
}

// 检查车位编码是否存在
export function checkParkingCodeExists(params) {
  return request({
    url: '/asset/parking/check-code',
    method: 'get',
    params
  })
}

// 根据楼层ID获取车位列表
export function getParkingByFloorId(floorId) {
  return request({
    url: `/asset/parking/floor/${floorId}`,
    method: 'get'
  })
}

// 根据建筑物ID获取车位列表
export function getParkingByBuildingId(buildingId) {
  return request({
    url: `/asset/parking/building/${buildingId}`,
    method: 'get'
  })
}

// 获取车位统计信息
export function getParkingStatistics(params) {
  return request({
    url: '/asset/parking/statistics',
    method: 'get',
    params
  })
}

// 更新车位坐标信息
export function updateParkingPosition(id, position) {
  return request({
    url: `/asset/parking/${id}/position`,
    method: 'put',
    data: { position }
  })
}
