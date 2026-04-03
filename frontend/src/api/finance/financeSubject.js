/**
 * 财务科目对照 API
 */
import request from '@/utils/request'

const BASE_URL = '/finance/subject'

export const financeSubjectApi = {
  /**
   * 按对照类型查询科目映射列表（支持分页）
   * @param {Object} params - { mappingType, erpType, keyword, page, size }
   */
  list(params) {
    return request({ url: `${BASE_URL}/list`, method: 'get', params })
  },

  /**
   * 根据ID获取单条详情
   */
  getById(id) {
    return request({ url: `${BASE_URL}/${id}`, method: 'get' })
  },

  /**
   * 创建科目对照
   */
  create(data) {
    return request({ url: `${BASE_URL}/create`, method: 'post', data })
  },

  /**
   * 修改科目对照
   */
  update(data) {
    return request({ url: `${BASE_URL}/update`, method: 'put', data })
  },

  /**
   * 删除科目对照
   */
  delete(id) {
    return request({ url: `${BASE_URL}/${id}`, method: 'delete' })
  }
}

export default financeSubjectApi
