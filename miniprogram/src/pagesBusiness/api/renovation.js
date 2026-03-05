import request from '@/utils/request'

// 注意：后端 RenovationController 的 @RequestMapping 包含 /api 前缀
// 加上 context-path: /api，实际路径为 /api/api/operation/renovation
// 小程序 BASE_URL 已包含 /api，所以此处路径需保留 /api 前缀

export function getRenovationPage(params) {
  return request.get('/api/operation/renovation/page', params)
}

export function getRenovationDetail(id) {
  return request.get('/api/operation/renovation/' + id)
}

export function getRenovationStatistics() {
  return request.get('/api/operation/renovation/statistics')
}

export function getRenovationFees(renovationId) {
  return request.get('/api/operation/renovation/' + renovationId + '/fees')
}

export function getRenovationProgress(renovationId) {
  return request.get('/api/operation/renovation/' + renovationId + '/progress')
}
