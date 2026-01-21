import request from '@/utils/request'

// 获取广告位分页列表
export function getAdvertisingPage(params) {
  return request({
    url: '/asset/advertising/page',
    method: 'get',
    params
  })
}

// 获取广告位列表
export function getAdvertisingList(params) {
  return request({
    url: '/asset/advertising/list',
    method: 'get',
    params
  })
}

// 根据ID获取广告位详情
export function getAdvertisingById(id) {
  return request({
    url: `/asset/advertising/${id}`,
    method: 'get'
  })
}

// 创建广告位
export function createAdvertising(data) {
  return request({
    url: '/asset/advertising/create',
    method: 'post',
    data
  })
}

// 更新广告位
export function updateAdvertising(data) {
  return request({
    url: '/asset/advertising/update',
    method: 'put',
    data
  })
}

// 删除广告位
export function deleteAdvertising(id) {
  return request({
    url: `/asset/advertising/${id}`,
    method: 'delete'
  })
}

// 批量删除广告位
export function deleteAdvertisingBatch(ids) {
  return request({
    url: '/asset/advertising/batch',
    method: 'delete',
    data: ids
  })
}

// 更新广告位状态
export function updateAdvertisingStatus(id, status) {
  return request({
    url: `/asset/advertising/${id}/status/${status}`,
    method: 'put'
  })
}

// 检查广告位编码是否存在
export function checkAdvertisingCodeExists(params) {
  return request({
    url: '/asset/advertising/check-code',
    method: 'get',
    params
  })
}

// 根据楼层ID获取广告位列表
export function getAdvertisingByFloorId(floorId) {
  return request({
    url: `/asset/advertising/floor/${floorId}`,
    method: 'get'
  })
}

// 根据建筑物ID获取广告位列表
export function getAdvertisingByBuildingId(buildingId) {
  return request({
    url: `/asset/advertising/building/${buildingId}`,
    method: 'get'
  })
}

// 获取广告位统计信息
export function getAdvertisingStatistics(params) {
  return request({
    url: '/asset/advertising/statistics',
    method: 'get',
    params
  })
}

// 更新广告位坐标信息
export function updateAdvertisingPosition(id, position) {
  return request({
    url: `/asset/advertising/${id}/position`,
    method: 'put',
    data: { position }
  })
}
