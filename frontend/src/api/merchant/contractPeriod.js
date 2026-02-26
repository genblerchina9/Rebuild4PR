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
 * 批量保存分段（保存合同分段配置）
 * @param {number|string} contractId 合同ID
 * @param {Array} periods 分段列表
 */
export function batchSavePeriods(contractId, periods) {
  return request({
    url: `${BASE_URL}/batch-save/${contractId}`,
    method: 'post',
    data: periods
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
 * @param {string} startDate 开始日期 (yyyy-MM-dd)
 * @param {string} endDate 结束日期 (yyyy-MM-dd)
 */
export function splitByNaturalYear(contractId, startDate, endDate) {
  return request({
    url: `${BASE_URL}/auto-split/natural-year`,
    method: 'post',
    params: { contractId, startDate, endDate }
  })
}

/**
 * 按合同年拆分
 * @param {number|string} contractId 合同ID
 * @param {string} startDate 开始日期 (yyyy-MM-dd)
 * @param {string} endDate 结束日期 (yyyy-MM-dd)
 */
export function splitByContractYear(contractId, startDate, endDate) {
  return request({
    url: `${BASE_URL}/auto-split/contract-year`,
    method: 'post',
    params: { contractId, startDate, endDate }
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

/**
 * 获取分段阶梯扣率列表
 * @param {number|string} periodId 分段ID
 */
export function getCommissionTiers(periodId) {
  return request({
    url: `${BASE_URL}/${periodId}/commission-tiers`,
    method: 'get'
  })
}

/**
 * 保存分段阶梯扣率
 * @param {number|string} periodId 分段ID
 * @param {Array} tiers 阶梯扣率列表
 */
export function saveCommissionTiers(periodId, tiers) {
  return request({
    url: `${BASE_URL}/${periodId}/commission-tiers`,
    method: 'post',
    data: tiers
  })
}

export default {
  getPeriodsByContractId,
  getPeriodById,
  createPeriod,
  batchSavePeriods,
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
  savePeriodFreeRents,
  getCommissionTiers,
  saveCommissionTiers
}

export const contractPeriodApi = {
  getPeriodsByContractId,
  getPeriodById,
  createPeriod,
  batchSavePeriods,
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
  savePeriodFreeRents,
  getCommissionTiers,
  saveCommissionTiers
}
