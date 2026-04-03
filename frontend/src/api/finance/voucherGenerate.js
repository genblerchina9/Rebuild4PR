/**
 * 凭证生成 API
 */
import request from '@/utils/request'

const BASE_URL = '/finance/voucher-generate'

export const voucherGenerateApi = {
  /**
   * 预览凭证（不实际生成，仅返回VoucherData）
   */
  preview(params) {
    return request({ url: `${BASE_URL}/preview`, method: 'post', data: params })
  },

  /**
   * 生成凭证（可同时上传至ERP）
   */
  generate(params) {
    return request({ url: `${BASE_URL}/generate`, method: 'post', data: params })
  },

  /**
   * 上传凭证至ERP
   */
  upload(recordId) {
    return request({ url: `${BASE_URL}/upload/${recordId}`, method: 'post' })
  },

  /**
   * 分组上传凭证至ERP
   */
  uploadGrouped(recordId) {
    return request({ url: `${BASE_URL}/upload-grouped/${recordId}`, method: 'post' })
  }
}

export default voucherGenerateApi
