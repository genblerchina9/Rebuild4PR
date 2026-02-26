import request from '@/utils/request'

/**
 * 签约公司管理API
 */

// 按组织ID查询签约公司列表
export function getSignCompanyList(orgId) {
  return request({
    url: '/sign-company/list',
    method: 'get',
    params: { orgId }
  })
}

// 查询当前用户可用的签约公司
export function getAvailableSignCompanies() {
  return request({
    url: '/sign-company/available',
    method: 'get'
  })
}

// 签约公司详情
export function getSignCompanyById(id) {
  return request({
    url: `/sign-company/${id}`,
    method: 'get'
  })
}

// 创建签约公司
export function createSignCompany(data) {
  return request({
    url: '/sign-company/create',
    method: 'post',
    data
  })
}

// 更新签约公司
export function updateSignCompany(data) {
  return request({
    url: '/sign-company/update',
    method: 'put',
    data
  })
}

// 删除签约公司
export function deleteSignCompany(id) {
  return request({
    url: `/sign-company/${id}`,
    method: 'delete'
  })
}
