import request from '@/utils/request'

/**
 * 部门管理API
 */

// 获取部门列表
export function getDeptList() {
  return request({
    url: '/dept/list',
    method: 'get'
  })
}

// 获取部门树形结构
export function getDeptTree(orgId) {
  return request({
    url: '/dept/tree',
    method: 'get',
    params: orgId ? { orgId } : {}
  })
}

// 根据部门ID获取部门详情
export function getDeptById(deptId) {
  return request({
    url: `/dept/${deptId}`,
    method: 'get'
  })
}

// 根据父部门ID获取子部门列表
export function getChildrenByParentId(parentId) {
  return request({
    url: `/dept/children/${parentId}`,
    method: 'get'
  })
}

// 新增部门
export function createDept(data) {
  return request({
    url: '/dept/create',
    method: 'post',
    data
  })
}

// 修改部门
export function updateDept(data) {
  return request({
    url: '/dept/update',
    method: 'put',
    data
  })
}

// 删除部门
export function deleteDept(deptId) {
  return request({
    url: `/dept/${deptId}`,
    method: 'delete'
  })
}

// 批量删除部门
export function deleteDepts(deptIds) {
  return request({
    url: '/dept/batch',
    method: 'delete',
    data: deptIds
  })
}

// 更新部门状态
export function updateDeptStatus(deptId, status) {
  return request({
    url: `/dept/${deptId}/status/${status}`,
    method: 'put'
  })
}

// 检查部门名称唯一性
export function checkDeptNameUnique(deptName, parentId, deptId) {
  return request({
    url: '/dept/check-name',
    method: 'get',
    params: { deptName, parentId, deptId }
  })
}

// 检查部门编码唯一性
export function checkDeptCodeUnique(deptCode, deptId) {
  return request({
    url: '/dept/check-code',
    method: 'get',
    params: { deptCode, deptId }
  })
}

// 根据角色ID获取部门列表
export function getDeptsByRoleId(roleId) {
  return request({
    url: `/dept/role/${roleId}`,
    method: 'get'
  })
}

// 根据用户ID获取部门信息
export function getDeptByUserId(userId) {
  return request({
    url: `/dept/user/${userId}`,
    method: 'get'
  })
}

// 获取部门编码级次配置
export function getDeptCodeConfig() {
  return request({
    url: '/dept/code-config',
    method: 'get'
  })
}