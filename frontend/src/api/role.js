import request from '@/utils/request'

/**
 * 角色管理API
 */

// 获取角色列表
export function getRoleList(params) {
  return request({
    url: '/role/list',
    method: 'get',
    params
  })
}

// 根据用户ID获取角色
export function getRolesByUserId(userId) {
  return request({
    url: `/role/user/${userId}`,
    method: 'get'
  })
}

// 根据角色ID获取角色详情
export function getRoleById(roleId) {
  return request({
    url: `/role/${roleId}`,
    method: 'get'
  })
}

// 获取角色的权限ID列表
export function getRolePermissions(roleId) {
  return request({
    url: `/role/${roleId}/permissions`,
    method: 'get'
  })
}

// 分配角色权限
export function assignRolePermissions(roleId, data) {
  return request({
    url: `/role/${roleId}/permissions`,
    method: 'post',
    data
  })
}

// 获取权限树（用于权限配置）
export function getPermissionTree() {
  return request({
    url: '/role/permissions/tree',
    method: 'get'
  })
}

// 创建角色
export function createRole(data) {
  return request({
    url: '/role/create',
    method: 'post',
    data
  })
}

// 更新角色
export function updateRole(data) {
  return request({
    url: '/role/update',
    method: 'put',
    data
  })
}

// 删除角色
export function deleteRole(roleId) {
  return request({
    url: `/role/${roleId}`,
    method: 'delete'
  })
}

// 批量删除角色
export function deleteRoles(roleIds) {
  return request({
    url: '/role/batch',
    method: 'delete',
    data: roleIds
  })
}

// 更新角色状态
export function updateRoleStatus(roleId, status) {
  return request({
    url: `/role/${roleId}/status/${status}`,
    method: 'put'
  })
}

// 批量分配角色权限
export function batchAssignPermissions(data) {
  return request({
    url: '/role/batch/permissions',
    method: 'post',
    data
  })
}

// 复制角色权限
export function copyRolePermissions(sourceRoleId, targetRoleId) {
  return request({
    url: `/role/${sourceRoleId}/copy-permissions/${targetRoleId}`,
    method: 'post'
  })
}

// 检查角色名称唯一性
export function checkRoleNameUnique(roleName, roleId) {
  return request({
    url: '/role/check-name',
    method: 'get',
    params: { roleName, roleId }
  })
}

// 检查角色键唯一性
export function checkRoleKeyUnique(roleKey, roleId) {
  return request({
    url: '/role/check-key',
    method: 'get',
    params: { roleKey, roleId }
  })
}