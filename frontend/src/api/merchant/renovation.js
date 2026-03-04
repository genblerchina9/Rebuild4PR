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
export function approveEntry(id, data) {
  return request({ url: `/api/operation/renovation/${id}/approve-entry`, method: 'put', data })
}
export function completeAccept(id, data) {
  return request({ url: `/api/operation/renovation/${id}/complete-accept`, method: 'put', data })
}
export function confirmOpening(id, data) {
  return request({ url: `/api/operation/renovation/${id}/confirm-opening`, method: 'put', data })
}
export function submitBlueprint(id, data) {
  return request({ url: `/api/operation/renovation/${id}/submit-blueprint`, method: 'put', data })
}
export function reviewBlueprint(id, data) {
  return request({ url: `/api/operation/renovation/${id}/review-blueprint`, method: 'put', data })
}
export function deleteRenovation(id) {
  return request({ url: `/api/operation/renovation/${id}`, method: 'delete' })
}
export function getRenovationStatistics() {
  return request({ url: '/api/operation/renovation/statistics', method: 'get' })
}

export function getExistingContractIds() {
  return request({ url: '/api/operation/renovation/existing-contract-ids', method: 'get' })
}

// ===== 装修费用管理 =====

export function getRenovationFees(renovationId) {
  return request({ url: `/api/operation/renovation/${renovationId}/fees`, method: 'get' })
}
export function saveRenovationFees(renovationId, data) {
  return request({ url: `/api/operation/renovation/${renovationId}/fees`, method: 'post', data })
}

// ===== 施工进度管理 =====

export function getRenovationProgress(renovationId) {
  return request({ url: `/api/operation/renovation/${renovationId}/progress`, method: 'get' })
}
export function addRenovationProgress(renovationId, data) {
  return request({ url: `/api/operation/renovation/${renovationId}/progress`, method: 'post', data })
}
export function addRectification(renovationId, data) {
  return request({ url: `/api/operation/renovation/${renovationId}/rectification`, method: 'post', data })
}
