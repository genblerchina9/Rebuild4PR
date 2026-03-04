/**
 * 催缴通知打印模板 Provider - 定义可拖拽字段
 */
export function collectionProvider(hiprint) {
  return {
    addElementTypes(context) {
      context.addPrintElementTypes('collectionFields', [
        new hiprint.PrintElementTypeGroup('商户信息', [
          { tid: 'collection.merchantName', type: 'text', title: '商户名称', options: { field: 'merchantName', testData: '示例商户有限公司', height: 16, fontSize: 10.5 } },
          { tid: 'collection.contractNo', type: 'text', title: '合同编号', options: { field: 'contractNo', testData: 'HT-2026-001', height: 16, fontSize: 10.5 } },
        ]),
        new hiprint.PrintElementTypeGroup('金额汇总', [
          { tid: 'collection.totalAmount', type: 'text', title: '欠费总额', options: { field: 'totalAmount', testData: '50,000.00', height: 16, fontSize: 10.5 } },
          { tid: 'collection.totalLateFee', type: 'text', title: '滞纳金合计', options: { field: 'totalLateFee', testData: '2,500.00', height: 16, fontSize: 10.5 } },
          { tid: 'collection.totalPaid', type: 'text', title: '已付金额', options: { field: 'totalPaid', testData: '10,000.00', height: 16, fontSize: 10.5 } },
          { tid: 'collection.totalOwed', type: 'text', title: '应缴总额', options: { field: 'totalOwed', testData: '42,500.00', height: 16, fontSize: 10.5 } },
          { tid: 'collection.totalOwedCN', type: 'text', title: '应缴大写', options: { field: 'totalOwedCN', testData: '肆万贰仟伍佰元整', height: 16, fontSize: 10.5 } },
          { tid: 'collection.maxOverdueDays', type: 'text', title: '最长逾期天数', options: { field: 'maxOverdueDays', testData: '45', height: 16, fontSize: 10.5 } },
        ]),
        new hiprint.PrintElementTypeGroup('欠费明细表', [
          {
            tid: 'collection.billTable', type: 'table', title: '欠费明细',
            options: {
              field: 'bills',
              fields: [
                { field: 'index', text: '序号', width: 35 },
                { field: 'billNo', text: '账单编号', width: 100 },
                { field: 'periodRange', text: '费用周期', width: 140 },
                { field: 'planAmount', text: '应付金额', width: 80, align: 'right' },
                { field: 'dueDate', text: '应付日期', width: 80 },
                { field: 'overdueDays', text: '逾期天数', width: 55 },
                { field: 'lateFeeAmount', text: '滞纳金', width: 70, align: 'right' },
              ]
            }
          }
        ]),
      ])
    }
  }
}
