import request from '@/utils/request'

// 获取建筑物分页列表
export function getBuildingPage(params) {
  return request({
    url: '/asset/building/page',
    method: 'get',
    params
  })
}

// 获取建筑物列表
export function getBuildingList(params) {
  return request({
    url: '/asset/building/list',
    method: 'get',
    params
  })
}

// 根据ID获取建筑物详情
export function getBuildingById(id) {
  return request({
    url: `/asset/building/${id}`,
    method: 'get'
  })
}

// 创建建筑物
export function createBuilding(data) {
  return request({
    url: '/asset/building/create',
    method: 'post',
    data
  })
}

// 更新建筑物
export function updateBuilding(data) {
  return request({
    url: '/asset/building/update',
    method: 'put',
    data
  })
}

// 删除建筑物
export function deleteBuilding(id) {
  return request({
    url: `/asset/building/${id}`,
    method: 'delete'
  })
}

// 批量删除建筑物
export function deleteBuildings(ids) {
  return request({
    url: '/asset/building/batch',
    method: 'delete',
    data: ids
  })
}

// 更新建筑物状态
export function updateBuildingStatus(id, status) {
  return request({
    url: `/asset/building/${id}/status/${status}`,
    method: 'put'
  })
}

// 检查建筑物编码是否存在
export function checkBuildingCodeExists(params) {
  return request({
    url: '/asset/building/check-code',
    method: 'get',
    params
  })
}

// 根据类型获取建筑物列表
export function getBuildingsByType(buildingType) {
  return request({
    url: `/asset/building/type/${buildingType}`,
    method: 'get'
  })
}