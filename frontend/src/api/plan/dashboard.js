import request from '@/utils/request'

export function getDashboardOverview() {
  return request({ url: '/plan/dashboard/overview', method: 'get' })
}

export function getDashboardByDepartment(department) {
  return request({ url: `/plan/dashboard/department/${department}`, method: 'get' })
}

export function getDashboardAlerts() {
  return request({ url: '/plan/dashboard/alerts', method: 'get' })
}
