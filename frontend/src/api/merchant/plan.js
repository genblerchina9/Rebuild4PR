import request from '@/utils/request'

// 获取招商计划分页列表
export function getPlanPage(params) {
  return request({
    url: '/merchant/plan/page',
    method: 'get',
    params
  })
}

// 获取招商计划列表
export function getPlanList(params) {
  return request({
    url: '/merchant/plan/list',
    method: 'get',
    params
  })
}

// 根据ID获取招商计划详情
export function getPlanById(id) {
  return request({
    url: `/merchant/plan/${id}`,
    method: 'get'
  })
}

// 创建招商计划
export function createPlan(data) {
  return request({
    url: '/merchant/plan/create',
    method: 'post',
    data
  })
}

// 更新招商计划
export function updatePlan(data) {
  return request({
    url: '/merchant/plan/update',
    method: 'put',
    data
  })
}

// 删除招商计划
export function deletePlan(id) {
  return request({
    url: `/merchant/plan/${id}`,
    method: 'delete'
  })
}

// 批量删除招商计划
export function deletePlans(ids) {
  return request({
    url: '/merchant/plan/batch',
    method: 'delete',
    data: ids
  })
}

// 更新招商计划状态
export function updatePlanStatus(id, status) {
  return request({
    url: `/merchant/plan/${id}/status/${status}`,
    method: 'put'
  })
}

// 提交审批
export function submitForApproval(id) {
  return request({
    url: `/merchant/plan/${id}/submit`,
    method: 'put'
  })
}

// 审批计划
export function approvePlan(id, data) {
  return request({
    url: `/merchant/plan/${id}/approve`,
    method: 'put',
    data
  })
}

// 根据计划类型获取计划列表
export function getPlansByType(planType) {
  return request({
    url: `/merchant/plan/type/${planType}`,
    method: 'get'
  })
}

// 根据审批状态获取计划列表
export function getPlansByApprovalStatus(approvalStatus) {
  return request({
    url: `/merchant/plan/approval-status/${approvalStatus}`,
    method: 'get'
  })
}

// 获取计划统计信息
export function getPlanStatistics() {
  return request({
    url: '/merchant/plan/statistics',
    method: 'get'
  })
}
