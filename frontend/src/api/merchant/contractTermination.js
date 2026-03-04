import request from '@/utils/request'

// 分页查询退场列表
export function getTerminationPage(params) {
  return request({
    url: '/contract/termination/page',
    method: 'get',
    params
  })
}

// 退场详情
export function getTerminationDetail(id) {
  return request({
    url: `/contract/termination/${id}`,
    method: 'get'
  })
}

// 创建退场申请
export function createTermination(data) {
  return request({
    url: '/contract/termination',
    method: 'post',
    data
  })
}

// 编辑退场申请
export function updateTermination(id, data) {
  return request({
    url: `/contract/termination/${id}`,
    method: 'put',
    data
  })
}

// 删除退场申请
export function deleteTermination(id) {
  return request({
    url: `/contract/termination/${id}`,
    method: 'delete'
  })
}

// 提交退场审批
export function submitTermination(id) {
  return request({
    url: `/contract/termination/${id}/submit`,
    method: 'post'
  })
}

// 获取费用结算明细
export function getSettlement(id) {
  return request({
    url: `/contract/termination/${id}/settlement`,
    method: 'get'
  })
}

// 退场统计
export function getTerminationStatistics() {
  return request({
    url: '/contract/termination/statistics',
    method: 'get'
  })
}

// 按合同查退场记录
export function getTerminationByContract(contractId) {
  return request({
    url: `/contract/termination/by-contract/${contractId}`,
    method: 'get'
  })
}
