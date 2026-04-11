import request from '@/utils/request'

export function createMergeOrder(data) {
  return request({ url: '/asset/merge-order/create', method: 'post', data })
}

export function updateMergeOrder(data) {
  return request({ url: '/asset/merge-order/update', method: 'put', data })
}

export function submitMergeOrder(id) {
  return request({ url: `/asset/merge-order/${id}/submit`, method: 'post' })
}

export function approveMergeOrder(id, comment) {
  return request({ url: `/asset/merge-order/${id}/approve`, method: 'post', params: { comment } })
}

export function rejectMergeOrder(id, comment) {
  return request({ url: `/asset/merge-order/${id}/reject`, method: 'post', params: { comment } })
}

export function cancelMergeOrder(id) {
  return request({ url: `/asset/merge-order/${id}/cancel`, method: 'post' })
}

export function getMergeOrderPage(params) {
  return request({ url: '/asset/merge-order/page', method: 'get', params })
}

export function getMergeOrderDetail(id) {
  return request({ url: `/asset/merge-order/${id}`, method: 'get' })
}

export function deleteMergeOrder(id) {
  return request({ url: `/asset/merge-order/${id}`, method: 'delete' })
}
