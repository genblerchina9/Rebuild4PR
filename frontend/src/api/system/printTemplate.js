import request from '@/utils/request'

/**
 * 分页查询打印模板列表（不含JSON大字段）
 */
export function getTemplatePage(params) {
  return request({
    url: '/system/print-template/page',
    method: 'get',
    params
  })
}

/**
 * 获取模板详情（含JSON）
 */
export function getTemplateDetail(id) {
  return request({
    url: `/system/print-template/${id}`,
    method: 'get'
  })
}

/**
 * 获取某业务类型的默认模板
 */
export function getDefaultTemplate(templateKey) {
  return request({
    url: `/system/print-template/default/${templateKey}`,
    method: 'get'
  })
}

/**
 * 创建模板
 */
export function createTemplate(data) {
  return request({
    url: '/system/print-template/create',
    method: 'post',
    data
  })
}

/**
 * 更新模板
 */
export function updateTemplate(data) {
  return request({
    url: '/system/print-template/update',
    method: 'put',
    data
  })
}

/**
 * 删除模板
 */
export function deleteTemplate(id) {
  return request({
    url: `/system/print-template/${id}`,
    method: 'delete'
  })
}

/**
 * 设为默认模板
 */
export function setDefaultTemplate(id) {
  return request({
    url: `/system/print-template/${id}/set-default`,
    method: 'put'
  })
}

/**
 * 克隆模板
 */
export function cloneTemplate(id) {
  return request({
    url: `/system/print-template/${id}/clone`,
    method: 'post'
  })
}
