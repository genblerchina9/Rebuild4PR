/**
 * 应收应付计划 API
 */
import request from '@/utils/request'

const BASE_URL = '/merchant/payment-plan'

export const paymentPlanApi = {
  /**
   * 根据合同ID获取计划列表
   * @param {number|string} contractId 合同ID
   */
  getByContractId(contractId) {
    return request({
      url: `${BASE_URL}/contract/${contractId}`,
      method: 'get'
    })
  },

  /**
   * 根据状态获取计划列表
   * @param {string} status 状态
   */
  getByStatus(status) {
    return request({
      url: `${BASE_URL}/status/${status}`,
      method: 'get'
    })
  },

  /**
   * 获取逾期计划列表
   */
  getOverduePlans() {
    return request({
      url: `${BASE_URL}/overdue`,
      method: 'get'
    })
  },

  /**
   * 生成收付计划
   * @param {number|string} contractId 合同ID
   */
  generatePaymentPlan(contractId) {
    return request({
      url: `${BASE_URL}/generate/${contractId}`,
      method: 'post'
    })
  },

  /**
   * 手动生成账单
   * @param {Object} data 生成参数
   * @param {number|string} data.contractId 合同ID
   * @param {Array<number|string>} [data.monthlyFeeIds] 月度费用ID列表
   * @param {number} [data.periodNum] 期数
   * @param {string} [data.yearMonth] 月份 YYYY-MM
   */
  generateManualPlan(data) {
    return request({
      url: `${BASE_URL}/generate-manual`,
      method: 'post',
      data
    })
  },

  /**
   * 全局账单分页查询
   * @param {Object} params 查询参数
   * @param {number} [params.page=1] 页码
   * @param {number} [params.size=20] 每页条数
   * @param {string} [params.status] 状态：PENDING/PAID/PARTIAL/OVERDUE
   * @param {string} [params.contractNo] 合同编号（模糊搜索）
   * @param {string} [params.merchantName] 商户名称（模糊搜索）
   * @param {string} [params.dueDateStart] 截止日期开始 YYYY-MM-DD
   * @param {string} [params.dueDateEnd] 截止日期结束 YYYY-MM-DD
   */
  getPlanPage(params) {
    return request({
      url: `${BASE_URL}/page`,
      method: 'get',
      params
    })
  },

  /**
   * 获取逾期汇总
   */
  getOverdueSummary() {
    return request({
      url: `${BASE_URL}/overdue-summary`,
      method: 'get'
    })
  },

  /**
   * 登记收款
   * @param {number|string} id 计划ID
   * @param {number} paidAmount 已付金额
   * @param {number} lateFeeAmount 滞纳金
   */
  registerPayment(id, paidAmount, lateFeeAmount = null) {
    return request({
      url: `${BASE_URL}/pay/${id}`,
      method: 'put',
      params: { paidAmount, lateFeeAmount }
    })
  },

  /**
   * 删除合同的收付计划
   * @param {number|string} contractId 合同ID
   */
  deleteByContractId(contractId) {
    return request({
      url: `${BASE_URL}/contract/${contractId}`,
      method: 'delete'
    })
  },

  /**
   * 更新逾期状态
   */
  updateOverdueStatus() {
    return request({
      url: `${BASE_URL}/update-overdue`,
      method: 'post'
    })
  },

  /**
   * 计算滞纳金
   * @param {number|string} id 计划ID
   */
  calculateLateFee(id) {
    return request({
      url: `${BASE_URL}/late-fee/${id}`,
      method: 'get'
    })
  },

  /**
   * 获取计划汇总
   * @param {number|string} contractId 合同ID
   */
  getPlanSummary(contractId) {
    return request({
      url: `${BASE_URL}/summary/${contractId}`,
      method: 'get'
    })
  }
}

export default paymentPlanApi
