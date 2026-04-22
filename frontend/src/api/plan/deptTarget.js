import request from '@/utils/request'

export function getTargetsByAnnualPlan(annualPlanId) {
  return request({ url: `/plan/dept-target/list/${annualPlanId}`, method: 'get' })
}

export function getTargetsByDepartment(annualPlanId, department) {
  return request({ url: `/plan/dept-target/list/${annualPlanId}/${department}`, method: 'get' })
}

export function batchSaveTargets(data) {
  return request({ url: '/plan/dept-target/batch-save', method: 'post', data })
}

export function updateDeptTarget(data) {
  return request({ url: '/plan/dept-target/update', method: 'put', data })
}

export function decomposeToQuarterly(annualPlanId) {
  return request({ url: '/plan/dept-target/decompose', method: 'post', params: { annualPlanId } })
}

export function getKpiTrend(deptTargetId) {
  return request({ url: `/plan/dept-target/${deptTargetId}/kpi-trend`, method: 'get' })
}

export function initializeTargets(annualPlanId) {
  return request({ url: `/plan/dept-target/initialize/${annualPlanId}`, method: 'post' })
}
