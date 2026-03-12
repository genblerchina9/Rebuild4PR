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
   * 发票红冲
   * @param {Object} data
   * @param {number|string} data.recordId 发票记录ID
   * @param {string} data.reason 红冲原因
   */
  redFlushInvoice(data) {
    return request({
      url: `${BASE_URL}/red-flush`,
      method: 'post',
      data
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
  }
}

export default invoiceApi
