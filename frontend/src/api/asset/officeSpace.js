import request from '@/utils/request'

// 获取写字间分页列表
export function getOfficeSpacePage(params) {
  return request({
    url: '/asset/office-space/page',
    method: 'get',
    params
  })
}

// 获取写字间列表
export function getOfficeSpaceList(params) {
  return request({
    url: '/asset/office-space/list',
    method: 'get',
    params
  })
}

// 根据ID获取写字间详情
export function getOfficeSpaceById(id) {
  return request({
    url: `/asset/office-space/${id}`,
    method: 'get'
  })
}

// 创建写字间
export function createOfficeSpace(data) {
  return request({
    url: '/asset/office-space/create',
    method: 'post',
    data
  })
}

// 更新写字间
export function updateOfficeSpace(data) {
  return request({
    url: '/asset/office-space/update',
    method: 'put',
    data
  })
}

// 删除写字间
export function deleteOfficeSpace(id) {
  return request({
    url: `/asset/office-space/${id}`,
    method: 'delete'
  })
}

// 批量删除写字间
export function deleteOfficeSpaceBatch(ids) {
  return request({
    url: '/asset/office-space/batch',
    method: 'delete',
    data: ids
  })
}

// 更新写字间状态
export function updateOfficeSpaceStatus(id, status) {
  return request({
    url: `/asset/office-space/${id}/status/${status}`,
    method: 'put'
  })
}

// 检查写字间编码是否存在
export function checkOfficeSpaceCodeExists(params) {
  return request({
    url: '/asset/office-space/check-code',
    method: 'get',
    params
  })
}

// 根据楼层ID获取写字间列表
export function getOfficeSpaceByFloorId(floorId) {
  return request({
    url: `/asset/office-space/floor/${floorId}`,
    method: 'get'
  })
}

// 根据建筑物ID获取写字间列表
export function getOfficeSpaceByBuildingId(buildingId) {
  return request({
    url: `/asset/office-space/building/${buildingId}`,
    method: 'get'
  })
}

// 获取写字间统计信息
export function getOfficeSpaceStatistics(params) {
  return request({
    url: '/asset/office-space/statistics',
    method: 'get',
    params
  })
}

// 更新写字间坐标信息
export function updateOfficeSpacePosition(id, position) {
  return request({
    url: `/asset/office-space/${id}/position`,
    method: 'put',
    data: { position }
  })
}
