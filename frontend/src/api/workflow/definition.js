import request from '@/utils/request'

// 获取流程定义分页列表
export function getDefinitionPage(params) {
  return request({
    url: '/workflow/definition/page',
    method: 'get',
    params
  })
}

// 获取所有启用的流程定义列表
export function getActiveDefinitions() {
  return request({
    url: '/workflow/definition/list',
    method: 'get'
  })
}

// 根据ID获取流程定义详情
export function getDefinitionById(id) {
  return request({
    url: `/workflow/definition/${id}`,
    method: 'get'
  })
}

// 根据业务类型获取流程定义列表
export function getDefinitionsByBusinessType(businessType) {
  return request({
    url: `/workflow/definition/business-type/${businessType}`,
    method: 'get'
  })
}

// 创建流程定义
export function createDefinition(data) {
  return request({
    url: '/workflow/definition/create',
    method: 'post',
    data
  })
}

// 更新流程定义
export function updateDefinition(data) {
  return request({
    url: '/workflow/definition/update',
    method: 'put',
    data
  })
}

// 删除流程定义
export function deleteDefinition(id) {
  return request({
    url: `/workflow/definition/${id}`,
    method: 'delete'
  })
}

// 部署流程定义
export function deployDefinition(id) {
  return request({
    url: `/workflow/definition/${id}/deploy`,
    method: 'post'
  })
}

// 取消发布流程定义
export function undeployDefinition(id) {
  return request({
    url: `/workflow/definition/${id}/undeploy`,
    method: 'post'
  })
}

// 更新流程定义状态
export function updateDefinitionStatus(id, status) {
  return request({
    url: `/workflow/definition/${id}/status/${status}`,
    method: 'put'
  })
}

// 检查流程标识是否存在
export function checkProcessKeyExists(params) {
  return request({
    url: '/workflow/definition/check-key',
    method: 'get',
    params
  })
}

// 更新流程图数据
export function updateGraphData(data) {
  return request({
    url: '/workflow/definition/graph',
    method: 'put',
    data
  })
}

// 获取流程通知配置
export function getProcessNotificationConfig(processDefinitionId) {
  return request({
    url: `/workflow/notification-config/${processDefinitionId}`,
    method: 'get'
  })
}

// 保存流程通知配置
export function saveProcessNotificationConfig(data) {
  return request({
    url: '/workflow/notification-config/save',
    method: 'post',
    data
  })
}
