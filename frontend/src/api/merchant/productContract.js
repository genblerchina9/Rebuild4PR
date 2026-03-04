import request from '@/utils/request'

// 合同商品绑定列表
export function getBindingsByContract(contractId) {
  return request({
    url: '/product-contract/list',
    method: 'get',
    params: { contractId }
  })
}

// 商品的所有合同绑定列表（从商品维度）
export function getBindingsByProduct(productId) {
  return request({
    url: '/product-contract/by-product',
    method: 'get',
    params: { productId }
  })
}

// 合同默认商品
export function getDefaultByContract(contractId) {
  return request({
    url: '/product-contract/default',
    method: 'get',
    params: { contractId }
  })
}

// 绑定商品到合同
export function bindProduct(data) {
  return request({
    url: '/product-contract/bind',
    method: 'post',
    data
  })
}

// 更新绑定业务属性
export function updateBinding(data) {
  return request({
    url: '/product-contract/update',
    method: 'put',
    data
  })
}

// 解绑
export function unbindProduct(id) {
  return request({
    url: `/product-contract/unbind/${id}`,
    method: 'delete'
  })
}
