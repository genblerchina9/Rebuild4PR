import request from '@/utils/request'

/**
 * 用户管理API
 */
export const userApi = {
  // 获取用户列表
  getUserList: (params) => {
    return request({
      url: '/api/user/list',
      method: 'get',
      params
    })
  },

  // 获取用户详情
  getUserDetail: (id) => {
    return request({
      url: `/api/user/${id}`,
      method: 'get'
    })
  },

  // 创建用户
  createUser: (data) => {
    return request({
      url: '/api/user/add',
      method: 'post',
      data
    })
  },

  // 更新用户
  updateUser: (data) => {
    return request({
      url: '/api/user/edit',
      method: 'put',
      data
    })
  },

  // 删除用户
  deleteUser: (id) => {
    return request({
      url: `/api/user/remove/${id}`,
      method: 'delete'
    })
  },

  // 批量删除用户
  batchDeleteUsers: (ids) => {
    return request({
      url: '/api/user/remove',
      method: 'delete',
      data: ids
    })
  },

  // 更新用户状态
  updateUserStatus: (id, status) => {
    return request({
      url: `/api/user/${id}/status/${status}`,
      method: 'put'
    })
  },

  // 重置用户密码
  resetPassword: (data) => {
    return request({
      url: '/api/user/reset-password',
      method: 'put',
      data
    })
  },

  // 检查用户名唯一性
  checkUsernameUnique: (username, excludeId) => {
    return request({
      url: '/api/user/check-username',
      method: 'get',
      params: {
        username,
        excludeId
      }
    })
  },

  // 分配用户角色
  assignRoles: (id, roleIds) => {
    return request({
      url: `/api/user/${id}/roles`,
      method: 'post',
      data: roleIds
    })
  },

  // 获取用户角色
  getUserRoles: (id) => {
    return request({
      url: `/api/user/${id}/roles`,
      method: 'get'
    })
  },

  // 获取用户统计信息
  getUserStatistics: () => {
    return request({
      url: '/api/user/statistics',
      method: 'get'
    })
  },

  // 获取部门用户列表
  getDeptUsers: (deptId) => {
    return request({
      url: `/api/user/dept/${deptId}`,
      method: 'get'
    })
  },

  // 批量更新用户状态
  batchUpdateStatus: (userIds, status) => {
    return request({
      url: '/api/user/batch-status',
      method: 'put',
      data: {
        userIds,
        status
      }
    })
  },

  // 检查密码强度
  checkPasswordStrength: (password) => {
    return request({
      url: '/api/user/check-password-strength',
      method: 'post',
      params: {
        password
      }
    })
  },

  // 导出用户
  exportUsers: (params) => {
    return request({
      url: '/api/user/export',
      method: 'post',
      data: params,
      responseType: 'blob'
    })
  },

  // 导入用户
  importUsers: (formData) => {
    return request({
      url: '/api/user/import',
      method: 'post',
      data: formData,
      headers: {
        'Content-Type': 'multipart/form-data'
      }
    })
  },

  // 下载导入模板
  downloadTemplate: () => {
    return request({
      url: '/api/user/template',
      method: 'get',
      responseType: 'blob'
    })
  },

  // 确认导入
  confirmImport: (data) => {
    return request({
      url: '/api/user/confirm-import',
      method: 'post',
      data
    })
  },

  // 导出用户（新的导出接口）
  exportUsersWithOptions: (params) => {
    return request({
      url: '/api/user/export-with-options',
      method: 'post',
      data: params
    })
  },

  // 下载已导出的文件
  downloadExportedFile: (fileUrl) => {
    return request({
      url: fileUrl,
      method: 'get',
      responseType: 'blob'
    })
  },

  // 获取导出进度
  getExportProgress: (taskId) => {
    return request({
      url: `/api/user/export-progress/${taskId}`,
      method: 'get'
    })
  },

  // 取消导出任务
  cancelExport: (taskId) => {
    return request({
      url: `/api/user/cancel-export/${taskId}`,
      method: 'delete'
    })
  }
}

export default userApi