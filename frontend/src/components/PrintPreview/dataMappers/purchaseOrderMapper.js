/**
 * 采购订单 VO → hiprint 扁平数据映射
 */
import { formatMoney, formatDate, chineseMoney, safeText } from '../composables/usePrint'

export function mapPurchaseOrderData(order, items) {
  var totalQty = (items || []).reduce(function (s, r) { return s + (Number(r.qty) || 0) }, 0)
  var totalBaseQty = (items || []).reduce(function (s, r) { return s + (Number(r.baseQty) || 0) }, 0)
  var totalGross = (items || []).reduce(function (s, r) { return s + (Number(r.grossAmount) || 0) }, 0)
  var totalTax = (items || []).reduce(function (s, r) { return s + (Number(r.taxAmount) || 0) }, 0)
  var totalNet = (items || []).reduce(function (s, r) { return s + (Number(r.netAmount) || 0) }, 0)

  return {
    // 订单信息
    orderNo: safeText(order.orderNo),
    orderType: order.orderType === 'URGENT' ? '紧急订单' : '普通订单',
    status: safeText(order.status),
    expectedArrivalDate: formatDate(order.expectedArrivalDate),
    validRange: formatDate(order.orderValidStart) + ' ~ ' + formatDate(order.orderValidEnd),
    // 关联信息
    supplierName: safeText(order.supplierName),
    contractNo: safeText(order.contractNo),
    orgName: safeText(order.orgName),
    deptName: safeText(order.deptName),
    warehouseName: safeText(order.warehouseName),
    // 审计信息
    createBy: safeText(order.createBy),
    createTime: safeText(order.createTime),
    approveBy: safeText(order.approveBy),
    approveTime: safeText(order.approveTime),
    remark: safeText(order.remark),
    // 金额汇总
    totalQty: totalQty,
    totalBaseQty: totalBaseQty,
    totalGross: formatMoney(totalGross),
    totalTax: formatMoney(totalTax),
    totalNet: formatMoney(totalNet),
    totalGrossCN: chineseMoney(totalGross),
    // 表格数据
    items: (items || []).map(function (item, idx) {
      return {
        index: idx + 1,
        skuCode: safeText(item.skuCode),
        skuName: safeText(item.skuName),
        specValues: safeText(item.specValues),
        purchaseUom: safeText(item.purchaseUom),
        qty: item.qty || 0,
        baseQty: item.baseQty || 0,
        isGift: item.isGift === 1 ? '赠' : '',
        taxInclusivePrice: formatMoney(item.taxInclusivePrice),
        taxRate: item.taxRate != null ? item.taxRate + '%' : '',
        grossAmount: formatMoney(item.grossAmount),
        taxAmount: formatMoney(item.taxAmount),
        netAmount: formatMoney(item.netAmount),
      }
    }),
  }
}
