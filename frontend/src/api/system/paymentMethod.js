/**
 * 付款方式管理 API
 */
import request from '@/utils/request'

const BASE_URL = '/base/payment-method'

export const paymentMethodApi = {
  /**
   * 分页查询付款方式
   * @param {Object} params 查询参数
   */
  getPage(params) {
    return request({
      url: `${BASE_URL}/page`,
      method: 'get',
      params
    })
  },

  /**
   * 获取启用的付款方式列表
   */
  getList() {
    return request({
      url: `${BASE_URL}/list`,
      method: 'get'
    })
  },

  /**
   * 根据ID获取付款方式详情
   * @param {number|string} id 付款方式ID
   */
  getById(id) {
    return request({
      url: `${BASE_URL}/${id}`,
      method: 'get'
    })
  },

  /**
   * 创建付款方式
   * @param {Object} data 付款方式数据
   */
  create(data) {
    return request({
      url: `${BASE_URL}/create`,
      method: 'post',
      data
    })
  },

  /**
   * 更新付款方式
   * @param {Object} data 付款方式数据
   */
  update(data) {
    return request({
      url: `${BASE_URL}/update`,
      method: 'put',
      data
    })
  },

  /**
   * 删除付款方式
   * @param {number|string} id 付款方式ID
   */
  delete(id) {
    return request({
      url: `${BASE_URL}/${id}`,
      method: 'delete'
    })
  },

  /**
   * 更新付款方式状态
   * @param {number|string} id 付款方式ID
   * @param {number} status 状态（0停用 1正常）
   */
  updateStatus(id, status) {
    return request({
      url: `${BASE_URL}/${id}/status/${status}`,
      method: 'put'
    })
  }
}

export default paymentMethodApi
