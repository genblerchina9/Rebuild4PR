import request from '@/utils/request'

export function createSplitOrder(data) {
  return request({ url: '/asset/split-order/create', method: 'post', data })
}

export function updateSplitOrder(data) {
  return request({ url: '/asset/split-order/update', method: 'put', data })
}

export function submitSplitOrder(id) {
  return request({ url: `/asset/split-order/${id}/submit`, method: 'post' })
}

export function approveSplitOrder(id, comment) {
  return request({ url: `/asset/split-order/${id}/approve`, method: 'post', params: { comment } })
}

export function rejectSplitOrder(id, comment) {
  return request({ url: `/asset/split-order/${id}/reject`, method: 'post', params: { comment } })
}

export function cancelSplitOrder(id) {
  return request({ url: `/asset/split-order/${id}/cancel`, method: 'post' })
}

export function getSplitOrderPage(params) {
  return request({ url: '/asset/split-order/page', method: 'get', params })
}

export function getSplitOrderDetail(id) {
  return request({ url: `/asset/split-order/${id}`, method: 'get' })
}

export function deleteSplitOrder(id) {
  return request({ url: `/asset/split-order/${id}`, method: 'delete' })
}
