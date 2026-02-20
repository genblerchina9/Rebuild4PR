/**
 * 业态类型管理 API
 */
import request from '@/utils/request'

const BASE_URL = '/base/business-type'

/**
 * 获取业态类型树形结构
 */
export function getBusinessTypeTree() {
  return request({
    url: `${BASE_URL}/tree`,
    method: 'get'
  })
}

/**
 * 获取所有启用的业态类型列表（扁平列表）
 */
export function getActiveBusinessTypes() {
  return request({
    url: `${BASE_URL}/list`,
    method: 'get'
  })
}

/**
 * 根据层级获取业态类型
 * @param {number} level 层级
 */
export function getBusinessTypesByLevel(level) {
  return request({
    url: `${BASE_URL}/level/${level}`,
    method: 'get'
  })
}

/**
 * 获取子业态类型列表
 * @param {number|string} parentId 父类型ID
 */
export function getChildrenByParentId(parentId) {
  return request({
    url: `${BASE_URL}/children/${parentId}`,
    method: 'get'
  })
}

/**
 * 根据ID获取业态类型详情
 * @param {number|string} id 业态类型ID
 */
export function getBusinessTypeById(id) {
  return request({
    url: `${BASE_URL}/${id}`,
    method: 'get'
  })
}

/**
 * 创建业态类型
 * @param {Object} data 业态类型数据
 */
export function createBusinessType(data) {
  return request({
    url: `${BASE_URL}/create`,
    method: 'post',
    data
  })
}

/**
 * 更新业态类型
 * @param {Object} data 业态类型数据
 */
export function updateBusinessType(data) {
  return request({
    url: `${BASE_URL}/update`,
    method: 'put',
    data
  })
}

/**
 * 删除业态类型
 * @param {number|string} id 业态类型ID
 */
export function deleteBusinessType(id) {
  return request({
    url: `${BASE_URL}/${id}`,
    method: 'delete'
  })
}

/**
 * 批量删除业态类型
 * @param {Array} ids 业态类型ID列表
 */
export function deleteBusinessTypes(ids) {
  return request({
    url: `${BASE_URL}/batch`,
    method: 'delete',
    data: ids
  })
}

/**
 * 更新业态类型状态
 * @param {number|string} id 业态类型ID
 * @param {number} status 状态（0停用 1正常）
 */
export function updateBusinessTypeStatus(id, status) {
  return request({
    url: `${BASE_URL}/${id}/status/${status}`,
    method: 'put'
  })
}

/**
 * 检查业态类型编码是否存在
 * @param {string} typeCode 业态类型编码
 * @param {number|string} excludeId 排除的ID
 */
export function checkTypeCodeExists(typeCode, excludeId = null) {
  return request({
    url: `${BASE_URL}/check-code`,
    method: 'get',
    params: { typeCode, excludeId }
  })
}

export default {
  getBusinessTypeTree,
  getActiveBusinessTypes,
  getBusinessTypesByLevel,
  getChildrenByParentId,
  getBusinessTypeById,
  createBusinessType,
  updateBusinessType,
  deleteBusinessType,
  deleteBusinessTypes,
  updateBusinessTypeStatus,
  checkTypeCodeExists
}

// 命名导出，供其他模块使用
export const businessTypeApi = {
  getBusinessTypeTree,
  getActiveBusinessTypes,
  getBusinessTypesByLevel,
  getChildrenByParentId,
  getBusinessTypeById,
  createBusinessType,
  updateBusinessType,
  deleteBusinessType,
  deleteBusinessTypes,
  updateBusinessTypeStatus,
  checkTypeCodeExists
}
