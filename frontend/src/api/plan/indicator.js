import request from '@/utils/request'

export function getIndicatorList(params) {
  return request({ url: '/plan/indicator/list', method: 'get', params })
}

export function getIndicatorById(id) {
  return request({ url: `/plan/indicator/${id}`, method: 'get' })
}

export function createIndicator(data) {
  return request({ url: '/plan/indicator/create', method: 'post', data })
}

export function updateIndicator(data) {
  return request({ url: '/plan/indicator/update', method: 'put', data })
}

export function deleteIndicator(id) {
  return request({ url: `/plan/indicator/${id}`, method: 'delete' })
}

export function getDeptCategories() {
  return request({ url: '/plan/indicator/dept-categories', method: 'get' })
}
