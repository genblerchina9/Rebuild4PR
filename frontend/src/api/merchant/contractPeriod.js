/**
 * 合同分段配置 API
 */
import request from '@/utils/request'

const BASE_URL = '/merchant/contract-period'

/**
 * 获取合同的分段列表
 * @param {number|string} contractId 合同ID
 */
export function getPeriodsByContractId(contractId) {
  return request({
    url: `${BASE_URL}/contract/${contractId}`,
    method: 'get'
  })
}

/**
 * 获取分段详情
 * @param {number|string} id 分段ID
 */
export function getPeriodById(id) {
  return request({
    url: `${BASE_URL}/${id}`,
    method: 'get'
  })
}

/**
 * 创建分段
 * @param {Object} data 分段数据
 */
export function createPeriod(data) {
  return request({
    url: `${BASE_URL}/create`,
    method: 'post',
    data
  })
}

/**
 * 批量创建分段（自动拆分）
 * @param {Object} data 包含 contractId 和拆分配置
 */
export function batchCreatePeriods(data) {
  return request({
    url: `${BASE_URL}/batch-create`,
    method: 'post',
    data
  })
}

/**
 * 更新分段
 * @param {Object} data 分段数据
 */
export function updatePeriod(data) {
  return request({
    url: `${BASE_URL}/update`,
    method: 'put',
    data
  })
}

/**
 * 删除分段
 * @param {number|string} id 分段ID
 */
export function deletePeriod(id) {
  return request({
    url: `${BASE_URL}/${id}`,
    method: 'delete'
  })
}

/**
 * 按自然年拆分
 * @param {number|string} contractId 合同ID
 * @param {Object} baseConfig 基础配置（租金、费用等）
 */
export function splitByNaturalYear(contractId, baseConfig) {
  return request({
    url: `${BASE_URL}/split/natural-year`,
    method: 'post',
    data: { contractId, ...baseConfig }
  })
}

/**
 * 按合同年拆分
 * @param {number|string} contractId 合同ID
 * @param {Object} baseConfig 基础配置
 */
export function splitByContractYear(contractId, baseConfig) {
  return request({
    url: `${BASE_URL}/split/contract-year`,
    method: 'post',
    data: { contractId, ...baseConfig }
  })
}

/**
 * 复制分段
 * @param {number|string} id 分段ID
 */
export function copyPeriod(id) {
  return request({
    url: `${BASE_URL}/${id}/copy`,
    method: 'post'
  })
}

/**
 * 更新分段排序
 * @param {Array} sortData 排序数据 [{id, sortOrder}]
 */
export function updatePeriodSort(sortData) {
  return request({
    url: `${BASE_URL}/sort`,
    method: 'put',
    data: sortData
  })
}

/**
 * 获取分段费用项列表
 * @param {number|string} periodId 分段ID
 */
export function getPeriodFees(periodId) {
  return request({
    url: `${BASE_URL}/${periodId}/fees`,
    method: 'get'
  })
}

/**
 * 保存分段费用项
 * @param {number|string} periodId 分段ID
 * @param {Array} fees 费用项列表
 */
export function savePeriodFees(periodId, fees) {
  return request({
    url: `${BASE_URL}/${periodId}/fees`,
    method: 'post',
    data: fees
  })
}

/**
 * 获取分段免租期列表
 * @param {number|string} periodId 分段ID
 */
export function getPeriodFreeRents(periodId) {
  return request({
    url: `${BASE_URL}/${periodId}/free-rents`,
    method: 'get'
  })
}

/**
 * 保存分段免租期
 * @param {number|string} periodId 分段ID
 * @param {Array} freeRents 免租期列表
 */
export function savePeriodFreeRents(periodId, freeRents) {
  return request({
    url: `${BASE_URL}/${periodId}/free-rents`,
    method: 'post',
    data: freeRents
  })
}

export default {
  getPeriodsByContractId,
  getPeriodById,
  createPeriod,
  batchCreatePeriods,
  updatePeriod,
  deletePeriod,
  splitByNaturalYear,
  splitByContractYear,
  copyPeriod,
  updatePeriodSort,
  getPeriodFees,
  savePeriodFees,
  getPeriodFreeRents,
  savePeriodFreeRents
}

export const contractPeriodApi = {
  getPeriodsByContractId,
  getPeriodById,
  createPeriod,
  batchCreatePeriods,
  updatePeriod,
  deletePeriod,
  splitByNaturalYear,
  splitByContractYear,
  copyPeriod,
  updatePeriodSort,
  getPeriodFees,
  savePeriodFees,
  getPeriodFreeRents,
  savePeriodFreeRents
}
