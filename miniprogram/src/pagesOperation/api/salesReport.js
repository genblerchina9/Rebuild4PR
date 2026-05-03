import request from '@/utils/request'

/**
 * 销售填报历史列表
 * @param {Object} params - { page, size, status, reportMonth }
 */
export function getSalesReportList(params) {
  return request.get('/mobile/sales/my-list', params)
}

/**
 * 提交每日销售数据
 * @param {Object} data - { reportDate, salesAmount, remark, attachments }
 */
export function submitSalesReport(data) {
  return request.post('/mobile/sales/submit', data)
}

/**
 * 修改待审核的填报记录
 * @param {string|number} id
 * @param {Object} data - { salesAmount, remark, attachments }
 */
export function updateSalesReport(id, data) {
  return request.put('/mobile/sales/' + id, data)
}

/**
 * 撤回待审核的填报记录
 * @param {string|number} id
 */
export function withdrawSalesReport(id) {
  return request.post('/mobile/sales/' + id + '/withdraw')
}

/**
 * 查看填报详情
 * @param {string|number} id
 */
export function getSalesReportDetail(id) {
  return request.get('/mobile/sales/' + id)
}

/**
 * 检查今日是否已填报
 */
export function checkTodayReport() {
  return request.get('/mobile/sales/check-today')
}

/**
 * 获取支付方式列表
 */
export function getPaymentMethods() {
  return request.get('/operation/sales-report/payment-methods')
}
