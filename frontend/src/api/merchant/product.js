import request from '@/utils/request'

// ==================== 商品主数据 ====================

// 分页查询商品主数据列表
export function getProductPage(params) {
  return request({
    url: '/merchant-product/page',
    method: 'get',
    params
  })
}

// 获取商品详情
export function getProductDetail(id) {
  return request({
    url: `/merchant-product/${id}`,
    method: 'get'
  })
}

// 获取合同的默认商品（兼容旧接口）
export function getDefaultProductByContractId(contractId) {
  return request({
    url: '/merchant-product/default',
    method: 'get',
    params: { contractId }
  })
}

// 新增商品（单条）
export function addProduct(data) {
  return request({
    url: '/merchant-product/add',
    method: 'post',
    data
  })
}

// 批量新增商品
export function batchAddProducts(data) {
  return request({
    url: '/merchant-product/batch-add',
    method: 'post',
    data
  })
}

// 编辑商品
export function editProduct(data) {
  return request({
    url: '/merchant-product/edit',
    method: 'put',
    data
  })
}

// 删除商品
export function removeProduct(ids) {
  return request({
    url: `/merchant-product/remove/${ids}`,
    method: 'delete'
  })
}

// 统一保存（自然属性 + 可选合同绑定）
export function saveWithBinding(data) {
  return request({
    url: '/merchant-product/save-with-binding',
    method: 'post',
    data
  })
}

// 批量统一保存
export function batchSaveWithBinding(data) {
  return request({
    url: '/merchant-product/batch-save-with-binding',
    method: 'post',
    data
  })
}

// 查询合同下的商品列表（通过绑定表）
export function getProductListByContract(contractId) {
  return request({
    url: '/merchant-product/list',
    method: 'get',
    params: { contractId }
  })
}

// ==================== SKU管理 ====================

// 查询商品的SKU列表
export function getSkuList(productId) {
  return request({
    url: `/merchant-product/${productId}/skus`,
    method: 'get'
  })
}

// 自动生成SKU（根据维度配置）
export function generateSkus(productId, data) {
  return request({
    url: `/merchant-product/${productId}/skus/generate`,
    method: 'post',
    data
  })
}

// 保存SKU列表
export function saveSkuList(productId, skuItems) {
  return request({
    url: `/merchant-product/${productId}/skus`,
    method: 'post',
    data: skuItems
  })
}

// 删除单个SKU
export function deleteSku(skuId) {
  return request({
    url: `/merchant-product/sku/${skuId}`,
    method: 'delete'
  })
}
