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
    params: {
      importId,
      generateBill
    }
  })
}

/**
 * 根据合同ID和期数获取月度费用列表
 * @param {number|string} contractId 合同ID
 * @param {number} periodNum 期数
 */
export function getByContractIdAndPeriodNum(contractId, periodNum) {
  return request({
    url: `${BASE_URL}/contract/${contractId}/period/${periodNum}`,
    method: 'get'
  })
}

/**
 * 根据账单ID获取关联费用列表
 * @param {number|string} billId 账单ID
 */
export function getFeesByBillId(billId) {
  return request({
    url: `${BASE_URL}/bill/${billId}`,
    method: 'get'
  })
}

/**
 * 生成月度费用分解
 * @param {number|string} contractId 合同ID
 */
export function generateMonthlyFees(contractId) {
  return request({
    url: `${BASE_URL}/generate/${contractId}`,
    method: 'post',
    timeout: 60000
  })
}

/**
 * 重新生成月度费用分解
 * @param {number|string} contractId 合同ID
 */
export function regenerateMonthlyFees(contractId) {
  return request({
    url: `${BASE_URL}/regenerate/${contractId}`,
    method: 'post',
    timeout: 60000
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

/**
 * 手动费用分页查询（全局）
 * @param {Object} params 查询参数
 */
export function getManualFeePage(params) {
  return request({
    url: `${BASE_URL}/manual/page`,
    method: 'get',
    params
  })
}

/**
 * 将选中费用关联到已有账单
 * @param {Object} data { feeIds: [], billId: Long }
 */
export function linkFeesToBill(data) {
  return request({
    url: `${BASE_URL}/link-to-bill`,
    method: 'post',
    data
  })
}

/**
 * 从选中费用生成独立账单
 * @param {Object} data { feeIds: [] }
 */
export function generateBillFromFees(data) {
  return request({
    url: `${BASE_URL}/generate-bill`,
    method: 'post',
    data
  })
}

/**
 * 批量自动导入结算（按合同+月份分组匹配已有账单/结算单）
 */
export function autoLinkFees(data) {
  return request({
    url: `${BASE_URL}/auto-link`,
    method: 'post',
    data
  })
}

/**
 * 删除手动录入的费用
 * @param {number|string} feeId 费用ID
 */
export function deleteManualFee(feeId) {
  return request({
    url: `${BASE_URL}/manual/${feeId}`,
    method: 'delete'
  })
}

/**
 * 审核确认费用（DRAFT → CONFIRMED）
 * @param {Array<number|string>} feeIds 费用ID列表
 */
export function confirmFees(feeIds) {
  return request({
    url: `${BASE_URL}/confirm`,
    method: 'post',
    data: feeIds
  })
}

/**
 * 退还费用
 * @param {number|string} id 费用ID
 * @param {Object} data { refundAmount, remark }
 */
export function refundFee(id, data) {
  return request({
    url: `${BASE_URL}/${id}/refund`,
    method: 'post',
    data
  })
}

/**
 * 重算扣点租金
 * @param {number|string} contractId 合同ID
 * @param {string} yearMonth 年月(YYYY-MM)
 */
export function recalculateCommission(contractId, yearMonth) {
  return request({
    url: `${BASE_URL}/recalculate-commission`,
    method: 'post',
    params: { contractId, yearMonth }
  })
}

export default {
  getMonthlyFeesByContractId,
  getByContractIdAndPeriodNum,
  getFeesByBillId,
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
  confirmImport,
  getManualFeePage,
  linkFeesToBill,
  generateBillFromFees,
  deleteManualFee,
  confirmFees,
  refundFee,
  recalculateCommission
}

export const contractMonthlyFeeApi = {
  getMonthlyFeesByContractId,
  getByContractIdAndPeriodNum,
  getFeesByBillId,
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
  confirmImport,
  getManualFeePage,
  linkFeesToBill,
  generateBillFromFees,
  deleteManualFee,
  confirmFees,
  refundFee,
  recalculateCommission
}
