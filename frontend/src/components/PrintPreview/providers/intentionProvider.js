/**
 * 招商意向打印模板 Provider - 定义可拖拽字段
 */
export function intentionProvider(hiprint) {
  return {
    addElementTypes(context) {
      context.addPrintElementTypes('intentionFields', [
        new hiprint.PrintElementTypeGroup('意向基本信息', [
          { tid: 'intention.intentionNo', type: 'text', title: '意向编号', options: { field: 'intentionNo', testData: 'YX-2026-001', height: 16, fontSize: 10.5 } },
          { tid: 'intention.confirmationNo', type: 'text', title: '确认编号', options: { field: 'confirmationNo', testData: 'QR-2026-001', height: 16, fontSize: 10.5 } },
          { tid: 'intention.intentionStatus', type: 'text', title: '意向状态', options: { field: 'intentionStatus', testData: '生效中', height: 16, fontSize: 10.5 } },
          { tid: 'intention.confirmationStatus', type: 'text', title: '确认状态', options: { field: 'confirmationStatus', testData: '已确认', height: 16, fontSize: 10.5 } },
          { tid: 'intention.intentionDate', type: 'text', title: '意向日期', options: { field: 'intentionDate', testData: '2026年03月01日', height: 16, fontSize: 10.5 } },
          { tid: 'intention.expiryDate', type: 'text', title: '到期日期', options: { field: 'expiryDate', testData: '2026年06月30日', height: 16, fontSize: 10.5 } },
        ]),
        new hiprint.PrintElementTypeGroup('商户信息', [
          { tid: 'intention.merchantName', type: 'text', title: '商户名称', options: { field: 'merchantName', testData: '示例商户有限公司', height: 16, fontSize: 10.5 } },
          { tid: 'intention.brandName', type: 'text', title: '品牌名称', options: { field: 'brandName', testData: '示例品牌', height: 16, fontSize: 10.5 } },
          { tid: 'intention.signCompany', type: 'text', title: '收费主体', options: { field: 'signCompany', testData: '示例收费主体', height: 16, fontSize: 10.5 } },
          { tid: 'intention.brandContact', type: 'text', title: '联系人', options: { field: 'brandContact', testData: '张三', height: 16, fontSize: 10.5 } },
          { tid: 'intention.brandPhone', type: 'text', title: '联系电话', options: { field: 'brandPhone', testData: '13800138000', height: 16, fontSize: 10.5 } },
        ]),
        new hiprint.PrintElementTypeGroup('铺位信息', [
          { tid: 'intention.assetName', type: 'text', title: '资产名称', options: { field: 'assetName', testData: 'A栋1层101室', height: 16, fontSize: 10.5 } },
          { tid: 'intention.proposedArea', type: 'text', title: '拟租面积', options: { field: 'proposedArea', testData: '120.00', height: 16, fontSize: 10.5 } },
        ]),
        new hiprint.PrintElementTypeGroup('租赁条件', [
          { tid: 'intention.proposedRent', type: 'text', title: '拟定租金', options: { field: 'proposedRent', testData: '15,000.00', height: 16, fontSize: 10.5 } },
          { tid: 'intention.rentCalculation', type: 'text', title: '计租方式', options: { field: 'rentCalculation', testData: '固定租金', height: 16, fontSize: 10.5 } },
          { tid: 'intention.managementFee', type: 'text', title: '管理费', options: { field: 'managementFee', testData: '2,000.00', height: 16, fontSize: 10.5 } },
          { tid: 'intention.commissionRate', type: 'text', title: '提成比例', options: { field: 'commissionRate', testData: '5%', height: 16, fontSize: 10.5 } },
          { tid: 'intention.guaranteedAmount', type: 'text', title: '保底金额', options: { field: 'guaranteedAmount', testData: '10,000.00', height: 16, fontSize: 10.5 } },
          { tid: 'intention.proposedStartDate', type: 'text', title: '拟定起租日', options: { field: 'proposedStartDate', testData: '2026年04月01日', height: 16, fontSize: 10.5 } },
          { tid: 'intention.proposedEndDate', type: 'text', title: '拟定终止日', options: { field: 'proposedEndDate', testData: '2029年03月31日', height: 16, fontSize: 10.5 } },
          { tid: 'intention.rentFreePeriod', type: 'text', title: '免租期', options: { field: 'rentFreePeriod', testData: '3个月', height: 16, fontSize: 10.5 } },
          { tid: 'intention.annualIncreaseRate', type: 'text', title: '年递增率', options: { field: 'annualIncreaseRate', testData: '5%', height: 16, fontSize: 10.5 } },
        ]),
        new hiprint.PrintElementTypeGroup('费用信息', [
          { tid: 'intention.totalFeeAmount', type: 'text', title: '费用合计', options: { field: 'totalFeeAmount', testData: '50,000.00', height: 16, fontSize: 10.5 } },
          {
            tid: 'intention.feeTable', type: 'table', title: '费用明细',
            options: {
              field: 'feeItems',
              fields: [
                { field: 'feeItemName', text: '费用项目', width: 120 },
                { field: 'amount', text: '金额', width: 100, align: 'right' },
                { field: 'status', text: '状态', width: 80 },
                { field: 'remark', text: '备注', width: 120 },
              ]
            }
          }
        ]),
        new hiprint.PrintElementTypeGroup('其他信息', [
          { tid: 'intention.businessPlan', type: 'text', title: '经营方案', options: { field: 'businessPlan', testData: '品牌零售', height: 16, fontSize: 10.5 } },
          { tid: 'intention.specialRequirements', type: 'text', title: '特殊要求', options: { field: 'specialRequirements', testData: '需要独立电表', height: 16, fontSize: 10.5 } },
          { tid: 'intention.remark', type: 'text', title: '备注', options: { field: 'remark', testData: '重点跟进客户', height: 16, fontSize: 10.5 } },
        ]),
      ])
    }
  }
}
