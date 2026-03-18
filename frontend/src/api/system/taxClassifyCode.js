/**
 * 税收分类编码 API
 */
import request from '@/utils/request'

export const taxClassifyCodeApi = {
  /**
   * 获取所有末级税收分类编码
   */
  listLeafCodes() {
    return request({
      url: '/system/tax-classify-code/list',
      method: 'get'
    })
  },

  /**
   * 根据ID获取详情
   */
  getById(id) {
    return request({
      url: `/system/tax-classify-code/${id}`,
      method: 'get'
    })
  },

  /**
   * 根据编码获取详情
   */
  getByCode(code) {
    return request({
      url: `/system/tax-classify-code/by-code/${code}`,
      method: 'get'
    })
  }
}
