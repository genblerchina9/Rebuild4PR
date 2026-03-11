import request from '@/utils/request'

// ===== 工单管理 =====

// 获取生效合同的铺位列表（用于关联铺位选择）
export function getActiveShops(keyword) {
  return request({ url: '/wo/shops/active', method: 'get', params: { keyword } })
}

export function getWorkOrderPage(params) {
  return request({ url: '/wo/page', method: 'get', params })
}

export function getWorkOrderDetail(id) {
  return request({ url: `/wo/${id}`, method: 'get' })
}

export function getWorkOrderStatistics() {
  return request({ url: '/wo/statistics', method: 'get' })
}

export function getHandlers(deptId) {
  return request({ url: '/wo/handlers', method: 'get', params: { deptId } })
}

export function createWorkOrder(data) {
  return request({ url: '/wo/create', method: 'post', data })
}

export function updateWorkOrder(id, data) {
  return request({ url: `/wo/update/${id}`, method: 'put', data })
}

export function deleteWorkOrder(id) {
  return request({ url: `/wo/${id}`, method: 'delete' })
}

// ===== 派单 =====

export function assignOrder(id, data) {
  return request({ url: `/wo/${id}/assign`, method: 'post', data })
}

export function autoAssignOrder(id) {
  return request({ url: `/wo/${id}/auto-assign`, method: 'post' })
}

export function putToPool(id) {
  return request({ url: `/wo/${id}/pool`, method: 'post' })
}

// ===== 处理 =====

export function acceptOrder(id) {
  return request({ url: `/wo/${id}/accept`, method: 'post' })
}

export function addProcessLog(id, data) {
  return request({ url: `/wo/${id}/process`, method: 'post', data })
}

export function completeOrder(id, data) {
  return request({ url: `/wo/${id}/complete`, method: 'post', data })
}

// ===== 验收/关闭 =====

export function verifyOrder(id, data) {
  return request({ url: `/wo/${id}/verify`, method: 'post', data })
}

export function closeOrder(id) {
  return request({ url: `/wo/${id}/close`, method: 'post' })
}

export function forceCloseOrder(id, remark) {
  return request({ url: `/wo/${id}/force-close`, method: 'post', data: { remark } })
}

// ===== 其他操作 =====

export function transferOrder(id, data) {
  return request({ url: `/wo/${id}/transfer`, method: 'post', data })
}

export function suspendOrder(id, remark) {
  return request({ url: `/wo/${id}/suspend`, method: 'post', data: { remark } })
}

export function resumeOrder(id) {
  return request({ url: `/wo/${id}/resume`, method: 'post' })
}

export function urgeOrder(id) {
  return request({ url: `/wo/${id}/urge`, method: 'post' })
}

export function claimOrder(id) {
  return request({ url: `/wo/${id}/claim`, method: 'post' })
}

export function submitApproval(id) {
  return request({ url: `/wo/${id}/submit-approval`, method: 'post' })
}
