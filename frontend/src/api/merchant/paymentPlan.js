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
   * @param {boolean} [params.billable] 是否只查询可开票账单
   */
  getPlanPage(params) {
    return request({
      url: `${BASE_URL}/page`,
      method: 'get',
      params
    })
  },

  /**
   * 根据ID查询账单
   */
  getById(id) {
    return request({
      url: `${BASE_URL}/${id}`,
      method: 'get'
    })
  },

  /**
   * 从计划记录生成正式账单
   * @param {number|string} planId 计划记录ID
   */
  generateBillFromPlan(planId) {
    return request({
      url: `${BASE_URL}/generate-from-plan/${planId}`,
      method: 'post'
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
   * 登记收款（使用DTO，支持凭证关联）
   * @param {Object} data 登记数据
   * @param {number|string} data.planId 计划ID
   * @param {number} data.paidAmount 已付金额
   * @param {number} [data.lateFeeAmount] 滞纳金
   * @param {string} [data.remark] 备注
   * @param {number|string} [data.voucherId] 关联的凭证ID
   * @param {string} [data.paymentChannel] 支付通道
   * @param {string} [data.processRemark] 处理意见
   */
  registerPaymentWithDTO(data) {
    return request({
      url: `${BASE_URL}/register-payment`,
      method: 'post',
      data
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
  },

  /**
   * 调整账单金额
   * @param {number|string} id 账单ID
   * @param {Object} data 调整参数
   * @param {string} data.adjustType INCREASE/DECREASE
   * @param {number} data.adjustAmount 调整金额
   * @param {string} [data.adjustReason] 调整原因
   */
  adjustBillAmount(id, data) {
    return request({
      url: `${BASE_URL}/adjust/${id}`,
      method: 'put',
      data
    })
  },

  /**
   * 向已有账单添加临时费用
   * @param {number|string} billId 账单ID
   * @param {Object} data 费用数据
   */
  addFeeToBill(billId, data) {
    return request({
      url: `${BASE_URL}/${billId}/add-fee`,
      method: 'post',
      data
    })
  },

  /**
   * 重新生成账单（重新汇总关联费用）
   * @param {number|string} id 账单ID
   */
  regenerateBill(id) {
    return request({
      url: `${BASE_URL}/regenerate/${id}`,
      method: 'post'
    })
  },

  /**
   * 手动批量生成账单
   * @param {Array<number|string>} planIds 计划ID列表
   */
  batchGenerateBill(planIds) {
    return request({
      url: `${BASE_URL}/batch-generate-bill`,
      method: 'post',
      data: planIds
    })
  },

  /**
   * 确认账单（PENDING → CONFIRMED）
   * @param {number|string} id 账单ID
   */
  confirmBill(id) {
    return request({
      url: `${BASE_URL}/confirm/${id}`,
      method: 'put'
    })
  },

  /**
   * 提交账单审批
   * @param {number|string} id 账单ID
   */
  submitBillApproval(id) {
    return request({
      url: `${BASE_URL}/submit-approval/${id}`,
      method: 'post'
    })
  },

  /**
   * 获取账单审批进度
   * @param {number|string} id 账单ID
   */
  getApprovalProgress(id) {
    return request({
      url: `${BASE_URL}/approval-progress/${id}`,
      method: 'get'
    })
  },

  /**
   * 检查账单是否可以提交审批
   * @param {number|string} id 账单ID
   */
  canSubmitApproval(id) {
    return request({
      url: `${BASE_URL}/can-submit-approval/${id}`,
      method: 'get'
    })
  },

  /**
   * 检查账单是否正在审批中
   * @param {number|string} id 账单ID
   */
  isInApproval(id) {
    return request({
      url: `${BASE_URL}/is-in-approval/${id}`,
      method: 'get'
    })
  },

  /** 批量收款登记 */
  batchRegisterPayment(data) {
    return request({
      url: `${BASE_URL}/batch-register`,
      method: 'post',
      data
    })
  },

  /** 按ID获取账单详情 */
  getById(id) {
    return request({
      url: `${BASE_URL}/${id}`,
      method: 'get'
    })
  },

  /** 按商户ID查询待收账单 */
  getPendingByMerchant(merchantId) {
    return request({
      url: `${BASE_URL}/pending-by-merchant/${merchantId}`,
      method: 'get'
    })
  },

  /** 查询商户预收款余额 */
  getPrepaymentBalance(merchantId) {
    return request({
      url: `${BASE_URL}/prepayment-balance/${merchantId}`,
      method: 'get'
    })
  },
}

export default paymentPlanApi
