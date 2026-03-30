import request from '@/utils/request'

// ==================== 结算单查询 ====================

// 分页查询结算单列表
export function getSettlementPage(params) {
  return request({
    url: '/joint-settlement/page',
    method: 'get',
    params
  })
}

// 获取结算单详情
export function getSettlementDetail(id) {
  return request({
    url: `/joint-settlement/${id}`,
    method: 'get'
  })
}

// ==================== 结算单生成 ====================

// 生成月度结算单
export function generateMonthlySettlement(yearMonth) {
  return request({
    url: '/joint-settlement/generate',
    method: 'post',
    params: { yearMonth }
  })
}

// 手动生成单个合同结算单
export function generateSingleSettlement(contractId, yearMonth) {
  return request({
    url: '/joint-settlement/generate-single',
    method: 'post',
    params: { contractId, yearMonth }
  })
}

// ==================== 结算单操作 ====================

// 确认结算单
export function confirmSettlement(id) {
  return request({
    url: `/joint-settlement/${id}/confirm`,
    method: 'post'
  })
}

// 执行清算
export function executeSettlement(id, data) {
  return request({
    url: `/joint-settlement/${id}/settle`,
    method: 'post',
    data
  })
}

// 标记已支付
export function markAsPaid(id, data) {
  return request({
    url: `/joint-settlement/${id}/pay`,
    method: 'post',
    data
  })
}

// ==================== 销售数据录入 ====================

// 录入销售数据
export function inputSalesData(data) {
  return request({
    url: '/joint-settlement/sales/input',
    method: 'post',
    data
  })
}

// 批量录入销售数据
export function batchInputSalesData(dataList) {
  return request({
    url: '/joint-settlement/sales/batch-input',
    method: 'post',
    data: dataList
  })
}

// ==================== 待清算查询 ====================

// 获取待清算列表
export function getPendingSettlements(contractId) {
  return request({
    url: `/joint-settlement/pending/${contractId}`,
    method: 'get'
  })
}
