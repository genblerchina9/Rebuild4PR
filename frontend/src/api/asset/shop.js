import request from '@/utils/request'

// 获取铺位分页列表
export function getShopPage(params) {
  return request({
    url: '/asset/shop/page',
    method: 'get',
    params
  })
}

// 获取铺位列表
export function getShopList(params) {
  return request({
    url: '/asset/shop/list',
    method: 'get',
    params
  })
}

// 根据ID获取铺位详情
export function getShopById(id) {
  return request({
    url: `/asset/shop/${id}`,
    method: 'get'
  })
}

// 创建铺位
export function createShop(data) {
  return request({
    url: '/asset/shop/create',
    method: 'post',
    data
  })
}

// 更新铺位
export function updateShop(data) {
  return request({
    url: '/asset/shop/update',
    method: 'put',
    data
  })
}

// 删除铺位
export function deleteShop(id) {
  return request({
    url: `/asset/shop/${id}`,
    method: 'delete'
  })
}

// 批量删除铺位
export function deleteShops(ids) {
  return request({
    url: '/asset/shop/batch',
    method: 'delete',
    data: ids
  })
}

// 更新铺位状态
export function updateShopStatus(id, status) {
  return request({
    url: `/asset/shop/${id}/status/${status}`,
    method: 'put'
  })
}

// 检查铺位编码是否存在
export function checkShopCodeExists(params) {
  return request({
    url: '/asset/shop/check-code',
    method: 'get',
    params
  })
}

// 根据楼层ID获取铺位列表
export function getShopsByFloorId(floorId) {
  return request({
    url: `/asset/shop/floor/${floorId}`,
    method: 'get'
  })
}

// 根据建筑物ID获取铺位列表
export function getShopsByBuildingId(buildingId) {
  return request({
    url: `/asset/shop/building/${buildingId}`,
    method: 'get'
  })
}

// 根据状态获取铺位列表
export function getShopsByStatus(status) {
  return request({
    url: `/asset/shop/status/${status}`,
    method: 'get'
  })
}

// 获取已设置招商政策的铺位列表（用于意向管理）
export function getShopsWithPolicy() {
  return request({
    url: '/asset/shop/with-policy',
    method: 'get'
  })
}

// 获取铺位统计信息
export function getShopStatistics(params) {
  return request({
    url: '/asset/shop/statistics',
    method: 'get',
    params
  })
}

// 批量更新铺位状态
export function batchUpdateShopStatus(shopIds, status) {
  return request({
    url: '/asset/shop/batch-status',
    method: 'put',
    params: { status },
    data: shopIds
  })
}

// 更新铺位坐标信息（用于可视化）
export function updateShopPosition(id, position) {
  return request({
    url: `/asset/shop/${id}/position`,
    method: 'put',
    data: { position }
  })
}

// 获取建筑物铺位统计信息
export function getBuildingShopStatistics(buildingId) {
  return request({
    url: `/asset/shop/statistics/building/${buildingId}`,
    method: 'get'
  })
}

// 获取楼层铺位统计信息
export function getFloorShopStatistics(floorId) {
  return request({
    url: `/asset/shop/statistics/floor/${floorId}`,
    method: 'get'
  })
}
