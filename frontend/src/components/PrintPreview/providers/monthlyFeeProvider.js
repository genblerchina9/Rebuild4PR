/**
 * 月度费用打印模板 Provider - 定义可拖拽字段
 */
export function monthlyFeeProvider(hiprint) {
  return {
    addElementTypes(context) {
      context.addPrintElementTypes('monthlyFeeFields', [
        new hiprint.PrintElementTypeGroup('合同信息', [
          { tid: 'monthlyFee.contractNo', type: 'text', title: '合同编号', options: { field: 'contractNo', testData: 'HT-2026-001', height: 16, fontSize: 10.5 } },
          { tid: 'monthlyFee.merchantName', type: 'text', title: '商户名称', options: { field: 'merchantName', testData: '示例商户有限公司', height: 16, fontSize: 10.5 } },
          { tid: 'monthlyFee.brandName', type: 'text', title: '品牌名称', options: { field: 'brandName', testData: '示例品牌', height: 16, fontSize: 10.5 } },
          { tid: 'monthlyFee.assetName', type: 'text', title: '铺位', options: { field: 'assetName', testData: 'A栋1层101室', height: 16, fontSize: 10.5 } },
          { tid: 'monthlyFee.leaseArea', type: 'text', title: '租赁面积(㎡)', options: { field: 'leaseArea', testData: '120.50', height: 16, fontSize: 10.5 } },
          { tid: 'monthlyFee.contractPeriod', type: 'text', title: '合同期限', options: { field: 'contractPeriod', testData: '2026年01月01日 至 2028年12月31日', height: 16, fontSize: 10.5 } },
        ]),
        new hiprint.PrintElementTypeGroup('金额汇总', [
          { tid: 'monthlyFee.totalOriginal', type: 'text', title: '原始金额合计', options: { field: 'totalOriginal', testData: '15,000.00', height: 16, fontSize: 10.5 } },
          { tid: 'monthlyFee.totalActual', type: 'text', title: '实际金额合计', options: { field: 'totalActual', testData: '12,000.00', height: 16, fontSize: 10.5 } },
          { tid: 'monthlyFee.totalFree', type: 'text', title: '免租金额合计', options: { field: 'totalFree', testData: '3,000.00', height: 16, fontSize: 10.5 } },
        ]),
        new hiprint.PrintElementTypeGroup('费用明细表', [
          {
            tid: 'monthlyFee.feeTable', type: 'table', title: '费用明细',
            options: {
              field: 'fees',
              fields: [
                { field: 'index', text: '序号', width: 35 },
                { field: 'yearMonth', text: '年月', width: 55 },
                { field: 'periodNum', text: '期数', width: 35 },
                { field: 'feeItemName', text: '费用项目', width: 75 },
                { field: 'feeTypeLabel', text: '类型', width: 45 },
                { field: 'feeSourceLabel', text: '来源', width: 45 },
                { field: 'originalAmount', text: '原金额', width: 70, align: 'right' },
                { field: 'discountRate', text: '折扣', width: 45 },
                { field: 'actualAmount', text: '实际金额', width: 70, align: 'right' },
                { field: 'isFreeLabel', text: '免租', width: 35 },
                { field: 'isIncreaseLabel', text: '递增', width: 35 },
              ]
            }
          }
        ]),
      ])
    }
  }
}
