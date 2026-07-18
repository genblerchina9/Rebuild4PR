import request from '@/utils/request'

// ==================== 基础资料 ====================
// 供应商
export function getPartnerPage(params) { return request({ url: '/self/partner/page', method: 'get', params }) }
export function createPartner(data) { return request({ url: '/self/partner/create', method: 'post', data }) }
export function updatePartner(data) { return request({ url: '/self/partner/update', method: 'put', data }) }
export function deletePartner(id) { return request({ url: `/self/partner/${id}`, method: 'delete' }) }

// 商品
export function getProductPage(params) { return request({ url: '/self/product/page', method: 'get', params }) }
export function createProduct(data) { return request({ url: '/self/product/create', method: 'post', data }) }
export function updateProduct(data) { return request({ url: '/self/product/update', method: 'put', data }) }
export function deleteProduct(id) { return request({ url: `/self/product/${id}`, method: 'delete' }) }

// 品类
export function getCategoryPage(params) { return request({ url: '/self/category/page', method: 'get', params }) }
export function createCategory(data) { return request({ url: '/self/category/create', method: 'post', data }) }
export function updateCategory(data) { return request({ url: '/self/category/update', method: 'put', data }) }
export function deleteCategory(id) { return request({ url: `/self/category/${id}`, method: 'delete' }) }

// 仓库/库位
export function getWarehousePage(params) { return request({ url: '/self/warehouse/page', method: 'get', params }) }
export function getLocationList(params) { return request({ url: '/self/warehouse/list', method: 'get', params }) }
export function getLocationByDept(deptId) { return request({ url: '/self/warehouse/list-by-dept', method: 'get', params: { deptId } }) }
export function createWarehouse(data) { return request({ url: '/self/warehouse/create', method: 'post', data }) }
export function updateWarehouse(data) { return request({ url: '/self/warehouse/update', method: 'put', data }) }
export function deleteWarehouse(id) { return request({ url: `/self/warehouse/${id}`, method: 'delete' }) }

// 成本核算配置
export function getCostingConfigList(params) { return request({ url: '/self/costing-config/list', method: 'get', params }) }
export function createCostingConfig(data) { return request({ url: '/self/costing-config/create', method: 'post', data }) }
export function updateCostingConfig(data) { return request({ url: '/self/costing-config/update', method: 'put', data }) }
export function deleteCostingConfig(id) { return request({ url: `/self/costing-config/${id}`, method: 'delete' }) }

// ==================== 采购管理 ====================
export function getPurchaseContractPage(params) { return request({ url: '/self/purchase-contract/page', method: 'get', params }) }
export function createPurchaseContract(data) { return request({ url: '/self/purchase-contract/create', method: 'post', data }) }
export function updatePurchaseContract(data) { return request({ url: '/self/purchase-contract/update', method: 'put', data }) }
export function deletePurchaseContract(id) { return request({ url: `/self/purchase-contract/${id}`, method: 'delete' }) }
export function getPurchaseContractDetail(id) { return request({ url: `/self/purchase-contract/${id}`, method: 'get' }) }
export function submitPurchaseContract(id) { return request({ url: `/self/purchase-contract/${id}/submit`, method: 'post' }) }
export function cancelPurchaseContract(id) { return request({ url: `/self/purchase-contract/${id}/cancel`, method: 'post' }) }
export function withdrawPurchaseContract(id) { return request({ url: `/self/purchase-contract/${id}/withdraw`, method: 'post' }) }
export function getItemsByProduct(productId) { return request({ url: '/self/purchase-contract/items-by-product', method: 'get', params: { productId } }) }
export function renewPurchaseContract(id) { return request({ url: `/self/purchase-contract/${id}/renew`, method: 'post' }) }
export function amendPurchaseContract(id) { return request({ url: `/self/purchase-contract/${id}/amend`, method: 'post' }) }
export function terminatePurchaseContract(id, data) { return request({ url: `/self/purchase-contract/${id}/terminate`, method: 'post', data }) }
export function getPurchaseContractChain(contractId) { return request({ url: `/self/purchase-contract/chain/${contractId}`, method: 'get' }) }
export function getActivePurchaseContracts() { return request({ url: '/self/purchase-contract/active-list', method: 'get' }) }

export function getPurchaseOrderPage(params) { return request({ url: '/self/purchase-order/page', method: 'get', params }) }
export function createPurchaseOrder(data) { return request({ url: '/self/purchase-order/create', method: 'post', data }) }
export function updatePurchaseOrder(data) { return request({ url: '/self/purchase-order/update', method: 'put', data }) }
export function deletePurchaseOrder(id) { return request({ url: `/self/purchase-order/${id}`, method: 'delete' }) }
export function getPurchaseOrderDetail(id) { return request({ url: `/self/purchase-order/${id}`, method: 'get' }) }
export function submitPurchaseOrder(id) { return request({ url: `/self/purchase-order/${id}/submit`, method: 'post' }) }
export function approvePurchaseOrder(id) { return request({ url: `/self/purchase-order/${id}/approve`, method: 'post' }) }
export function rejectPurchaseOrder(id) { return request({ url: `/self/purchase-order/${id}/reject`, method: 'post' }) }

