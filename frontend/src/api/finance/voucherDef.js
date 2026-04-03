/**
 * 凭证定义管理 API
 */
import request from '@/utils/request'

const BASE_URL = '/finance/voucher-def'

export const voucherDefApi = {
  /**
   * 分页查询凭证定义
   */
  getPage(params) {
    return request({ url: `${BASE_URL}/page`, method: 'get', params })
  },

  /**
   * 获取凭证定义详情（含子表）
   */
  getDetail(id) {
    return request({ url: `${BASE_URL}/${id}`, method: 'get' })
  },

  /**
   * 创建凭证定义
   */
  create(data) {
    return request({ url: `${BASE_URL}/create`, method: 'post', data })
  },

  /**
   * 修改凭证定义
   */
  update(data) {
    return request({ url: `${BASE_URL}/update`, method: 'put', data })
  },

  /**
   * 删除凭证定义
   */
  delete(id) {
    return request({ url: `${BASE_URL}/${id}`, method: 'delete' })
  }
}

export default voucherDefApi
