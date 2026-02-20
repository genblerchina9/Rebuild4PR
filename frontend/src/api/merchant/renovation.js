import request from '@/utils/request'

export function getRenovationPage(params) {
  return request({ url: '/api/operation/renovation/page', method: 'get', params })
}
export function getRenovationById(id) {
  return request({ url: `/api/operation/renovation/${id}`, method: 'get' })
}
export function createRenovation(data) {
  return request({ url: '/api/operation/renovation/create', method: 'post', data })
}
export function updateRenovation(data) {
  return request({ url: '/api/operation/renovation/update', method: 'put', data })
}
export function permitRenovation(id) {
  return request({ url: `/api/operation/renovation/${id}/permit`, method: 'put' })
}
export function startRenovation(id) {
  return request({ url: `/api/operation/renovation/${id}/start`, method: 'put' })
}
export function completeRenovation(id) {
  return request({ url: `/api/operation/renovation/${id}/complete`, method: 'put' })
}
export function acceptRenovation(id, data) {
  return request({ url: `/api/operation/renovation/${id}/accept`, method: 'put', data })
}
export function deleteRenovation(id) {
  return request({ url: `/api/operation/renovation/${id}`, method: 'delete' })
}
export function getRenovationStatistics() {
  return request({ url: '/api/operation/renovation/statistics', method: 'get' })
}
