/**
 * 合同月度费用分解 API
 */
import request from '@/utils/request'

const BASE_URL = '/merchant/monthly-fee'

/**
 * 获取合同的月度费用分解列表
 * @param {number|string} contractId 合同ID
 */
export function getMonthlyFeesByContractId(contractId) {
  return request({
    url: `${BASE_URL}/contract/${contractId}`,
    method: 'get'
  })
}

/**
 * 费用录入（手动录入费用）
 * @param {Object} data 费用数据
 * @param {number|string} data.contractId 合同ID
 * @param {number|string} data.feeItemId 费用项目ID
 * @param {string} data.feeType 费用类型：NORMAL/ADJUST/REDUCE/SUPPLEMENT
 * @param {string} data.yearMonth 计入月份 YYYY-MM
 * @param {string} data.billDate 出单日期 YYYY-MM-DD
 * @param {string} data.dueDate 应付截止日 YYYY-MM-DD
 * @param {number} data.amount 金额（正数=增收，负数=减免）
 * @param {string} data.remark 备注
 */
export function addManualFee(data) {
  return request({
    url: `${BASE_URL}/manual`,
    method: 'post',
    data
  })
}

/**
 * 批量费用录入
 * @param {Object} data 批量录入数据
 * @param {Array<number|string>} data.contractIds 合同ID列表
 * @param {number|string} data.feeItemId 费用项目ID
 * @param {string} data.feeType 费用类型：NORMAL/ADJUST/REDUCE/SUPPLEMENT
 * @param {string} data.yearMonth 计入月份 YYYY-MM
 * @param {string} data.billDate 出单日期 YYYY-MM-DD
 * @param {string} data.dueDate 应付截止日 YYYY-MM-DD
 * @param {string} data.amountMode 金额模式：FIXED/RATIO/AREA
 * @param {number} data.amount 金额/比例
 * @param {string} data.remark 备注
 */
export function batchAddFee(data) {
  return request({
    url: `${BASE_URL}/batch`,
    method: 'post',
    data
  })
}

/**
 * 下载费用导入模板
 */
export function downloadTemplate() {
  return request({
    url: `${BASE_URL}/template`,
    method: 'get',
    responseType: 'blob'
  })
}

/**
 * 校验导入数据
 * @param {File} file Excel文件
 */
export function validateImport(file) {
  const formData = new FormData()
  formData.append('file', file)
  return request({
    url: `${BASE_URL}/import/validate`,
    method: 'post',
    data: formData,
    headers: {
      'Content-Type': 'multipart/form-data'
    }
  })
}

/**
 * 确认导入
 * @param {string} importId 校验时返回的临时ID
 * @param {boolean} generateBill 是否立即生成账单
 */
export function confirmImport(importId, generateBill = false) {
  return request({
    url: `${BASE_URL}/import/confirm`,
    method: 'post',
    data: {
      importId,
      generateBill
    }
  })
}

/**
 * 生成月度费用分解
 * @param {number|string} contractId 合同ID
 */
export function generateMonthlyFees(contractId) {
  return request({
    url: `${BASE_URL}/generate/${contractId}`,
    method: 'post'
  })
}

/**
 * 重新生成月度费用分解
 * @param {number|string} contractId 合同ID
 */
export function regenerateMonthlyFees(contractId) {
  return request({
    url: `${BASE_URL}/regenerate/${contractId}`,
    method: 'post'
  })
}

/**
 * 更新单条月度费用
 * @param {Object} data 月度费用数据
 */
export function updateMonthlyFee(data) {
  return request({
    url: `${BASE_URL}/update`,
    method: 'put',
    data
  })
}

/**
 * 批量更新月度费用
 * @param {Array} data 月度费用列表
 */
export function batchUpdateMonthlyFees(data) {
  return request({
    url: `${BASE_URL}/batch-update`,
    method: 'put',
    data
  })
}

/**
 * 删除合同的月度费用分解
 * @param {number|string} contractId 合同ID
 */
export function deleteMonthlyFeesByContractId(contractId) {
  return request({
    url: `${BASE_URL}/contract/${contractId}`,
    method: 'delete'
  })
}

/**
 * 导出月度费用分解Excel
 * @param {number|string} contractId 合同ID
 */
export function exportMonthlyFees(contractId) {
  return request({
    url: `${BASE_URL}/export/${contractId}`,
    method: 'get',
    responseType: 'blob'
  })
}

/**
 * 获取月度费用汇总
 * @param {number|string} contractId 合同ID
 */
export function getMonthlyFeeSummary(contractId) {
  return request({
    url: `${BASE_URL}/summary/${contractId}`,
    method: 'get'
  })
}

export default {
  getMonthlyFeesByContractId,
  generateMonthlyFees,
  regenerateMonthlyFees,
  updateMonthlyFee,
  batchUpdateMonthlyFees,
  deleteMonthlyFeesByContractId,
  exportMonthlyFees,
  getMonthlyFeeSummary,
  addManualFee,
  batchAddFee,
  downloadTemplate,
  validateImport,
  confirmImport
}

export const contractMonthlyFeeApi = {
  getMonthlyFeesByContractId,
  generateMonthlyFees,
  regenerateMonthlyFees,
  updateMonthlyFee,
  batchUpdateMonthlyFees,
  deleteMonthlyFeesByContractId,
  exportMonthlyFees,
  getMonthlyFeeSummary,
  addManualFee,
  batchAddFee,
  downloadTemplate,
  validateImport,
  confirmImport
}
