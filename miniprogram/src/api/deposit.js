/**
 * 保证金相关 API
 */
import request from '../utils/request'

export function getMyDeposits(params) {
  return request.get('/payment/deposit/page', params)
}

export function getDepositDetail(id) {
  return request.get('/payment/deposit/' + id)
}

export function getDepositSummary() {
  return request.get('/payment/deposit/summary')
}

export function getDepositTimeline(id) {
  return request.get('/payment/deposit/' + id + '/timeline')
}

export default {
  getMyDeposits,
  getDepositDetail,
  getDepositSummary,
  getDepositTimeline
}
