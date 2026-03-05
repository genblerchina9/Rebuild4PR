import request from '@/utils/request'

export function getPaymentPlanPage(params) {
  return request.get('/merchant/payment-plan/page', params)
}

export function getPaymentPlansByContract(contractId) {
  return request.get('/merchant/payment-plan/contract/' + contractId)
}

export function getOverduePlans() {
  return request.get('/merchant/payment-plan/overdue')
}

export function getOverdueSummary() {
  return request.get('/merchant/payment-plan/overdue-summary')
}

export function getPlanSummary(contractId) {
  return request.get('/merchant/payment-plan/summary/' + contractId)
}

export function getMonthlyFeesByBill(billId) {
  return request.get('/merchant/monthly-fee/bill/' + billId)
}
