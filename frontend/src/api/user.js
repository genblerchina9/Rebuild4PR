import request from '@/utils/request'

// 获取用户列表
export function getUserList(params) {
  return request({
    url: '/api/user/list',
    method: 'get',
    params
  })
}

// 根据ID获取用户详细信息
export function getUserInfo(userId) {
  return request({
    url: `/user/${userId}`,
    method: 'get'
  })
}

// 创建用户
export function createUser(data) {
  return request({
    url: '/api/user',
    method: 'post',
    data
  })
}

// 更新用户
export function updateUser(data) {
  return request({
    url: '/api/user',
    method: 'put',
    data
  })
}

// 删除用户
export function deleteUser(userId) {
  return request({
    url: `/user/remove/${userId}`,
    method: 'delete'
  })
}

// 批量删除用户
export function deleteUsers(userIds) {
  return request({
    url: `/user/${userIds}`,
    method: 'delete'
  })
}

// 重置用户密码
export function resetUserPassword(data) {
  return request({
    url: '/api/user/reset-password',
    method: 'put',
    data
  })
}

// 修改用户状态
export function changeUserStatus(userId, status) {
  return request({
    url: `/user/${userId}/status`,
    method: 'put',
    params: { status }
  })
}

// 获取当前用户信息
export function getUserProfile() {
  return request({
    url: '/api/user/profile',
    method: 'get'
  })
}

// 检查用户名是否唯一
export function checkUsernameUnique(username, userId) {
  return request({
    url: '/api/user/check-username',
    method: 'get',
    params: { username, userId }
  })
}

// 分配用户角色
export function assignUserRoles(userId, roleIds) {
  return request({
    url: `/user/${userId}/roles`,
    method: 'put',
    data: { roleIds }
  })
}

// 获取用户角色
export function getUserRoles(userId) {
  return request({
    url: `/user/${userId}/roles`,
    method: 'get'
  })
}

// 根据部门ID获取用户列表
export function getUsersByDeptId(deptId) {
  return request({
    url: '/api/user/dept/' + deptId,
    method: 'get'
  })
}

// 导出用户数据
export function exportUsers(params) {
  return request({
    url: '/api/user/export',
    method: 'get',
    params,
    responseType: 'blob'
  })
}

// 导入用户数据
export function importUsers(data) {
  return request({
    url: '/api/user/import',
    method: 'post',
    data,
    headers: {
      'Content-Type': 'multipart/form-data'
    }
  })
}

// 下载用户导入模板
export function downloadUserTemplate() {
  return request({
    url: '/api/user/template',
    method: 'get',
    responseType: 'blob'
  })
}