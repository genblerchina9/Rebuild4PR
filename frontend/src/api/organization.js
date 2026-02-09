import request from '@/utils/request'

/**
 * 组织管理API
 */

// 获取组织列表
export function getOrganizationList(params) {
  return request({
    url: '/organization/list',
    method: 'get',
    params
  })
}

// 获取组织树形结构
export function getOrganizationTree() {
  return request({
    url: '/organization/tree',
    method: 'get'
  })
}

// 根据组织ID获取组织详情
export function getOrganizationById(orgId) {
  return request({
    url: `/organization/${orgId}`,
    method: 'get'
  })
}

// 根据父组织ID获取子组织列表
export function getChildrenByParentId(parentId) {
  return request({
    url: `/organization/children/${parentId}`,
    method: 'get'
  })
}

// 新增组织
export function createOrganization(data) {
  return request({
    url: '/organization/create',
    method: 'post',
    data
  })
}

// 修改组织
export function updateOrganization(data) {
  return request({
    url: '/organization/update',
    method: 'put',
    data
  })
}

// 删除组织
export function deleteOrganization(orgId) {
  return request({
    url: `/organization/${orgId}`,
    method: 'delete'
  })
}

// 批量删除组织
export function deleteOrganizations(orgIds) {
  return request({
    url: '/organization/batch',
    method: 'delete',
    data: orgIds
  })
}

// 更新组织状态
export function updateOrganizationStatus(orgId, status) {
  return request({
    url: `/organization/${orgId}/status/${status}`,
    method: 'put'
  })
}

// 检查组织编码唯一性
export function checkOrgCodeUnique(orgCode, orgId) {
  return request({
    url: '/organization/check-code',
    method: 'get',
    params: { orgCode, orgId }
  })
}

// 检查组织名称唯一性
export function checkOrgNameUnique(orgName, parentId, orgId) {
  return request({
    url: '/organization/check-name',
    method: 'get',
    params: { orgName, parentId, orgId }
  })
}

// 根据组织层级查询组织
export function getOrgsByLevel(orgLevel) {
  return request({
    url: `/organization/by-level/${orgLevel}`,
    method: 'get'
  })
}

// 获取可选组织列表（总部 + 门店/项目，即 level 1 和 level 2）
export async function getOrgsForSelect() {
  const response = await getOrganizationList({ status: 1 })
  if (response.code === 200) {
    const orgs = (response.data || []).filter(org => org.orgLevel === 1 || org.orgLevel === 2)
    return { code: 200, data: orgs }
  }
  return response
}

// 移动组织
export function moveOrganization(orgId, newParentId) {
  return request({
    url: `/organization/${orgId}/move/${newParentId}`,
    method: 'put'
  })
}

// 获取组织层级统计
export function getOrganizationStatistics() {
  return request({
    url: '/organization/statistics',
    method: 'get'
  })
}
