import request from '@/utils/request'

export function getPlanAnnualPage(params) {
  return request({ url: '/plan/annual/page', method: 'get', params })
}

export function getPlanAnnualById(id) {
  return request({ url: `/plan/annual/${id}`, method: 'get' })
}

export function createPlanAnnual(data) {
  return request({ url: '/plan/annual/create', method: 'post', data })
}

export function updatePlanAnnual(data) {
  return request({ url: '/plan/annual/update', method: 'put', data })
}

export function deletePlanAnnual(id) {
  return request({ url: `/plan/annual/${id}`, method: 'delete' })
}

export function submitPlanAnnual(id) {
  return request({ url: `/plan/annual/${id}/submit`, method: 'put' })
}

export function approvePlanAnnual(id, params) {
  return request({ url: `/plan/annual/${id}/approve`, method: 'put', params })
}

export function activatePlanAnnual(id) {
  return request({ url: `/plan/annual/${id}/activate`, method: 'put' })
}

export function getActivePlanAnnual() {
  return request({ url: '/plan/annual/active', method: 'get' })
}

export function getPlanAnnualStatistics() {
  return request({ url: '/plan/annual/statistics', method: 'get' })
}

export function getSummarySources(id) {
  return request({ url: `/plan/annual/${id}/summary-sources`, method: 'get' })
}
