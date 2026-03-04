import request from '@/utils/request'

export function getSalesReportPage(params) {
  return request({ url: '/operation/sales-report/page', method: 'get', params })
}
export function getSalesReportById(id) {
  return request({ url: `/operation/sales-report/${id}`, method: 'get' })
}
export function submitSalesReport(data) {
  return request({ url: '/operation/sales-report/submit', method: 'post', data })
}
export function updateSalesReport(data) {
  return request({ url: '/operation/sales-report/update', method: 'put', data })
}
export function withdrawSalesReport(id) {
  return request({ url: `/operation/sales-report/${id}/withdraw`, method: 'put' })
}
export function approveSalesReport(id) {
  return request({ url: `/operation/sales-report/${id}/approve`, method: 'put' })
}
export function rejectSalesReport(id, data) {
  return request({ url: `/operation/sales-report/${id}/reject`, method: 'put', data })
}
export function batchApproveSalesReport(data) {
  return request({ url: '/operation/sales-report/batch-approve', method: 'put', data })
}
export function getSalesReportStatistics(params) {
  return request({ url: '/operation/sales-report/statistics', method: 'get', params })
}

// 下载导入模板
export function downloadSalesTemplate() {
  return request({ url: '/operation/sales-report/template', method: 'get', responseType: 'blob' })
}

// 校验导入
export function validateSalesImport(file) {
  const formData = new FormData()
  formData.append('file', file)
  return request({
    url: '/operation/sales-report/import/validate',
    method: 'post',
    data: formData,
    headers: { 'Content-Type': 'multipart/form-data' }
  })
}

// 确认导入
export function confirmSalesImport(importId) {
  return request({
    url: '/operation/sales-report/import/confirm',
    method: 'post',
    data: { importId }
  })
}

// 上传附件
export function uploadSalesAttachment(id, file) {
  const formData = new FormData()
  formData.append('file', file)
  return request({
    url: `/operation/sales-report/${id}/attachment`,
    method: 'post',
    data: formData,
    headers: { 'Content-Type': 'multipart/form-data' }
  })
}

// 删除附件
export function deleteSalesAttachment(id, fileUrl) {
  return request({
    url: `/operation/sales-report/${id}/attachment`,
    method: 'delete',
    data: { fileUrl }
  })
}
