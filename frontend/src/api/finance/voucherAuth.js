/**
 * 凭证操作权限 API
 */
import request from '@/utils/request'

const BASE_URL = '/finance/voucher-auth'

export var voucherAuthApi = {
  /**
   * 查询某凭证定义的授权用户列表
   */
  listByVoucherId(voucherId) {
    return request({ url: BASE_URL + '/list/' + voucherId, method: 'get' })
  },

  /**
   * 查询当前用户有权限的凭证定义ID列表
   */
  myVouchers(userId) {
    return request({ url: BASE_URL + '/my-vouchers', method: 'get', params: { userId: userId } })
  },

  /**
   * 批量设置凭证定义的授权用户
   */
  batchSave(data) {
    return request({ url: BASE_URL + '/batch-save', method: 'post', data: data })
  },

  /**
   * 删除某凭证定义的所有授权
   */
  deleteByVoucherId(voucherId) {
    return request({ url: BASE_URL + '/voucher/' + voucherId, method: 'delete' })
  }
}

export default voucherAuthApi
