import request from '@/utils/request'

export function getPlanTaskPage(params) {
  return request({ url: '/plan/task/page', method: 'get', params })
}

export function getPlanTaskById(id) {
  return request({ url: `/plan/task/${id}`, method: 'get' })
}

export function createPlanTask(data) {
  return request({ url: '/plan/task/create', method: 'post', data })
}

export function updatePlanTask(data) {
  return request({ url: '/plan/task/update', method: 'put', data })
}

export function deletePlanTask(id) {
  return request({ url: `/plan/task/${id}`, method: 'delete' })
}

export function startPlanTask(id) {
  return request({ url: `/plan/task/${id}/start`, method: 'put' })
}

export function updatePlanTaskProgress(id, params) {
  return request({ url: `/plan/task/${id}/progress`, method: 'put', params })
}

export function completePlanTask(id, params) {
  return request({ url: `/plan/task/${id}/complete`, method: 'put', params })
}

export function cancelPlanTask(id) {
  return request({ url: `/plan/task/${id}/cancel`, method: 'put' })
}

export function getMyPlanTasks() {
  return request({ url: '/plan/task/my-tasks', method: 'get' })
}

export function getPlanTaskStatistics(annualPlanId) {
  return request({ url: '/plan/task/statistics', method: 'get', params: { annualPlanId } })
}
