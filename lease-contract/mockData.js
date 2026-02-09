// 租赁合同模拟数据
export const mockContractList = [
  {
    id: 1,
    CONT_NO: 'HT2024001',
    ORI_CONT_NO: 'SG2024001',
    SUPPLIER_NAME: '上海时尚服饰有限公司',
    CHANNEL_ID: '1',
    OU_ID_PUR: '1',
    OU_ID_SELL: '1',
    COMPANY_NAME: '上海商业管理有限公司',
    PUR_PERN_NAME: '李招商',
    CONT_PERN_NAME: '王合同',
    SHOP_TYPE: '专卖店',
    OU_NAME_SELL: '上海徐家汇销售部门',
    CHANNEL_NAME: '徐家汇店',
    OU_NAME: '上海采购部',
    CONT_START: '2024-01-01',
    CONT_END: '2024-12-31',
    RENOVATION_PERIOD_START: '2024-01-01',
    RENOVATION_PERIOD_END: '2024-01-31',
    OPENING_DATE: '2024-02-01',
    DELIVERY_DATE: '2024-01-15',
    OUTPUT_TAX: '13',
    FREE_RENT_TYPE: '装修期免租',
    SALE_CALIBER: '1',
    UNIFIED_CASHIER: true,
    REFUND_DAY: '10',
    MONTH_END_SWITCH: false,
    ACCOUNT_METH: '5',
    ACCOUNT_METH_NAME: '租赁',
    STATUS: 0,
    STATUS_NAME: '未审核',
    LEASE_AREA: '120.5',
    PM_AREA: '125.8',
    INPUT_DATE: '2024-01-15',
    INPUT_PERSON: '张三',
    AUDIT_DATE: '',
    AUDIT_PERSON: '',
    BrandID: 'BRAND001',
    CommoCode: 'COMM001'
  },
  {
    id: 2,
    CONT_NO: 'HT2024002',
    ORI_CONT_NO: 'SG2024002',
    SUPPLIER_NAME: '北京美食餐饮连锁店',
    CHANNEL_ID: '2',
    OU_ID_PUR: '2',
    OU_ID_SELL: '2',
    COMPANY_NAME: '北京商业地产有限公司',
    PUR_PERN_NAME: '张招商',
    CONT_PERN_NAME: '赵合同',
    SHOP_TYPE: '餐饮店',
    OU_NAME_SELL: '北京朝阳销售部门',
    CHANNEL_NAME: '朝阳店',
    OU_NAME: '北京采购部',
    CONT_START: '2024-02-01',
    CONT_END: '2024-12-31',
    RENOVATION_PERIOD_START: '2024-02-01',
    RENOVATION_PERIOD_END: '2024-02-28',
    OPENING_DATE: '2024-03-01',
    DELIVERY_DATE: '2024-02-15',
    OUTPUT_TAX: '6',
    FREE_RENT_TYPE: '开业优惠',
    SALE_CALIBER: '2',
    UNIFIED_CASHIER: false,
    REFUND_DAY: '15',
    MONTH_END_SWITCH: true,
    ACCOUNT_METH: '3',
    ACCOUNT_METH_NAME: '联营',
    STATUS: 1,
    STATUS_NAME: '待启动',
    LEASE_AREA: '85.2',
    PM_AREA: '88.0',
    INPUT_DATE: '2024-02-10',
    INPUT_PERSON: '李四',
    AUDIT_DATE: '2024-02-15',
    AUDIT_PERSON: '王五',
    BrandID: 'BRAND002',
    CommoCode: 'COMM002'
  },
  {
    id: 3,
    CONT_NO: 'HT2024003',
    ORI_CONT_NO: 'SG2024003',
    SUPPLIER_NAME: '广州电子科技有限公司',
    CHANNEL_ID: '3',
    OU_ID_PUR: '3',
    OU_ID_SELL: '3',
    COMPANY_NAME: '广州商业投资有限公司',
    PUR_PERN_NAME: '陈招商',
    CONT_PERN_NAME: '孙合同',
    SHOP_TYPE: '数码店',
    OU_NAME_SELL: '广州天河销售部门',
    CHANNEL_NAME: '天河店',
    OU_NAME: '广州采购部',
    CONT_START: '2024-03-01',
    CONT_END: '2024-12-31',
    RENOVATION_PERIOD_START: '2024-03-01',
    RENOVATION_PERIOD_END: '2024-03-31',
    OPENING_DATE: '2024-04-01',
    DELIVERY_DATE: '2024-03-15',
    OUTPUT_TAX: '13',
    FREE_RENT_TYPE: '季度免租',
    SALE_CALIBER: '3',
    UNIFIED_CASHIER: true,
    REFUND_DAY: '5',
    MONTH_END_SWITCH: false,
    ACCOUNT_METH: '0',
    ACCOUNT_METH_NAME: '经销',
    STATUS: 3,
    STATUS_NAME: '正常',
    LEASE_AREA: '200.0',
    PM_AREA: '205.5',
    INPUT_DATE: '2024-03-05',
    INPUT_PERSON: '赵六',
    AUDIT_DATE: '2024-03-10',
    AUDIT_PERSON: '孙七',
    BrandID: 'BRAND003',
    CommoCode: 'COMM003'
  }
]

