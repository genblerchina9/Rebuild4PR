import request from '@/utils/request'

// 获取共享空间分页列表
export function getSharedSpacePage(params) {
  return request({
    url: '/asset/shared-space/page',
    method: 'get',
    params
  })
}

// 获取共享空间列表
export function getSharedSpaceList(params) {
  return request({
    url: '/asset/shared-space/list',
    method: 'get',
    params
  })
}

// 根据ID获取共享空间详情
export function getSharedSpaceById(id) {
  return request({
    url: `/asset/shared-space/${id}`,
    method: 'get'
  })
}

// 创建共享空间
export function createSharedSpace(data) {
  return request({
    url: '/asset/shared-space/create',
    method: 'post',
    data
  })
}

// 更新共享空间
export function updateSharedSpace(data) {
  return request({
    url: '/asset/shared-space/update',
    method: 'put',
    data
  })
}

// 删除共享空间
export function deleteSharedSpace(id) {
  return request({
    url: `/asset/shared-space/${id}`,
    method: 'delete'
  })
}

// 批量删除共享空间
export function deleteSharedSpaceBatch(ids) {
  return request({
    url: '/asset/shared-space/batch',
    method: 'delete',
    data: ids
  })
}

// 更新共享空间状态
export function updateSharedSpaceStatus(id, status) {
  return request({
    url: `/asset/shared-space/${id}/status/${status}`,
    method: 'put'
  })
}

// 检查空间编码是否存在
export function checkSharedSpaceCodeExists(params) {
  return request({
    url: '/asset/shared-space/check-code',
    method: 'get',
    params
  })
}

// 根据楼层ID获取共享空间列表
export function getSharedSpaceByFloorId(floorId) {
  return request({
    url: `/asset/shared-space/floor/${floorId}`,
    method: 'get'
  })
}

// 根据建筑物ID获取共享空间列表
export function getSharedSpaceByBuildingId(buildingId) {
  return request({
    url: `/asset/shared-space/building/${buildingId}`,
    method: 'get'
  })
}

// 获取共享空间统计信息
export function getSharedSpaceStatistics(params) {
  return request({
    url: '/asset/shared-space/statistics',
    method: 'get',
    params
  })
}

// 更新共享空间坐标信息
export function updateSharedSpacePosition(id, position) {
  return request({
    url: `/asset/shared-space/${id}/position`,
    method: 'put',
    data: { position }
  })
}
