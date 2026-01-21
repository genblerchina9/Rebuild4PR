import request from '@/utils/request'

// 获取招商任务分页列表
export function getTaskPage(params) {
  return request({
    url: '/merchant/task/page',
    method: 'get',
    params
  })
}

// 获取招商任务列表
export function getTaskList(params) {
  return request({
    url: '/merchant/task/list',
    method: 'get',
    params
  })
}

// 根据ID获取招商任务详情
export function getTaskById(id) {
  return request({
    url: `/merchant/task/${id}`,
    method: 'get'
  })
}

// 创建招商任务
export function createTask(data) {
  return request({
    url: '/merchant/task/create',
    method: 'post',
    data
  })
}

// 更新招商任务
export function updateTask(data) {
  return request({
    url: '/merchant/task/update',
    method: 'put',
    data
  })
}

// 删除招商任务
export function deleteTask(id) {
  return request({
    url: `/merchant/task/${id}`,
    method: 'delete'
  })
}

// 批量删除招商任务
export function deleteTasks(ids) {
  return request({
    url: '/merchant/task/batch',
    method: 'delete',
    data: ids
  })
}

// 更新招商任务状态
export function updateTaskStatus(id, taskStatus) {
  return request({
    url: `/merchant/task/${id}/status/${taskStatus}`,
    method: 'put'
  })
}

// 更新任务进度
export function updateTaskProgress(id, progress) {
  return request({
    url: `/merchant/task/${id}/progress`,
    method: 'put',
    params: { progress }
  })
}

// 完成任务
export function completeTask(id, data) {
  return request({
    url: `/merchant/task/${id}/complete`,
    method: 'put',
    data
  })
}

// 根据计划ID获取任务列表
export function getTasksByPlan(planId) {
  return request({
    url: `/merchant/task/plan/${planId}`,
    method: 'get'
  })
}

// 根据任务类型获取任务列表
export function getTasksByType(taskType) {
  return request({
    url: `/merchant/task/type/${taskType}`,
    method: 'get'
  })
}

// 根据任务状态获取任务列表
export function getTasksByStatus(taskStatus) {
  return request({
    url: `/merchant/task/status/${taskStatus}`,
    method: 'get'
  })
}

// 获取我的任务列表
export function getMyTasks() {
  return request({
    url: '/merchant/task/my',
    method: 'get'
  })
}

// 获取逾期任务列表
export function getOverdueTasks() {
  return request({
    url: '/merchant/task/overdue',
    method: 'get'
  })
}

// 获取任务统计信息
export function getTaskStatistics() {
  return request({
    url: '/merchant/task/statistics',
    method: 'get'
  })
}