// 部门数据
export const mockDeptList = [
  { ID: '1', NAME: '上海采购部' },
  { ID: '2', NAME: '北京采购部' },
  { ID: '3', NAME: '广州采购部' },
  { ID: '4', NAME: '深圳采购部' }
]

// 项目/门店数据
export const mockProjectList = [
  { ID: '1', NAME: '徐家汇店', CODE: 'XJH001' },
  { ID: '2', NAME: '朝阳店', CODE: 'CY001' },
  { ID: '3', NAME: '天河店', CODE: 'TH001' },
  { ID: '4', NAME: '南山店', CODE: 'NS001' }
]

// 销售部门数据
export const mockSellDeptList = [
  { ID: '1', NAME: '上海徐家汇销售部门' },
  { ID: '2', NAME: '北京朝阳销售部门' },
  { ID: '3', NAME: '广州天河销售部门' },
  { ID: '4', NAME: '深圳南山销售部门' }
]

// 签约公司数据
export const mockCompanyList = [
  { ID: '1', NAME: '上海商业管理有限公司' },
  { ID: '2', NAME: '北京商业地产有限公司' },
  { ID: '3', NAME: '广州商业投资有限公司' }
]

// 品牌信息
export const mockBrandInfo = {
  brandName: '时尚服饰',
  brandCode: 'BRAND001',
  brandLevel: 'A级',
  brandType: '服装类'
}

// 业态信息
export const mockBusinessInfo = {
  businessType: '零售',
  businessCategory: '服装鞋帽',
  businessLevel: '主力店'
}

// 商品分类信息
export const mockCategoryInfo = {
  categoryCode: 'CAT001',
  categoryName: '女装',
  parentCategory: '服装',
  level: '二级分类'
}

// 铺位信息
export const mockShopInfo = {
  shopCode: 'SHOP001',
  shopName: 'A区1楼001号',
  floor: '1F',
  area: 'A区',
  position: '主通道'
}

// 商铺信息
export const mockStoreInfo = {
  storeCode: 'STORE001',
  storeName: '时尚女装店',
  storeType: '专卖店',
  openingHours: '10:00-22:00'
}

// 权益物分摊数据
export const mockEquityData = [
  {
    equityType: null, // 权益物类型ID，从BenefitType接口获取
    dealType: '0',
    minDiscount: '0.8',
    maxDiscount: '0.95',
    shareRatio: '50'
  }
]

// 保证金数据
export const mockDepositData = [
  {
    depositItem: null, // 保证金项目ID，从Charging_Item接口获取
    depositItemName: '', // 保证金项目名称，用于显示
    chargeMethod: '1',
    chargeAmount: '50000',
    returnTime: '2024-12-31'
  }
]

