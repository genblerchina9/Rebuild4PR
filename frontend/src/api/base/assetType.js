import request from '@/utils/request'

// 获取资源类型列表（含策略字段组配置）
export function getAssetTypeList() {
  return request({
    url: '/base/asset-type/list',
    method: 'get'
  })
}

// 根据ID获取资源类型详情
export function getAssetTypeById(id) {
  return request({
    url: `/base/asset-type/${id}`,
    method: 'get'
  })
}
