import request from '@/utils/request'

/**
 * 角色管理API
 */
export const roleApi = {
  // 获取角色列表
  getRoleList: (params) => {
    return request({
      url: '/api/role/list',
      method: 'get',
      params
    })
  },

  // 获取角色详情
  getRoleDetail: (id) => {
    return request({
      url: `/api/role/${id}`,
      method: 'get'
    })
  },

  // 创建角色
  createRole: (data) => {
    return request({
      url: '/api/role/create',
      method: 'post',
      data
    })
  },

  // 更新角色
  updateRole: (data) => {
    return request({
      url: '/api/role/update',
      method: 'put',
      data
    })
  },

  // 删除角色
  deleteRole: (id) => {
    return request({
      url: `/api/role/remove/${id}`,
      method: 'delete'
    })
  },

  // 批量删除角色
  batchDeleteRoles: (ids) => {
    return request({
      url: '/api/role/remove',
      method: 'delete',
      data: ids
    })
  },

  // 获取角色权限
  getRolePermissions: (roleId) => {
    return request({
      url: `/api/role/${roleId}/permissions`,
      method: 'get'
    })
  },

  // 获取角色权限树
  getRolePermissionsTree: () => {
    return request({
      url: '/api/role/permissions/tree',
      method: 'get'
    })
  },

  // 分配角色权限
  assignRolePermissions: (roleId, menuIds) => {
    return request({
      url: `/api/role/${roleId}/permissions`,
      method: 'post',
      data: { menuIds }
    })
  },

  // 检查角色名称唯一性
  checkRoleNameUnique: (roleName, excludeId) => {
    return request({
      url: '/api/role/check-name',
      method: 'get',
      params: {
        roleName,
        excludeId
      }
    })
  },

  // 更新角色状态
  updateRoleStatus: (id, status) => {
    return request({
      url: `/api/role/${id}/status/${status}`,
      method: 'put'
    })
  },

  // 获取用户角色
  getUserRoles: (userId) => {
    return request({
      url: `/api/user/${userId}/roles`,
      method: 'get'
    })
  },

  // 分配用户角色
  assignUserRoles: (userId, roleIds) => {
    return request({
      url: `/api/user/${userId}/roles`,
      method: 'post',
      data: roleIds
    })
  },

  // 导出角色
  exportRoles: (params) => {
    return request({
      url: '/api/role/export',
      method: 'post',
      data: params,
      responseType: 'blob'
    })
  },

  // 获取角色数据权限
  getRoleDataScope: (roleId) => {
    return request({
      url: `/api/role/${roleId}/data-scope`,
      method: 'get'
    })
  },

  // 分配角色数据权限
  assignRoleDataScope: (data) => {
    return request({
      url: '/api/role/data-scope',
      method: 'post',
      data
    })
  }
}

export default roleApi