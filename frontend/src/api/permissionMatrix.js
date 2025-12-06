import request from '@/utils/request'

// 获取支持的资源类型
export function getResourceTypes() {
  return request.get('/permission-matrix/resource-types')
}

// 获取操作类型
export function getOperationTypes(resourceType) {
  return request.get('/permission-matrix/operation-types', {
    params: { resourceType }
  })
}

// 获取用户权限矩阵
export function getUserPermissionMatrix(userId, resourceType) {
  return request.get(`/permission-matrix/user/${userId}`, {
    params: { resourceType }
  })
}

// 获取角色权限矩阵
export function getRolePermissionMatrix(roleId, resourceType) {
  return request.get(`/permission-matrix/role/${roleId}`, {
    params: { resourceType }
  })
}

// 保存权限配置
export function savePermissionConfig(data) {
  return request.post('/permission-matrix/save', data)
}

// 批量保存权限配置
export function batchSavePermissionConfig(data) {
  return request.post('/permission-matrix/batch-save', data)
}

// 获取权限矩阵健康状态
export function getPermissionMatrixHealth() {
  return request.get('/permission-matrix/health')
}

// 验证权限规则
export function validatePermissionRule(ruleData) {
  return request.post('/permission-matrix/validate-rule', ruleData)
}

// 获取权限规则模板
export function getPermissionRuleTemplate(resourceType, scopeType) {
  return request.get('/permission-matrix/rule-template', {
    params: { resourceType, scopeType }
  })
}

// 导出权限配置
export function exportPermissionConfig(params) {
  return request.get('/permission-matrix/export', {
    params,
    responseType: 'blob'
  })
}

// 导入权限配置
export function importPermissionConfig(file) {
  const formData = new FormData()
  formData.append('file', file)
  return request.post('/permission-matrix/import', formData, {
    headers: {
      'Content-Type': 'multipart/form-data'
    }
  })
}