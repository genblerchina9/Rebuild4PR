import request from '@/utils/request'

const BASE_URL = '/payment/record'

export const paymentRecordApi = {
  /**
   * 提交收款登记
   */
  submit(data) {
    return request({
      url: `${BASE_URL}/submit`,
      method: 'post',
      data
    })
  },

  /**
   * 更新收款登记
   */
  update(id, data) {
    return request({
      url: `${BASE_URL}/update/${id}`,
      method: 'put',
      data
    })
  },

  /**
   * 审核通过
   */
  confirm(id, remark) {
    return request({
      url: `${BASE_URL}/confirm/${id}`,
      method: 'put',
      data: { remark }
    })
  },

  /**
   * 审核驳回
   */
  reject(id, remark) {
    return request({
      url: `${BASE_URL}/reject/${id}`,
      method: 'put',
      data: { remark }
    })
  },

  /**
   * 删除收款记录
   */
  delete(id) {
    return request({
      url: `${BASE_URL}/${id}`,
      method: 'delete'
    })
  },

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
   * 获取收款记录关联的账单列表
   */
  getBills(recordId) {
    return request({
      url: `${BASE_URL}/${recordId}/bills`,
      method: 'get'
    })
  }
}

export default paymentRecordApi
