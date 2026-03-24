import request from '@/utils/request'

const BASE_URL = '/payment/deposit'

export const depositApi = {
  /**
   * 分页查询
   */
  getPage(params) {
    return request({
      url: `${BASE_URL}/page`,
      method: 'get',
      params
    })
  },

  /**
   * 获取详情
   */
  getDetail(id) {
    return request({
      url: `${BASE_URL}/${id}`,
      method: 'get'
    })
  },

  /**
   * 新增保证金
   */
  create(data) {
    return request({
      url: BASE_URL,
      method: 'post',
      data
    })
  },

  /**
   * 更新保证金
   */
  update(id, data) {
    return request({
      url: `${BASE_URL}/${id}`,
      method: 'put',
      data
    })
  },

  /**
   * 删除保证金
   */
  delete(id) {
    return request({
      url: `${BASE_URL}/${id}`,
      method: 'delete'
    })
  },

  /**
   * 收款确认
   */
  receive(id, data) {
    return request({
      url: `${BASE_URL}/${id}/receive`,
      method: 'put',
      data
    })
  },

  /**
   * 发起扣款
   */
  deduct(id, data) {
    return request({
      url: `${BASE_URL}/${id}/deduct`,
      method: 'post',
      data
    })
  },

  /**
   * 发起退款
   */
  refund(id, data) {
    return request({
      url: `${BASE_URL}/${id}/refund`,
      method: 'post',
      data
    })
  },

  /**
   * 商户申请抵扣
   */
  offsetApply(id, data) {
    return request({
      url: `${BASE_URL}/${id}/offset-apply`,
      method: 'post',
      data
    })
  },

  /**
   * 意向金转正
   */
  convert(id, data) {
    return request({
      url: `${BASE_URL}/${id}/convert`,
      method: 'post',
      data
    })
  },

  /**
   * 审批通过
   */
  approve(recordId, data) {
    return request({
      url: `${BASE_URL}/approve/${recordId}`,
      method: 'put',
      data
    })
  },

  /**
   * 审批驳回
   */
  reject(recordId, data) {
    return request({
      url: `${BASE_URL}/reject/${recordId}`,
      method: 'put',
      data
    })
  },

  /**
   * 执行操作
   */
  execute(recordId, data) {
    return request({
      url: `${BASE_URL}/execute/${recordId}`,
      method: 'put',
      data
    })
  },

  /**
   * 取消操作
   */
  cancel(recordId, remark) {
    return request({
      url: `${BASE_URL}/cancel/${recordId}`,
      method: 'put',
      params: { remark }
    })
  },

  /**
   * 获取操作记录
   */
  getRecords(id) {
    return request({
      url: `${BASE_URL}/${id}/records`,
      method: 'get'
    })
  },

  /**
   * 获取时间线
   */
  getTimeline(id) {
    return request({
      url: `${BASE_URL}/${id}/timeline`,
      method: 'get'
    })
  },

  /**
   * 获取统计汇总
   */
  getSummary() {
    return request({
      url: `${BASE_URL}/summary`,
      method: 'get'
    })
  },

  /**
   * 校验商户欠费
   */
  checkArrears(merchantId) {
    return request({
      url: `${BASE_URL}/check-arrears/${merchantId}`,
      method: 'get'
    })
  },

  /**
   * 根据合同查询保证金
   */
  getByContract(contractId) {
    return request({
      url: `${BASE_URL}/contract/${contractId}`,
      method: 'get'
    })
  },

  /**
   * 根据意向查询意向金
   */
  getByIntention(intentionId) {
    return request({
      url: `${BASE_URL}/intention/${intentionId}`,
      method: 'get'
    })
  },

  /**
   * 获取保证金类型列表（从费用项目 DEPOSIT 类别）
   */
  getDepositTypes() {
    return request({
      url: `${BASE_URL}/types/deposit`,
      method: 'get',
      timeout: 30000
    })
  },

  /**
   * 获取意向金类型列表（从费用项目 INTENTION 类别）
   */
  getIntentionTypes() {
    return request({
      url: `${BASE_URL}/types/intention`,
      method: 'get',
      timeout: 30000
    })
  }
}

export default depositApi
