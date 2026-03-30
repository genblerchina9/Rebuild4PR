import request from '@/utils/request'

/** 待办任务分页 */
export function getTodoTasks(params) {
  return request.get('/workflow/task/todo', params)
}

/** 已办任务分页 */
export function getDoneTasks(params) {
  return request.get('/workflow/task/done', params)
}

/** 任务详情 */
export function getTaskDetail(id) {
  return request.get('/workflow/task/' + id)
}

/** 完成任务(审批通过/驳回) */
export function completeTask(id, data) {
  return request.post('/workflow/task/' + id + '/complete', data)
}

/** 签收任务 */
export function claimTask(id) {
  return request.post('/workflow/task/' + id + '/claim')
}

/** 各类型待办数量 */
export function getTodoCountByType() {
  return request.get('/workflow/task/todo/count-by-type')
}

/** 通过业务类型和业务ID获取待办任务ID */
export function getTodoTaskIdByBusiness(businessType, businessId) {
  return request.get('/workflow/task/todo/by-business', {
    businessType: businessType,
    businessId: businessId
  })
}
