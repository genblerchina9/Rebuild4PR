import request from '@/utils/request'

// 分页查询合同列表
export function getContractPage(params) {
  return request({
    url: '/merchant/contract/page',
    method: 'get',
    params
  })
}

// 获取合同详情
export function getContractDetail(id) {
  return request({
    url: `/merchant/contract/${id}`,
    method: 'get'
  })
}

// 创建合同
export function createContract(data) {
  return request({
    url: '/merchant/contract/create',
    method: 'post',
    data
  })
}

// 更新合同
export function updateContract(data) {
  return request({
    url: '/merchant/contract/update',
    method: 'put',
    data
  })
}

// 删除合同
export function deleteContract(id) {
  return request({
    url: `/merchant/contract/${id}`,
    method: 'delete'
  })
}

// 更新合同状态
export function updateContractStatus(id, status) {
  return request({
    url: `/merchant/contract/${id}/status/${status}`,
    method: 'put'
  })
}

// 从意向结转创建合同
export function createContractFromIntention(intentionId) {
  return request({
    url: `/merchant/contract/from-intention/${intentionId}`,
    method: 'post'
  })
}
