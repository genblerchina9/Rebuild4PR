import request from '@/utils/request'

// 启动流程
export function startProcess(data) {
  return request({
    url: '/workflow/instance/start',
    method: 'post',
    data
  })
}

// 获取我发起的流程分页列表
export function getMyInitiatedPage(params) {
  return request({
    url: '/workflow/instance/my-initiated',
    method: 'get',
    params
  })
}

// 根据ID获取流程实例详情
export function getInstanceById(id) {
  return request({
    url: `/workflow/instance/${id}`,
    method: 'get'
  })
}

// 获取流程进度
export function getProcessProgress(id) {
  return request({
    url: `/workflow/instance/${id}/progress`,
    method: 'get'
  })
}

// 获取审批记录
export function getApprovalRecords(id) {
  return request({
    url: `/workflow/instance/${id}/records`,
    method: 'get'
  })
}

// 根据业务获取审批记录
export function getApprovalRecordsByBusiness(params) {
  return request({
    url: '/workflow/instance/records/business',
    method: 'get',
    params
  })
}

// 撤回流程
export function withdrawProcess(id, reason) {
  return request({
    url: `/workflow/instance/${id}/withdraw`,
    method: 'post',
    params: { reason }
  })
}

// 终止流程
export function terminateProcess(id, reason) {
  return request({
    url: `/workflow/instance/${id}/terminate`,
    method: 'post',
    params: { reason }
  })
}

// 挂起流程
export function suspendProcess(id) {
  return request({
    url: `/workflow/instance/${id}/suspend`,
    method: 'post'
  })
}

// 激活流程
export function activateProcess(id) {
  return request({
    url: `/workflow/instance/${id}/activate`,
    method: 'post'
  })
}

// 统计各状态的流程实例数量
export function countByStatus() {
  return request({
    url: '/workflow/instance/count-by-status',
    method: 'get'
  })
}

// 检查业务是否有进行中的流程
export function checkRunningProcess(params) {
  return request({
    url: '/workflow/instance/check-running',
    method: 'get',
    params
  })
}
