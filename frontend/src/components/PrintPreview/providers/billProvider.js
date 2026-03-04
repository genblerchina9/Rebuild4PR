/**
 * 账单打印模板 Provider - 定义可拖拽字段
 */
export function billProvider(hiprint) {
  return {
    addElementTypes(context) {
      context.addPrintElementTypes('billFields', [
        new hiprint.PrintElementTypeGroup('账单信息', [
          { tid: 'bill.billNo', type: 'text', title: '账单编号', options: { field: 'billNo', testData: 'ZD-2026-001', height: 16, fontSize: 10.5 } },
          { tid: 'bill.billDate', type: 'text', title: '出单日期', options: { field: 'billDate', testData: '2026年03月01日', height: 16, fontSize: 10.5 } },
          { tid: 'bill.dueDate', type: 'text', title: '付款截止日', options: { field: 'dueDate', testData: '2026年03月15日', height: 16, fontSize: 10.5 } },
          { tid: 'bill.periodNum', type: 'text', title: '期数', options: { field: 'periodNum', testData: '3', height: 16, fontSize: 10.5 } },
          { tid: 'bill.periodRange', type: 'text', title: '费用周期', options: { field: 'periodRange', testData: '2026年03月01日 至 2026年03月31日', height: 16, fontSize: 10.5 } },
        ]),
        new hiprint.PrintElementTypeGroup('商户信息', [
          { tid: 'bill.merchantName', type: 'text', title: '商户名称', options: { field: 'merchantName', testData: '示例商户有限公司', height: 16, fontSize: 10.5 } },
          { tid: 'bill.contractNo', type: 'text', title: '合同编号', options: { field: 'contractNo', testData: 'HT-2026-001', height: 16, fontSize: 10.5 } },
          { tid: 'bill.assetName', type: 'text', title: '铺位', options: { field: 'assetName', testData: 'A栋1层101室', height: 16, fontSize: 10.5 } },
        ]),
        new hiprint.PrintElementTypeGroup('金额汇总', [
          { tid: 'bill.totalOriginal', type: 'text', title: '原始金额合计', options: { field: 'totalOriginal', testData: '15,000.00', height: 16, fontSize: 10.5 } },
          { tid: 'bill.totalActual', type: 'text', title: '实际金额合计', options: { field: 'totalActual', testData: '12,000.00', height: 16, fontSize: 10.5 } },
          { tid: 'bill.totalActualCN', type: 'text', title: '实际金额大写', options: { field: 'totalActualCN', testData: '壹万贰仟元整', height: 16, fontSize: 10.5 } },
        ]),
        new hiprint.PrintElementTypeGroup('费用明细表', [
          {
            tid: 'bill.feeTable', type: 'table', title: '费用明细',
            options: {
              field: 'fees',
              fields: [
                { field: 'index', text: '序号', width: 40 },
                { field: 'feeItemName', text: '费用项目', width: 100 },
                { field: 'feeTypeLabel', text: '类型', width: 60 },
                { field: 'yearMonth', text: '年月', width: 70 },
                { field: 'originalAmount', text: '原金额', width: 90, align: 'right' },
                { field: 'actualAmount', text: '实际金额', width: 90, align: 'right' },
              ]
            }
          }
        ]),
      ])
    }
  }
}
