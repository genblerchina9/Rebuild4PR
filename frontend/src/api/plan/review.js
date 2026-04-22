import request from '@/utils/request'

export function getPlanReviewPage(params) {
  return request({ url: '/plan/review/page', method: 'get', params })
}

export function getPlanReviewById(id) {
  return request({ url: `/plan/review/${id}`, method: 'get' })
}

export function createPlanReview(data) {
  return request({ url: '/plan/review/create', method: 'post', data })
}

export function updatePlanReview(data) {
  return request({ url: '/plan/review/update', method: 'put', data })
}

export function publishPlanReview(id) {
  return request({ url: `/plan/review/${id}/publish`, method: 'put' })
}

export function deletePlanReview(id) {
  return request({ url: `/plan/review/${id}`, method: 'delete' })
}
