import request from '../utils/request'

export function getMyTodo(params) {
  return request.get('/mobile/wo/my-todo', params)
}

export function getMyCreated(params) {
  return request.get('/mobile/wo/my-created', params)
}

export function getPool(params) {
  return request.get('/mobile/wo/pool', params)
}

export function getDetail(id) {
  return request.get('/mobile/wo/' + id)
}

export function createOrder(data) {
  return request.post('/mobile/wo/create', data)
}

export function acceptOrder(id) {
  return request.post('/mobile/wo/' + id + '/accept')
}

export function processOrder(id, data) {
  return request.post('/mobile/wo/' + id + '/process', data)
}

export function completeOrder(id) {
  return request.post('/mobile/wo/' + id + '/complete')
}

export function claimOrder(id) {
  return request.post('/mobile/wo/' + id + '/claim')
}
