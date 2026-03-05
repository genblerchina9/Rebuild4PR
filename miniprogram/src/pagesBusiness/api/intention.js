import request from '@/utils/request'

/** 意向分页列表 */
export function getIntentionPage(params) {
  return request.get('/merchant/intention/page', params)
}

/** 意向详情 */
export function getIntentionDetail(id) {
  return request.get('/merchant/intention/' + id)
}

/** 即将到期意向列表 */
export function getExpiringIntentions(params) {
  return request.get('/merchant/intention/expiring', params)
}
