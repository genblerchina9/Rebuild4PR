import request from '@/utils/request'

export function captureKpiSnapshot(annualPlanId) {
  return request({ url: '/plan/kpi/capture', method: 'post', params: { annualPlanId } })
}

export function captureSingleKpiSnapshot(deptTargetId) {
  return request({ url: `/plan/kpi/capture/${deptTargetId}`, method: 'post' })
}

export function getKpiTrend(deptTargetId) {
  return request({ url: `/plan/kpi/trend/${deptTargetId}`, method: 'get' })
}

export function getKpiDashboard(annualPlanId) {
  return request({ url: `/plan/kpi/dashboard/${annualPlanId}`, method: 'get' })
}

export function getKpiComparison(params) {
  return request({ url: '/plan/kpi/comparison', method: 'get', params })
}
