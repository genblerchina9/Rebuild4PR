/**
 * 合同打印模板 Provider - 定义可拖拽字段
 */
export function contractProvider(hiprint) {
  return {
    addElementTypes(context) {
      context.addPrintElementTypes('contractFields', [
        new hiprint.PrintElementTypeGroup('甲方信息', [
          { tid: 'contract.orgName', type: 'text', title: '组织名称', options: { field: 'orgName', testData: '示例商业管理公司', height: 16, fontSize: 10.5, textAlign: 'left' } },
          { tid: 'contract.deptName', type: 'text', title: '部门名称', options: { field: 'deptName', testData: '招商部', height: 16, fontSize: 10.5 } },
          { tid: 'contract.signPerson', type: 'text', title: '签约代表', options: { field: 'signPerson', testData: '张三', height: 16, fontSize: 10.5 } },
        ]),
        new hiprint.PrintElementTypeGroup('乙方信息', [
          { tid: 'contract.merchantName', type: 'text', title: '商户名称', options: { field: 'merchantName', testData: '示例商户有限公司', height: 16, fontSize: 10.5 } },
          { tid: 'contract.brandName', type: 'text', title: '品牌名称', options: { field: 'brandName', testData: '示例品牌', height: 16, fontSize: 10.5 } },
          { tid: 'contract.signCompany', type: 'text', title: '收费主体', options: { field: 'signCompany', testData: '签约方公司名', height: 16, fontSize: 10.5 } },
        ]),
        new hiprint.PrintElementTypeGroup('合同基本信息', [
          { tid: 'contract.contractNo', type: 'text', title: '合同编号', options: { field: 'contractNo', testData: 'HT-2026-001', height: 16, fontSize: 10.5 } },
          { tid: 'contract.assetName', type: 'text', title: '资产位置', options: { field: 'assetName', testData: 'A栋1层101室', height: 16, fontSize: 10.5 } },
          { tid: 'contract.leaseArea', type: 'text', title: '租赁面积(㎡)', options: { field: 'leaseArea', testData: '120.50', height: 16, fontSize: 10.5 } },
          { tid: 'contract.businessType', type: 'text', title: '业态', options: { field: 'businessType', testData: '餐饮', height: 16, fontSize: 10.5 } },
        ]),
        new hiprint.PrintElementTypeGroup('合同期限', [
          { tid: 'contract.contractStart', type: 'text', title: '合同起始日', options: { field: 'contractStart', testData: '2026年01月01日', height: 16, fontSize: 10.5 } },
          { tid: 'contract.contractEnd', type: 'text', title: '合同终止日', options: { field: 'contractEnd', testData: '2028年12月31日', height: 16, fontSize: 10.5 } },
          { tid: 'contract.contractPeriod', type: 'text', title: '合同期限', options: { field: 'contractPeriod', testData: '2026年01月01日 至 2028年12月31日', height: 16, fontSize: 10.5 } },
          { tid: 'contract.renovationStart', type: 'text', title: '装修起始', options: { field: 'renovationStart', testData: '2025年12月01日', height: 16, fontSize: 10.5 } },
          { tid: 'contract.renovationEnd', type: 'text', title: '装修截止', options: { field: 'renovationEnd', testData: '2025年12月31日', height: 16, fontSize: 10.5 } },
          { tid: 'contract.openingDate', type: 'text', title: '开业日期', options: { field: 'openingDate', testData: '2026年01月15日', height: 16, fontSize: 10.5 } },
        ]),
        new hiprint.PrintElementTypeGroup('租金与费用', [
          { tid: 'contract.rentCalculation', type: 'text', title: '租金计算方式', options: { field: 'rentCalculation', testData: '固定租金', height: 16, fontSize: 10.5 } },
          { tid: 'contract.standardRent', type: 'text', title: '标准租金', options: { field: 'standardRent', testData: '10,000.00', height: 16, fontSize: 10.5 } },
          { tid: 'contract.managementFee', type: 'text', title: '物业管理费', options: { field: 'managementFee', testData: '2,000.00', height: 16, fontSize: 10.5 } },
          { tid: 'contract.promotionFund', type: 'text', title: '推广基金', options: { field: 'promotionFund', testData: '500.00', height: 16, fontSize: 10.5 } },
          { tid: 'contract.commissionRate', type: 'text', title: '提成比例(%)', options: { field: 'commissionRate', testData: '5', height: 16, fontSize: 10.5 } },
          { tid: 'contract.guaranteedAmount', type: 'text', title: '保底金额', options: { field: 'guaranteedAmount', testData: '8,000.00', height: 16, fontSize: 10.5 } },
          { tid: 'contract.salesCollectionMethod', type: 'text', title: '销售收缴方式', options: { field: 'salesCollectionMethod', testData: '统一收银', height: 16, fontSize: 10.5 } },
        ]),
        new hiprint.PrintElementTypeGroup('优惠与递增', [
          { tid: 'contract.rentFreePeriod', type: 'text', title: '免租期(月)', options: { field: 'rentFreePeriod', testData: '3', height: 16, fontSize: 10.5 } },
          { tid: 'contract.operationFreePeriod', type: 'text', title: '经营免租期(月)', options: { field: 'operationFreePeriod', testData: '1', height: 16, fontSize: 10.5 } },
          { tid: 'contract.annualIncreaseRate', type: 'text', title: '年递增率(%)', options: { field: 'annualIncreaseRate', testData: '5', height: 16, fontSize: 10.5 } },
          { tid: 'contract.increaseCycle', type: 'text', title: '递增周期(年)', options: { field: 'increaseCycle', testData: '1', height: 16, fontSize: 10.5 } },
        ]),
        new hiprint.PrintElementTypeGroup('押金与付款', [
          { tid: 'contract.depositAmount', type: 'text', title: '押金金额', options: { field: 'depositAmount', testData: '30,000.00', height: 16, fontSize: 10.5 } },
          { tid: 'contract.depositAmountCN', type: 'text', title: '押金大写', options: { field: 'depositAmountCN', testData: '叁万元整', height: 16, fontSize: 10.5 } },
          { tid: 'contract.depositMonths', type: 'text', title: '押金月数', options: { field: 'depositMonths', testData: '3', height: 16, fontSize: 10.5 } },
          { tid: 'contract.paymentMethod', type: 'text', title: '付款方式', options: { field: 'paymentMethod', testData: '月付', height: 16, fontSize: 10.5 } },
          { tid: 'contract.paymentCollectionType', type: 'text', title: '收款类型', options: { field: 'paymentCollectionType', testData: '对公转账', height: 16, fontSize: 10.5 } },
        ]),
        new hiprint.PrintElementTypeGroup('其他', [
          { tid: 'contract.specialTerms', type: 'text', title: '特殊约定', options: { field: 'specialTerms', testData: '特殊约定条款内容', height: 40, fontSize: 10.5 } },
          { tid: 'contract.totalPlanAmount', type: 'text', title: '费用计划合计', options: { field: 'totalPlanAmount', testData: '360,000.00', height: 16, fontSize: 10.5 } },
          { tid: 'contract.totalPlanAmountCN', type: 'text', title: '费用合计大写', options: { field: 'totalPlanAmountCN', testData: '叁拾陆万元整', height: 16, fontSize: 10.5 } },
        ]),
        new hiprint.PrintElementTypeGroup('费用计划表', [
          {
            tid: 'contract.paymentTable', type: 'table', title: '费用计划明细',
            options: {
              field: 'paymentPlans',
              fields: [
                { field: 'periodNum', text: '期数', width: 50 },
                { field: 'periodRange', text: '费用周期', width: 180 },
                { field: 'planAmount', text: '应付金额（元）', width: 120, align: 'right' },
                { field: 'dueDate', text: '付款日期', width: 100 },
              ]
            }
          }
        ]),
      ])
    }
  }
}