export function getInboundPage(params) { return request({ url: '/self/inbound/page', method: 'get', params }) }
export function createInbound(data) { return request({ url: '/self/inbound/create', method: 'post', data }) }
export function updateInbound(data) { return request({ url: '/self/inbound/update', method: 'put', data }) }
export function deleteInbound(id) { return request({ url: `/self/inbound/${id}`, method: 'delete' }) }
export function getInboundDetail(id) { return request({ url: `/self/inbound/${id}`, method: 'get' }) }
export function submitInbound(id) { return request({ url: `/self/inbound/${id}/submit`, method: 'post' }) }
export function confirmInbound(id) { return request({ url: `/self/inbound/${id}/confirm`, method: 'post' }) }
export function cancelInbound(id) { return request({ url: `/self/inbound/${id}/cancel`, method: 'post' }) }

export function getPurchaseReturnPage(params) { return request({ url: '/self/purchase-return/page', method: 'get', params }) }
export function createPurchaseReturn(data) { return request({ url: '/self/purchase-return/create', method: 'post', data }) }
export function getPurchaseReturnDetail(id) { return request({ url: `/self/purchase-return/${id}`, method: 'get' }) }
export function submitPurchaseReturn(id) { return request({ url: `/self/purchase-return/${id}/submit`, method: 'post' }) }
export function confirmPurchaseReturn(id) { return request({ url: `/self/purchase-return/${id}/confirm`, method: 'post' }) }
export function cancelPurchaseReturn(id) { return request({ url: `/self/purchase-return/${id}/cancel`, method: 'post' }) }
export function deletePurchaseReturn(id) { return request({ url: `/self/purchase-return/${id}`, method: 'delete' }) }
export function getAvailableBatches(contractId, skuIds) { return request({ url: '/self/stock/available-for-return', method: 'get', params: { contractId, skuIds: skuIds ? skuIds.join(',') : '' } }) }

// ==================== 采购冲红 ====================
export function getReversiblePage(params) { return request({ url: '/self/reversal/pageable', method: 'get', params }) }
export function getReversalRecords(params) { return request({ url: '/self/reversal/reversals', method: 'get', params }) }
export function getReversalDetail(id) { return request({ url: `/self/reversal/${id}/detail`, method: 'get' }) }
export function createReversal(originalInboundId, reason) { return request({ url: '/self/reversal/create', method: 'post', params: { originalInboundId, reason } }) }
export function confirmReversal(id) { return request({ url: `/self/reversal/${id}/confirm`, method: 'post' }) }
export function cancelReversal(id) { return request({ url: `/self/reversal/${id}/cancel`, method: 'post' }) }

// ==================== 库存管理 ====================
export function getStockRealtimePage(params) { return request({ url: '/self/stock/realtime/page', method: 'get', params }) }
export function getStockBatchPage(params) { return request({ url: '/self/stock/batch/page', method: 'get', params }) }
export function getStockNegative(orgId) { return request({ url: '/self/stock/negative', method: 'get', params: { orgId } }) }

export function getTransferPage(params) { return request({ url: '/self/transfer/page', method: 'get', params }) }
export function createTransfer(data) { return request({ url: '/self/transfer/create', method: 'post', data }) }
export function getTransferDetail(id) { return request({ url: `/self/transfer/${id}`, method: 'get' }) }

export function getStocktakePage(params) { return request({ url: '/self/stocktaking/page', method: 'get', params }) }
export function createStocktake(data) { return request({ url: '/self/stocktaking/create', method: 'post', data }) }
export function getStocktakeDetail(id) { return request({ url: `/self/stocktaking/${id}`, method: 'get' }) }

export function getLossPage(params) { return request({ url: '/self/loss/page', method: 'get', params }) }
export function getLossDetail(id) { return request({ url: `/self/loss/${id}`, method: 'get' }) }

export function getCostAdjustmentPage(params) { return request({ url: '/self/cost-adjustment/page', method: 'get', params }) }
export function createCostAdjustment(data) { return request({ url: '/self/cost-adjustment/create', method: 'post', data }) }
export function getCostAdjustmentDetail(id) { return request({ url: `/self/cost-adjustment/${id}`, method: 'get' }) }

// ==================== 销售管理 ====================
export function getSalesPage(params) { return request({ url: '/self/sales/page', method: 'get', params }) }
export function createSales(data) { return request({ url: '/self/sales/create', method: 'post', data }) }
export function getSalesDetail(id) { return request({ url: `/self/sales/${id}`, method: 'get' }) }

// ==================== 结算管理 ====================
export function getInvoicePage(params) { return request({ url: '/self/input-invoice/page', method: 'get', params }) }
export function createInvoice(data) { return request({ url: '/self/input-invoice/create', method: 'post', data }) }
export function getInvoiceDetail(id) { return request({ url: `/self/input-invoice/${id}`, method: 'get' }) }

export function getPayablePage(params) { return request({ url: '/self/payable/page', method: 'get', params }) }
export function getPayableSummary(params) { return request({ url: '/self/payable/summary', method: 'get', params }) }

export function getPaymentPage(params) { return request({ url: '/self/payment/page', method: 'get', params }) }
export function submitPayment(data) { return request({ url: '/self/payment/submit', method: 'post', data }) }
export function confirmPayment(id) { return request({ url: `/self/payment/${id}/confirm`, method: 'post' }) }
export function rejectPayment(id) { return request({ url: `/self/payment/${id}/reject`, method: 'post' }) }

export function getConsignSettlePage(params) { return request({ url: '/self/consignment-settlement/page', method: 'get', params }) }
export function createConsignSettle(data) { return request({ url: '/self/consignment-settlement/create', method: 'post', data }) }
export function confirmConsignSettle(id) { return request({ url: `/self/consignment-settlement/${id}/confirm`, method: 'post' }) }