// 收费项目数据
export const mockChargeItemData = [
  {
    chargeItem: '电费',
    startDate: '2024-01-01',
    endDate: '2024-12-31',
    chargeMethod: '1',
    chargeType: '2',
    unitPrice: '1.2',
    chargeAmount: '0',
    chargeRule: '1',
    lateRule: '1',
    deductionRate: '0',
    deductionLimit: '0'
  }
]

// 支付方式收费项目数据
export const mockPaymentData = [
  {
    chargeAllocType: null, // 收费分摊类型ID，从ChargingAllocationType接口获取
    chargeItem: '用电分摊',
    chargeMethod: '1',
    lateRule: '1',
    apportionPct: '100'
  }
]

// 免租期间数据
export const mockFreeRentPeriods = [
  {
    startDate: '2024-01-01',
    endDate: '2024-01-31',
    reason: '装修期免租',
    remark: '首月装修期间免租'
  }
]

// 特殊条款数据
export const mockSpecialClauses = [
  {
    title: '装修条款',
    content: '商户需在合同生效后30天内完成装修，装修方案需经甲方同意。'
  },
  {
    title: '营业时间',
    content: '商户营业时间为每日10:00-22:00，节假日可延长至23:00。'
  }
]

// 附件数据
export const mockAttachments = [
  {
    name: '营业执照.pdf',
    url: '/files/license.pdf',
    size: '2.5MB',
    uploadTime: '2024-01-15 10:30:00'
  },
  {
    name: '法人身份证.jpg',
    url: '/files/id_card.jpg',
    size: '1.2MB',
    uploadTime: '2024-01-15 10:32:00'
  }
]

// 合同约定数据
export const mockAgreementData = {
  penaltyRate: '0.05',
  terminationDays: '30',
  renewalPriority: '是',
  sublettingRight: '否',
  remark: '其他约定事项'
}

// 商品销售码数据（SKU列表）
export const mockSkuList = [
  {
    SKU_CODE: 'SKU001',
    SKU_NAME: '春季女装连衣裙',
    RP: '299.00',
    SETTLEMENT_RATE: '15%',
    STATUS: 1,
    STATUS_NAME: '正常'
  },
  {
    SKU_CODE: 'SKU002',
    SKU_NAME: '夏季休闲T恤',
    RP: '89.00',
    SETTLEMENT_RATE: '12%',
    STATUS: 1,
    STATUS_NAME: '正常'
  },
  {
    SKU_CODE: 'SKU003',
    SKU_NAME: '秋季风衣外套',
    RP: '599.00',
    SETTLEMENT_RATE: '18%',
    STATUS: 1,
    STATUS_NAME: '正常'
  },
  {
    SKU_CODE: 'SKU004',
    SKU_NAME: '冬季羽绒服',
    RP: '899.00',
    SETTLEMENT_RATE: '20%',
    STATUS: 2,
    STATUS_NAME: '停用'
  },
  {
    SKU_CODE: 'SKU005',
    SKU_NAME: '时尚牛仔裤',
    RP: '199.00',
    SETTLEMENT_RATE: '14%',
    STATUS: 1,
    STATUS_NAME: '正常'
  }
]

// 商铺信息列表（shopInfoList）
export const mockShopInfoList = [
  {
    SHOP_CODE: 'A001',
    SHOP_NAME: 'A区时尚女装店',
    SHOP_AREA: 120.5,
    SHOPID: 'SHOP_001',
    SHOP_ID: 'SHOP_001'
  }
]

// 铺位信息列表（unitInfos）
export const mockUnitInfos = [
  {
    CODE: 'A001',
    NAME: 'A区1楼001号',
    USE_AREA: 120.5,
    UNIT_ID: 'UNIT_001',
    BELONGARCH: '1'
  }
]

// 品牌信息列表（brandInfos）
export const mockBrandInfos = [
  {
    BRAND: 'BRAND001',
    BRAND_NAME: '时尚女装',
    BJ_MAIN: 1 // 主营品牌
  }
]

// 业态信息列表（formatInfos）
export const mockFormatInfos = [
  {
    CATEGORY: 'CAT001',
    CATEGROY_NAME: '服装鞋帽'
  }
] 