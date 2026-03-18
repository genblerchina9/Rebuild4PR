import request from '@/utils/request'

/**
 * 创建开票申请
 * @param {Object} data
 * @param {Array<Number>} data.billIds 账单ID列表
 * @param {String} data.deliverType 交付方式 1=微信卡包 2=邮箱
 * @param {String} data.remark 备注
 */
export function createInvoiceRequest(data) {
  return request.post('/invoice/request/create', data)
}

/**
 * 我的申请列表
 * @param {Object} params
 * @param {String} params.status 状态 ALL/PENDING/PROCESSING/DONE/FAILED
 * @param {Number} params.page 页码
 * @param {Number} params.size 每页条数
 */
export function getMyInvoiceRequests(params) {
  return request.get('/invoice/request/my', params)
}

/**
 * 申请详情
 * @param {Number} id 申请ID
 */
export function getInvoiceRequestDetail(id) {
  return request.get('/invoice/request/' + id)
}

/**
 * 查询发票状态
 * @param {Number} id 发票记录ID
 */
export function queryInvoiceStatus(id) {
  return request.get('/invoice/record/' + id + '/status')
}

// ==================== 开票信息管理 ====================

/**
 * 获取我的开票信息列表
 */
export function getMyInvoiceInfoList() {
  return request.get('/merchant/invoice-info/my-list')
}

/**
 * 获取我的默认开票信息
 */
export function getDefaultInvoiceInfo() {
  return request.get('/merchant/invoice-info/my-default')
}

/**
 * 获取开票信息详情
 * @param {Number} id 开票信息ID
 */
export function getInvoiceInfoDetail(id) {
  return request.get('/merchant/invoice-info/' + id)
}

/**
 * 新增开票信息
 * @param {Object} data 开票信息
 */
export function addInvoiceInfo(data) {
  return request.post('/merchant/invoice-info/add', data)
}

/**
 * 更新开票信息
 * @param {Object} data 开票信息
 */
export function updateInvoiceInfo(data) {
  return request.put('/merchant/invoice-info/update', data)
}

/**
 * 删除开票信息
 * @param {Number} id 开票信息ID
 */
export function deleteInvoiceInfo(id) {
  return request.delete('/merchant/invoice-info/' + id)
}

/**
 * 设置默认开票信息
 * @param {Number} infoId 开票信息ID
 */
export function setDefaultInvoiceInfo(infoId) {
  return request.put('/merchant/invoice-info/set-default', { infoId })
}
