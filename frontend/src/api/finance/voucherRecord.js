/**
 * 凭证结转记录 API
 */
import request from '@/utils/request'

const BASE_URL = '/finance/voucher-record'

export const voucherRecordApi = {
  /**
   * 分页查询结转记录
   */
  getPage(params) {
    return request({ url: `${BASE_URL}/page`, method: 'get', params })
  },

  /**
   * 获取结转记录详情（解析XML）
   */
  getDetail(id) {
    return request({ url: `${BASE_URL}/${id}`, method: 'get' })
  },

  /**
   * 重新上传凭证至ERP
   */
  reupload(id) {
    return request({ url: `${BASE_URL}/reupload/${id}`, method: 'post' })
  },

  /**
   * 获取分组上传详情
   */
  getGroupDetails(recordId) {
    return request({ url: `${BASE_URL}/group-details/${recordId}`, method: 'get' })
  },

  /**
   * 检查凭证是否已结转
   */
  checkDuplicate(voucherId, voucherDate) {
    return request({
      url: `${BASE_URL}/check-duplicate`,
      method: 'get',
      params: { voucherId, voucherDate }
    })
  }
}

export default voucherRecordApi
