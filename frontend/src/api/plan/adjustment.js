import request from '@/utils/request'

export function getPlanAdjustmentPage(params) {
  return request({ url: '/plan/adjustment/page', method: 'get', params })
}

export function getPlanAdjustmentById(id) {
  return request({ url: `/plan/adjustment/${id}`, method: 'get' })
}

export function createPlanAdjustment(data) {
  return request({ url: '/plan/adjustment/create', method: 'post', data })
}

export function submitPlanAdjustment(id) {
  return request({ url: `/plan/adjustment/${id}/submit`, method: 'put' })
}

export function approvePlanAdjustment(id, params) {
  return request({ url: `/plan/adjustment/${id}/approve`, method: 'put', params })
}

export function deletePlanAdjustment(id) {
  return request({ url: `/plan/adjustment/${id}`, method: 'delete' })
}
