/**
 * 发票管理 API
 */
import request from '@/utils/request'

const BASE_URL = '/invoice'

export const invoiceApi = {
  // ========== 开票申请接口 ==========

  /**
   * 创建开票申请（商户端）
   * @param {Object} data
   * @param {Array<number|string>} data.billIds 账单ID列表
   * @param {string} data.deliverType 交付方式: 1=微信卡包, 2=邮箱
   * @param {string} [data.remark] 备注
   */
  createRequest(data) {
    return request({
      url: `${BASE_URL}/request/create`,
      method: 'post',
      data
    })
  },

  /**
   * 我的申请列表（商户端）
   * @param {Object} params
   * @param {string} [params.status='ALL'] 状态: ALL/PENDING/PROCESSING/DONE/FAILED
   * @param {number} [params.page=1] 页码
   * @param {number} [params.size=10] 每页条数
   */
  getMyRequests(params) {
    return request({
      url: `${BASE_URL}/request/my`,
      method: 'get',
      params
    })
  },

  /**
   * 获取开票申请统计（待开票、开票中、已完成数量及本月金额）
   */
  getRequestStatistics() {
    return request({
      url: `${BASE_URL}/request/statistics`,
      method: 'get'
    })
  },

  /**
   * 待开票申请列表（财务）
   * @param {Object} params
   * @param {number} [params.page=1] 页码
   * @param {number} [params.size=10] 每页条数
   */
  getPendingRequests(params) {
    return request({
      url: `${BASE_URL}/request/pending`,
      method: 'get',
      params
    })
  },

  /**
   * 申请详情
   * @param {number|string} id 申请ID
   */
  getRequestDetail(id) {
    return request({
      url: `${BASE_URL}/request/${id}`,
      method: 'get'
    })
  },

  // ========== 财务开票接口 ==========

  /**
   * 执行开票
   * @param {Object} data
   * @param {number|string} data.requestId 申请ID
   * @param {string} data.invoiceType 发票类型: 1=专票, 2=普票
   * @param {string} [data.remark] 备注
   */
  issueInvoice(data) {
    return request({
      url: `${BASE_URL}/issue`,
      method: 'post',
      data
    })
  },

  /**
   * 查询开票状态
   * @param {number|string} id 发票记录ID
   */
  queryInvoiceStatus(id) {
    return request({
      url: `${BASE_URL}/record/${id}/status`,
      method: 'get'
    })
  },

  /**
   * 发票红冲（需要调用多个诺诺 API，超时时间设为 60 秒）
   * @param {Object} data
   * @param {number|string} data.recordId 发票记录ID
   * @param {string} data.reason 红冲原因
   */
  redFlushInvoice(data) {
    return request({
      url: `${BASE_URL}/red-flush`,
      method: 'post',
      data,
      timeout: 60000  // 红冲需要调用申请确认单 + 查询状态 + 快捷冲红，需要更长时间
    })
  },

  /**
   * 补交付
   * @param {Object} data
   * @param {number|string} data.recordId 发票记录ID
   * @param {string} data.deliverType 交付方式: 1=微信卡包, 2=邮箱
   * @param {string} [data.buyerEmail] 买家邮箱（deliverType=2时必填）
   */
  deliverInvoice(data) {
    return request({
      url: `${BASE_URL}/deliver`,
      method: 'post',
      data
    })
  },

  /**
   * 获取商户发票信息（用于开票申请自动填充）
   * @param {number|string} contractId 合同ID
   */
  getMerchantInvoiceInfo(contractId) {
    return request({
      url: `${BASE_URL}/merchant-info`,
      method: 'get',
      params: { contractId }
    })
  },

  /**
   * 获取商户开票信息列表
   * @param {number|string} merchantId 商户ID
   */
  getMerchantInvoiceInfoList(merchantId) {
    return request({
      url: `/merchant/invoice-info/list`,
      method: 'get',
      params: { merchantId }
    })
  },

  /**
   * 根据合同ID获取商户开票信息列表
   * @param {number|string} contractId 合同ID
   */
  getInvoiceInfoListByContract(contractId) {
    return request({
      url: `/merchant/invoice-info/list-by-contract`,
      method: 'get',
      params: { contractId }
    })
  },

  /**
   * 发票记录列表
   * @param {Object} params
   * @param {number} [params.page=1] 页码
   * @param {number} [params.size=10] 每页条数
   */
  getInvoiceRecords(params) {
    return request({
      url: `${BASE_URL}/record/list`,
      method: 'get',
      params
    })
  },

  /**
   * 开票处理汇总数据（待开票数量、金额、今日已开票）
   */
  getProcessSummary() {
    return request({
      url: `${BASE_URL}/process/summary`,
      method: 'get'
    })
  },

  /**
   * 发票记录汇总数据（本月开票金额、总数量、专票数量、普票数量）
   */
  getRecordSummary() {
    return request({
      url: `${BASE_URL}/record/summary`,
      method: 'get'
    })
  },

  /**
   * 获取发票记录详情（只查本地数据库，不调用开票平台）
   */
  getRecordDetail(id) {
    return request({
      url: `${BASE_URL}/record/${id}`,
      method: 'get'
    })
  },

  /**
   * 刷新发票状态（从开票平台同步最新状态，仅在 PROCESSING 状态时调用）
   */
  refreshInvoiceStatus(id) {
    return request({
      url: `${BASE_URL}/record/${id}/refresh`,
      method: 'post'
    })
  },

  /**
   * 获取发票管理汇总数据（待开票、开票中、已完成、本月金额、专票数、普票数）
   * v2版本 - 带缓存破坏
   */
  getAllSummary() {
    return request({
      url: `${BASE_URL}/all/summary`,
      method: 'get',
      params: { _v: Date.now() }
    })
  },

  /**
   * 获取发票管理列表（合并待开票申请和已开票记录）
   * v2版本 - 带缓存破坏
   */
  getInvoiceList(params) {
    return request({
      url: `${BASE_URL}/all/list`,
      method: 'get',
      params: { ...params, _v: Date.now() }
    })
  },

  /**
   * 设置默认开票信息
   * @param {Object} data
   * @param {number|string} data.merchantId 商户ID
   * @param {number|string} data.infoId 开票信息ID
   */
  setDefaultInvoiceInfo(data) {
    return request({
      url: `/merchant/invoice-info/set-default`,
      method: 'put',
      data
    })
  }
}

export default invoiceApi
