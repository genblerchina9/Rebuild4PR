/**
 * 费用项目管理 API
 */
import request from '@/utils/request'

const BASE_URL = '/base/fee-item'

/**
 * 分页查询费用项目
 * @param {Object} params 查询参数
 */
export function getFeeItemPage(params) {
  return request({
    url: `${BASE_URL}/page`,
    method: 'get',
    params
  })
}

/**
 * 获取所有启用的费用项目列表
 */
export function getActiveFeeItems() {
  return request({
    url: `${BASE_URL}/list`,
    method: 'get'
  })
}

/**
 * 根据ID获取费用项目详情
 * @param {number|string} id 费用项目ID
 */
export function getFeeItemById(id) {
  return request({
    url: `${BASE_URL}/${id}`,
    method: 'get'
  })
}

/**
 * 创建费用项目
 * @param {Object} data 费用项目数据
 */
export function createFeeItem(data) {
  return request({
    url: `${BASE_URL}/create`,
    method: 'post',
    data
  })
}

/**
 * 更新费用项目
 * @param {Object} data 费用项目数据
 */
export function updateFeeItem(data) {
  return request({
    url: `${BASE_URL}/update`,
    method: 'put',
    data
  })
}

/**
 * 删除费用项目
 * @param {number|string} id 费用项目ID
 */
export function deleteFeeItem(id) {
  return request({
    url: `${BASE_URL}/${id}`,
    method: 'delete'
  })
}

/**
 * 更新费用项目状态
 * @param {number|string} id 费用项目ID
 * @param {number} status 状态（0停用 1正常）
 */
export function updateFeeItemStatus(id, status) {
  return request({
    url: `${BASE_URL}/${id}/status/${status}`,
    method: 'put'
  })
}

/**
 * 检查费用编码是否存在
 * @param {string} itemCode 费用编码
 * @param {number|string} excludeId 排除的ID
 */
export function checkItemCodeExists(itemCode, excludeId = null) {
  return request({
    url: `${BASE_URL}/check-code`,
    method: 'get',
    params: { itemCode, excludeId }
  })
}

/**
 * 获取指定组织下费用项的默认收费主体绑定
 * @returns { key: feeItemId, value: signCompanyId }
 */
export function getDefaultCompanyMap(orgId) {
  return request({
    url: `${BASE_URL}/default-company`,
    method: 'get',
    params: { orgId }
  })
}

/**
 * 获取指定费用项在各组织下的收费主体绑定
 */
export function getFeeItemCompanyBindings(feeItemId) {
  return request({
    url: `${BASE_URL}/${feeItemId}/company-bindings`,
    method: 'get'
  })
}

/**
 * 保存单个费用项跨组织的收费主体绑定
 */
export function saveFeeItemCompanyBindings(feeItemId, bindings) {
  return request({
    url: `${BASE_URL}/${feeItemId}/company-bindings`,
    method: 'post',
    data: bindings
  })
}

/**
 * 批量保存费用项-收费主体默认绑定（按组织）
 */
export function batchSaveDefaultCompany(orgId, bindings) {
  return request({
    url: `${BASE_URL}/default-company/batch`,
    method: 'post',
    params: { orgId },
    data: bindings
  })
}

export default {
  getFeeItemPage,
  getActiveFeeItems,
  getFeeItemById,
  createFeeItem,
  updateFeeItem,
  deleteFeeItem,
  updateFeeItemStatus,
  checkItemCodeExists
}

// 命名导出，供其他模块使用
export const feeItemApi = {
  getFeeItemPage,
  getActiveFeeItems,
  getFeeItemById,
  createFeeItem,
  updateFeeItem,
  deleteFeeItem,
  updateFeeItemStatus,
  checkItemCodeExists,
  getDefaultCompanyMap,
  getFeeItemCompanyBindings,
  saveFeeItemCompanyBindings,
  batchSaveDefaultCompany
}
