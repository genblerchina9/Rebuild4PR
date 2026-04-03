/**
 * 凭证字段定义 API
 */
import request from '@/utils/request'

const BASE_URL = '/finance/voucher-field'

export const voucherFieldApi = {
  /**
   * 查询字段定义列表
   */
  list(params) {
    return request({ url: `${BASE_URL}/list`, method: 'get', params })
  },

  /**
   * 获取字段定义详情
   */
  getById(id) {
    return request({ url: `${BASE_URL}/${id}`, method: 'get' })
  },

  /**
   * 创建字段定义
   */
  create(data) {
    return request({ url: `${BASE_URL}/create`, method: 'post', data })
  },

  /**
   * 修改字段定义
   */
  update(data) {
    return request({ url: `${BASE_URL}/update`, method: 'put', data })
  },

  /**
   * 删除字段定义
   */
  delete(id) {
    return request({ url: `${BASE_URL}/${id}`, method: 'delete' })
  }
}

export default voucherFieldApi
