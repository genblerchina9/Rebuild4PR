/**
 * 合同月度费用分解 API
 * 基础路径：/merchant/monthly-fee
 */
import request from '@/utils/request'

const BASE_URL = '/merchant/monthly-fee'

/**
 * 获取合同月度费用列表
 * @param {number|string} contractId 合同ID
 */
export function getMonthlyFees(contractId) {
  return request({
    url: `${BASE_URL}/contract/${contractId}`,
    method: 'get'
  })
}

/**
 * 生成月度费用分解表
 * @param {number|string} contractId 合同ID
 */
export function generateMonthlyFees(contractId) {
  return request({
    url: `${BASE_URL}/generate/${contractId}`,
    method: 'post'
  })
}

/**
 * 删除月度费用分解表
 * @param {number|string} contractId 合同ID
 */
export function deleteMonthlyFees(contractId) {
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

export default {
  getMonthlyFees,
  generateMonthlyFees,
  deleteMonthlyFees,
  exportMonthlyFees
}

export const monthlyFeeApi = {
  getMonthlyFees,
  generateMonthlyFees,
  deleteMonthlyFees,
  exportMonthlyFees
}
