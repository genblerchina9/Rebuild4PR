import request from '@/utils/request'

/** 合同分页列表 */
export function getContractPage(params) {
  return request.get('/merchant/contract/page', params)
}

/** 合同详情 */
export function getContractDetail(id) {
  return request.get('/merchant/contract/' + id)
}

/** 有效合同列表 */
export function getActiveContracts(params) {
  return request.get('/merchant/contract/active-list', params)
}
