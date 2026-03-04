import request from '@/utils/request'

// 获取我的待办任务分页列表
export function getTodoPage(params) {
  return request({
    url: '/workflow/task/todo',
    method: 'get',
    params
  })
}

// 获取我的已办任务分页列表
export function getDonePage(params) {
  return request({
    url: '/workflow/task/done',
    method: 'get',
    params
  })
}

// 根据ID获取任务详情
export function getTaskById(id) {
  return request({
    url: `/workflow/task/${id}`,
    method: 'get'
  })
}

// 签收任务
export function claimTask(id) {
  return request({
    url: `/workflow/task/${id}/claim`,
    method: 'post'
  })
}

// 完成任务
export function completeTask(id, data) {
  return request({
    url: `/workflow/task/${id}/complete`,
    method: 'post',
    data
  })
}

// 转办任务
export function transferTask(id, data) {
  return request({
    url: `/workflow/task/${id}/transfer`,
    method: 'post',
    data
  })
}

// 委托任务
export function delegateTask(id, data) {
  return request({
    url: `/workflow/task/${id}/delegate`,
    method: 'post',
    data
  })
}

// 退回任务到发起人
export function returnTask(id, comment) {
  return request({
    url: `/workflow/task/${id}/return`,
    method: 'post',
    params: { comment }
  })
}

// 获取流程实例的任务列表
export function getTasksByProcessInstanceId(processInstanceId) {
  return request({
    url: `/workflow/task/process/${processInstanceId}`,
    method: 'get'
  })
}

// 查询当前用户在指定业务上的待办任务ID
export function getMyTodoByBusiness(params) {
  return request({
    url: '/workflow/task/todo/by-business',
    method: 'get',
    params
  })
}

// 统计我的待办任务数量
export function countTodo() {
  return request({
    url: '/workflow/task/todo/count',
    method: 'get'
  })
}

// 按业务类型统计待办任务数量
export function countTodoByBusinessType() {
  return request({
    url: '/workflow/task/todo/count-by-type',
    method: 'get'
  })
}
