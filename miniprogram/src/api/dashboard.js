import request from '../utils/request'

export function getOverview(params) {
  return request.get('/dashboard/overview', params)
}

export function getTodos(params) {
  return request.get('/dashboard/todos', params)
}
