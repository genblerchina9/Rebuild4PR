import request from '@/utils/request'

/**
 * 收费主体管理API
 */

// 按组织ID查询收费主体列表
export function getSignCompanyList(orgId) {
  return request({
    url: '/sign-company/list',
    method: 'get',
    params: { orgId }
  })
}

// 查询当前用户可用的收费主体
export function getAvailableSignCompanies() {
  return request({
    url: '/sign-company/available',
    method: 'get'
  })
}

// 收费主体详情
export function getSignCompanyById(id) {
  return request({
    url: `/sign-company/${id}`,
    method: 'get'
  })
}

// 创建收费主体
export function createSignCompany(data) {
  return request({
    url: '/sign-company/create',
    method: 'post',
    data
  })
}

// 更新收费主体
export function updateSignCompany(data) {
  return request({
    url: '/sign-company/update',
    method: 'put',
    data
  })
}

// 删除收费主体
export function deleteSignCompany(id) {
  return request({
    url: `/sign-company/${id}`,
    method: 'delete'
  })
}
