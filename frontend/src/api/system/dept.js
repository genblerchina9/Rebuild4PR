import request from '@/utils/request'

/**
 * 部门管理API
 */
export const deptApi = {
  // 获取部门列表
  getDeptList: (params) => {
    return request({
      url: '/dept/list',
      method: 'get',
      params
    })
  },

  // 获取部门树形结构（可按组织ID过滤）
  getDeptTree: (orgId) => {
    return request({
      url: '/dept/tree',
      method: 'get',
      params: orgId ? { orgId } : {}
    })
  },

  // 获取部门详情
  getDeptDetail: (id) => {
    return request({
      url: `/dept/${id}`,
      method: 'get'
    })
  },

  // 创建部门
  createDept: (data) => {
    return request({
      url: '/dept/create',
      method: 'post',
      data
    })
  },

  // 更新部门
  updateDept: (data) => {
    return request({
      url: '/dept/update',
      method: 'put',
      data
    })
  },

  // 删除部门
  deleteDept: (id) => {
    return request({
      url: `/dept/${id}`,
      method: 'delete'
    })
  },

  // 获取部门用户
  getDeptUsers: (deptId) => {
    return request({
      url: `/user/dept/${deptId}`,
      method: 'get'
    })
  },

  // 检查部门名称唯一性
  checkDeptNameUnique: (deptName, parentId, excludeId) => {
    return request({
      url: '/dept/check-name',
      method: 'get',
      params: {
        deptName,
        parentId,
        excludeId
      }
    })
  },

  // 更新部门状态
  updateDeptStatus: (id, status) => {
    return request({
      url: `/dept/${id}/status/${status}`,
      method: 'put'
    })
  },

  // 分配负责人
  assignLeader: (data) => {
    return request({
      url: '/dept/assign-leader',
      method: 'post',
      data
    })
  },

  // 获取负责人历史记录
  getLeaderHistory: (deptId) => {
    return request({
      url: `/dept/${deptId}/leader-history`,
      method: 'get'
    })
  }
}

export default deptApi
