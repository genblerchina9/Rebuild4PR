import request from '@/utils/request'

export function getQuarterlyByAnnualPlan(annualPlanId) {
  return request({ url: `/plan/quarterly/list/${annualPlanId}`, method: 'get' })
}

export function getQuarterlyById(id) {
  return request({ url: `/plan/quarterly/${id}`, method: 'get' })
}

export function updateQuarterly(data) {
  return request({ url: '/plan/quarterly/update', method: 'put', data })
}

export function activateQuarterly(id) {
  return request({ url: `/plan/quarterly/${id}/activate`, method: 'put' })
}

export function completeQuarterly(id) {
  return request({ url: `/plan/quarterly/${id}/complete`, method: 'put' })
}
