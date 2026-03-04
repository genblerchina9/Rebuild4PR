import request from '@/utils/request'

// ===== 仪表台账 =====
export function getMeterPage(params) {
  return request({ url: '/api/operation/utility-meter/page', method: 'get', params })
}
export function getMeterById(id) {
  return request({ url: `/api/operation/utility-meter/${id}`, method: 'get' })
}
export function createMeter(data) {
  return request({ url: '/api/operation/utility-meter/create', method: 'post', data })
}
export function updateMeter(data) {
  return request({ url: '/api/operation/utility-meter/update', method: 'put', data })
}
export function deleteMeter(id) {
  return request({ url: `/api/operation/utility-meter/${id}`, method: 'delete' })
}
export function bindContract(id, data) {
  return request({ url: `/api/operation/utility-meter/${id}/bind-contract`, method: 'put', data })
}
export function replaceMeter(id, data) {
  return request({ url: `/api/operation/utility-meter/${id}/replace`, method: 'post', data })
}

// ===== 抄表管理 =====
export function getReadingPage(params) {
  return request({ url: '/api/operation/utility-reading/page', method: 'get', params })
}
export function getReadingById(id) {
  return request({ url: `/api/operation/utility-reading/${id}`, method: 'get' })
}
export function submitReading(data) {
  return request({ url: '/api/operation/utility-reading/submit', method: 'post', data })
}
export function batchSubmitReading(data) {
  return request({ url: '/api/operation/utility-reading/batch-submit', method: 'post', data })
}
export function confirmReading(id) {
  return request({ url: `/api/operation/utility-reading/${id}/confirm`, method: 'put' })
}
export function batchConfirmReading(data) {
  return request({ url: '/api/operation/utility-reading/batch-confirm', method: 'post', data })
}
export function generateFee(id) {
  return request({ url: `/api/operation/utility-reading/${id}/generate-fee`, method: 'post' })
}
export function batchGenerateFee(data) {
  return request({ url: '/api/operation/utility-reading/batch-generate-fee', method: 'post', data })
}
export function calculateShare(id) {
  return request({ url: `/api/operation/utility-reading/${id}/calculate-share`, method: 'post' })
}
export function importReadings(data) {
  return request({ url: '/api/operation/utility-reading/import', method: 'post', data })
}
export function updateAbnormalReason(id, data) {
  return request({ url: `/api/operation/utility-reading/${id}/abnormal-reason`, method: 'put', data })
}
export function getReadingStatistics(params) {
  return request({ url: '/api/operation/utility-reading/statistics', method: 'get', params })
}

// ===== 单价配置 =====
export function getPriceConfigList() {
  return request({ url: '/api/operation/utility-price/list', method: 'get' })
}
export function savePriceConfig(data) {
  return request({ url: '/api/operation/utility-price/save', method: 'post', data })
}
export function deletePriceConfig(id) {
  return request({ url: `/api/operation/utility-price/${id}`, method: 'delete' })
}
