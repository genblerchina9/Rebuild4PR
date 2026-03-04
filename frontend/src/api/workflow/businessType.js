import request from '@/utils/request'

/**
 * 获取所有启用的工作流业务类型
 */
export function listBusinessTypes() {
  return request({ url: '/workflow/business-types', method: 'get' })
}
