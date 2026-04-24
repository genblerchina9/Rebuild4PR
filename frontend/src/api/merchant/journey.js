import request from '@/utils/request'

/**
 * 获取商户旅程数据
 * @param {number|string} merchantId 商户ID
 * @returns {Promise} 旅程数据
 */
export function getMerchantJourney(merchantId) {
  return request({
    url: `/merchant/journey/${merchantId}`,
    method: 'get'
  })
}

/**
 * 搜索商户（旅程页下拉选择用）
 * @param {string} keyword 搜索关键词
 * @returns {Promise} 商户列表
 */
export function searchMerchants(keyword) {
  return request({
    url: '/merchant/journey/search',
    method: 'get',
    params: { keyword }
  })
}
