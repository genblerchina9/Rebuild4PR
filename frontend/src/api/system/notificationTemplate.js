import request from '@/utils/request'

/**
 * 通知模板管理API
 */
export const notificationTemplateApi = {
  // 分页查询模板列表
  getPage: (params) => {
    return request({
      url: '/system/notification-template/page',
      method: 'get',
      params
    })
  },

  // 获取启用的模板列表（下拉选择用）
  getActiveList: (params) => {
    return request({
      url: '/system/notification-template/list',
      method: 'get',
      params
    })
  },

  // 获取模板详情
  getDetail: (id) => {
    return request({
      url: `/system/notification-template/${id}`,
      method: 'get'
    })
  },

  // 新增模板
  create: (data) => {
    return request({
      url: '/system/notification-template',
      method: 'post',
      data
    })
  },

  // 修改模板
  update: (id, data) => {
    return request({
      url: `/system/notification-template/${id}`,
      method: 'put',
      data
    })
  },

  // 删除模板
  delete: (id) => {
    return request({
      url: `/system/notification-template/${id}`,
      method: 'delete'
    })
  },

  // 切换状态
  toggleStatus: (id) => {
    return request({
      url: `/system/notification-template/${id}/toggle-status`,
      method: 'put'
    })
  },

  // 获取业务类型选项
  getBizTypes: () => {
    return request({
      url: '/system/notification-template/biz-types',
      method: 'get'
    })
  }
}

export default notificationTemplateApi
