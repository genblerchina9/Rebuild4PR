import request from '../utils/request'

export function getOverview() {
  return request.get('/dashboard/overview')
}

export function getTodos(params) {
  return request.get('/dashboard/todos', params)
}
