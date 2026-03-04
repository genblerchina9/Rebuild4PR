/**
 * 装修通知打印模板 Provider - 定义可拖拽字段
 */
export function renovationProvider(hiprint) {
  return {
    addElementTypes(context) {
      context.addPrintElementTypes('renovationFields', [
        new hiprint.PrintElementTypeGroup('商户信息', [
          { tid: 'renovation.merchantName', type: 'text', title: '商户名称', options: { field: 'merchantName', testData: '示例商户有限公司', height: 16, fontSize: 10.5 } },
          { tid: 'renovation.contractNo', type: 'text', title: '合同编号', options: { field: 'contractNo', testData: 'HT-2026-001', height: 16, fontSize: 10.5 } },
          { tid: 'renovation.brandName', type: 'text', title: '品牌名称', options: { field: 'brandName', testData: '示例品牌', height: 16, fontSize: 10.5 } },
          { tid: 'renovation.shopName', type: 'text', title: '铺位位置', options: { field: 'shopName', testData: 'A栋1层101室', height: 16, fontSize: 10.5 } },
        ]),
        new hiprint.PrintElementTypeGroup('装修信息', [
          { tid: 'renovation.renovationTypeLabel', type: 'text', title: '装修类型', options: { field: 'renovationTypeLabel', testData: '标准装修', height: 16, fontSize: 10.5 } },
          { tid: 'renovation.renovationDescription', type: 'text', title: '装修方案', options: { field: 'renovationDescription', testData: '按设计图进行标准装修', height: 30, fontSize: 10.5 } },
          { tid: 'renovation.renovationBudget', type: 'text', title: '装修预算', options: { field: 'renovationBudget', testData: '50,000.00', height: 16, fontSize: 10.5 } },
          { tid: 'renovation.renovationCompany', type: 'text', title: '施工单位', options: { field: 'renovationCompany', testData: '示例装修工程公司', height: 16, fontSize: 10.5 } },
          { tid: 'renovation.constructionPermit', type: 'text', title: '施工许可号', options: { field: 'constructionPermit', testData: 'SG-2026-001', height: 16, fontSize: 10.5 } },
        ]),
        new hiprint.PrintElementTypeGroup('时间安排', [
          { tid: 'renovation.plannedStartDate', type: 'text', title: '计划开工日', options: { field: 'plannedStartDate', testData: '2026年01月15日', height: 16, fontSize: 10.5 } },
          { tid: 'renovation.plannedEndDate', type: 'text', title: '计划完工日', options: { field: 'plannedEndDate', testData: '2026年02月28日', height: 16, fontSize: 10.5 } },
          { tid: 'renovation.renovationPeriod', type: 'text', title: '装修周期', options: { field: 'renovationPeriod', testData: '2026年01月15日 至 2026年02月28日', height: 16, fontSize: 10.5 } },
        ]),
        new hiprint.PrintElementTypeGroup('联系方式', [
          { tid: 'renovation.merchantContact', type: 'text', title: '商户联系人', options: { field: 'merchantContact', testData: '张三', height: 16, fontSize: 10.5 } },
          { tid: 'renovation.merchantContactPhone', type: 'text', title: '商户电话', options: { field: 'merchantContactPhone', testData: '13800138000', height: 16, fontSize: 10.5 } },
          { tid: 'renovation.renovationManager', type: 'text', title: '装修负责人', options: { field: 'renovationManager', testData: '李四', height: 16, fontSize: 10.5 } },
          { tid: 'renovation.renovationManagerPhone', type: 'text', title: '负责人电话', options: { field: 'renovationManagerPhone', testData: '13900139000', height: 16, fontSize: 10.5 } },
        ]),
        new hiprint.PrintElementTypeGroup('其他', [
          { tid: 'renovation.remark', type: 'text', title: '备注', options: { field: 'remark', testData: '备注信息', height: 30, fontSize: 10.5 } },
        ]),
      ])
    }
  }
}
