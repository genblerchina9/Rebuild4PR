/**
 * 招商政策 - 动态字段组模板定义
 *
 * 每个字段组包含：
 * - key: 字段组标识（与 base_asset_type.policy_field_groups 中的值对应）
 * - title: 字段组标题
 * - fields: 字段定义数组
 *   - prop: 对应后端实体字段名（camelCase）
 *   - label: 字段中文标签
 *   - type: 表单控件类型 (input|number|select|date|textarea|switch)
 *   - required: 是否必填
 *   - span: el-col span (默认12)
 *   - options: select 类型的选项数组 [{ label, value }]
 *   - unit: 单位后缀文字
 *   - min/max: 数字范围
 *   - placeholder: 占位文字
 *   - precision: 小数精度
 *   - rows: textarea行数
 *   - isExtAttr: 是否存储在 ext_attributes JSON 中
 */

// ========== 字段组定义 ==========

export const FIELD_GROUPS = {
  // 1. 基本信息 — 全部资源类型共用
  basic: {
    key: 'basic',
    title: '基本信息',
    fields: [
      { prop: 'policyName', label: '政策名称', type: 'input', required: true, span: 12, placeholder: '请输入政策名称' },
      { prop: 'policyType', label: '政策类型', type: 'select', required: true, span: 12,
        options: [
          { label: '租金策略', value: 'RENT' },
          { label: '促销策略', value: 'PROMOTION' },
          { label: '其他', value: 'OTHER' }
        ]
      },
      { prop: 'effectiveDate', label: '生效日期', type: 'date', span: 12, placeholder: '请选择生效日期' },
      { prop: 'expiryDate', label: '失效日期', type: 'date', span: 12, placeholder: '请选择失效日期' },
      { prop: 'status', label: '状态', type: 'select', span: 12,
        options: [
          { label: '启用', value: 1 },
          { label: '停用', value: 0 }
        ]
      },
      { prop: 'sortOrder', label: '排序', type: 'number', span: 12, min: 0, placeholder: '0' },
      { prop: 'remark', label: '备注', type: 'textarea', span: 24, rows: 2, placeholder: '请输入备注' }
    ]
  },

  // 2. 租金策略 — 铺位
  rent: {
    key: 'rent',
    title: '租金策略',
    fields: [
      { prop: 'rentCalculation', label: '计租方式', type: 'select', required: true, span: 12,
        options: [
          { label: '固定租金', value: 'FIXED' },
          { label: '扣点', value: 'COMMISSION' },
          { label: '保底取高', value: 'GUARANTEED_HIGHER' },
          { label: '固定+超额', value: 'FIXED_PLUS_EXCESS' }
        ]
      },
      { prop: 'standardRent', label: '标准租金', type: 'number', span: 12, unit: '元/月/㎡', min: 0, precision: 2, placeholder: '0.00' },
      { prop: 'minRent', label: '最低租金', type: 'number', span: 12, unit: '元/月/㎡', min: 0, precision: 2, placeholder: '0.00' },
      { prop: 'maxRent', label: '最高租金', type: 'number', span: 12, unit: '元/月/㎡', min: 0, precision: 2, placeholder: '0.00' },
      { prop: 'commissionRate', label: '扣点比例', type: 'number', span: 12, unit: '%', min: 0, max: 100, precision: 2, placeholder: '0.00' },
      { prop: 'guaranteedAmount', label: '保底金额', type: 'number', span: 12, unit: '元/月', min: 0, precision: 2, placeholder: '0.00' },
      { prop: 'excessThreshold', label: '超额起算额', type: 'number', span: 12, unit: '元/月', min: 0, precision: 2, placeholder: '0.00' }
    ]
  },

  // 3. 简化租金 — 仓库
  rent_simple: {
    key: 'rent_simple',
    title: '租金设置',
    fields: [
      { prop: 'standardRent', label: '标准租金', type: 'number', span: 12, unit: '元/月/㎡', min: 0, precision: 2, placeholder: '0.00' },
      { prop: 'minRent', label: '最低租金', type: 'number', span: 12, unit: '元/月/㎡', min: 0, precision: 2, placeholder: '0.00' },
      { prop: 'maxRent', label: '最高租金', type: 'number', span: 12, unit: '元/月/㎡', min: 0, precision: 2, placeholder: '0.00' }
    ]
  },

  // 4. 物管费用 — 铺位、仓库
  management: {
    key: 'management',
    title: '物管费用',
    fields: [
      { prop: 'managementFee', label: '物业管理费', type: 'number', span: 12, unit: '元/月/㎡', min: 0, precision: 2, placeholder: '0.00' },
      { prop: 'promotionFund', label: '推广基金', type: 'number', span: 12, unit: '元/月', min: 0, precision: 2, placeholder: '0.00' }
    ]
  },

  // 5. 合同期限 — 铺位、仓库
  lease_term: {
    key: 'lease_term',
    title: '合同期限',
    fields: [
      { prop: 'minLeaseYears', label: '最短合同年限', type: 'number', span: 12, unit: '年', min: 1, placeholder: '1' },
      { prop: 'maxLeaseYears', label: '最长合同年限', type: 'number', span: 12, unit: '年', min: 1, placeholder: '10' },
      { prop: 'paymentMethod', label: '付款方式', type: 'select', span: 12,
        options: [
          { label: '月付', value: 'MONTHLY' },
          { label: '季付', value: 'QUARTERLY' },
          { label: '半年付', value: 'SEMI_ANNUAL' },
          { label: '年付', value: 'YEARLY' }
        ]
      },
      { prop: 'depositMonths', label: '保证金月数', type: 'number', span: 12, unit: '月', min: 0, placeholder: '3' }
    ]
  },

  // 6. 简化期限 — 共享空间、车位
  lease_term_simple: {
    key: 'lease_term_simple',
    title: '租期设置',
    fields: [
      { prop: 'minRentalPeriod', label: '最短租期', type: 'number', span: 12, unit: '天', min: 1, placeholder: '1' },
      { prop: 'maxRentalPeriod', label: '最长租期', type: 'number', span: 12, unit: '天', min: 1, placeholder: '365' },
      { prop: 'depositMonths', label: '保证金月数', type: 'number', span: 12, unit: '月', min: 0, placeholder: '1' },
      { prop: 'paymentMethod', label: '付款方式', type: 'select', span: 12,
        options: [
          { label: '月付', value: 'MONTHLY' },
          { label: '季付', value: 'QUARTERLY' },
          { label: '年付', value: 'YEARLY' }
        ]
      }
    ]
  },

  // 7. 优惠激励 — 铺位
  incentive: {
    key: 'incentive',
    title: '优惠激励',
    fields: [
      { prop: 'rentFreePeriod', label: '装修免租期', type: 'number', span: 12, unit: '月', min: 0, placeholder: '0' },
      { prop: 'operationFreePeriod', label: '经营免租期', type: 'number', span: 12, unit: '月', min: 0, placeholder: '0' },
      { prop: 'decorationPeriod', label: '装修期', type: 'number', span: 12, unit: '月', min: 0, placeholder: '0' },
      { prop: 'decorationSubsidy', label: '装修补贴', type: 'number', span: 12, unit: '元', min: 0, precision: 2, placeholder: '0.00' }
    ]
  },

  // 8. 简化优惠 — 广告/场地/停车/仓库
  incentive_simple: {
    key: 'incentive_simple',
    title: '优惠设置',
    fields: [
      { prop: 'rentFreePeriod', label: '免租期', type: 'number', span: 12, unit: '月', min: 0, placeholder: '0' },
      { prop: 'depositMonths', label: '保证金月数', type: 'number', span: 12, unit: '月', min: 0, placeholder: '1' }
    ]
  },

  // 9. 租金递增 — 铺位
  increment: {
    key: 'increment',
    title: '租金递增',
    fields: [
      { prop: 'annualIncreaseRate', label: '年递增率', type: 'number', span: 12, unit: '%', min: 0, max: 100, precision: 2, placeholder: '0.00' },
      { prop: 'increaseCycle', label: '递增周期', type: 'number', span: 12, unit: '年', min: 1, placeholder: '1' }
    ]
  },

  // 10. 系数设置 — 铺位
  coefficient: {
    key: 'coefficient',
    title: '系数设置',
    fields: [
      { prop: 'floorCoefficient', label: '楼层系数', type: 'number', span: 8, min: 0, precision: 2, placeholder: '1.00' },
      { prop: 'positionCoefficient', label: '位置系数', type: 'number', span: 8, min: 0, precision: 2, placeholder: '1.00' },
      { prop: 'rentAreaType', label: '计租面积类型', type: 'select', span: 8,
        options: [
          { label: '建筑面积', value: 'BUILDING' },
          { label: '使用面积', value: 'USABLE' }
        ]
      }
    ]
  },

  // 11. 品牌要求 — 铺位
  brand: {
    key: 'brand',
    title: '品牌要求',
    fields: [
      { prop: 'brandLevelRequirement', label: '品牌等级', type: 'select', span: 12,
        options: [
          { label: '国际一线', value: 'INTERNATIONAL_TOP' },
          { label: '国际二线', value: 'INTERNATIONAL_SECOND' },
          { label: '国内一线', value: 'NATIONAL_TOP' },
          { label: '国内二线', value: 'NATIONAL_SECOND' },
          { label: '区域品牌', value: 'REGIONAL' },
          { label: '不限', value: 'ANY' }
        ]
      },
      { prop: 'preferredBrands', label: '首选品牌', type: 'textarea', span: 24, rows: 2, placeholder: '请输入首选品牌，多个用逗号分隔' },
      { prop: 'alternativeBrands', label: '备选品牌', type: 'textarea', span: 24, rows: 2, placeholder: '请输入备选品牌，多个用逗号分隔' }
    ]
  },

  // 12. 经营要求 — 铺位
  operation: {
    key: 'operation',
    title: '经营要求',
    fields: [
      { prop: 'minTurnover', label: '最低营业额', type: 'number', span: 12, unit: '元/月', min: 0, precision: 2, placeholder: '0.00' },
      { prop: 'minEfficiency', label: '最低坪效', type: 'number', span: 12, unit: '元/㎡/月', min: 0, precision: 2, placeholder: '0.00' },
      { prop: 'operationHours', label: '经营时间', type: 'input', span: 12, placeholder: '如: 10:00-22:00' },
      { prop: 'exclusivityClause', label: '排他条款', type: 'textarea', span: 24, rows: 3, placeholder: '请输入排他条款' }
    ]
  },

  // 13. 业态布局 — 铺位
  layout: {
    key: 'layout',
    title: '业态布局',
    fields: [
      { prop: 'businessTypeId', label: '业态', type: 'number', span: 12, placeholder: '业态ID' },
      { prop: 'layoutRequirements', label: '布局要求', type: 'textarea', span: 24, rows: 2, placeholder: '请输入业态布局要求' },
      { prop: 'otherConditions', label: '其他条件', type: 'textarea', span: 24, rows: 2, placeholder: '请输入其他条件' }
    ]
  },

  // 14. 计费策略 — 广告/场地/车位
  billing: {
    key: 'billing',
    title: '计费策略',
    fields: [
      { prop: 'billingCycle', label: '计费周期', type: 'select', required: true, span: 12,
        options: [
          { label: '按天', value: 'DAY' },
          { label: '按周', value: 'WEEK' },
          { label: '按月', value: 'MONTH' },
          { label: '按年', value: 'YEAR' },
          { label: '按场次', value: 'SESSION' }
        ]
      },
      { prop: 'standardRent', label: '标准单价', type: 'number', span: 12, unit: '元', min: 0, precision: 2, placeholder: '0.00' },
      { prop: 'minRent', label: '最低单价', type: 'number', span: 12, unit: '元', min: 0, precision: 2, placeholder: '0.00' },
      { prop: 'maxRent', label: '最高单价', type: 'number', span: 12, unit: '元', min: 0, precision: 2, placeholder: '0.00' },
      { prop: 'minRentalPeriod', label: '最短租期', type: 'number', span: 12, unit: '天', min: 1, placeholder: '1' },
      { prop: 'maxRentalPeriod', label: '最长租期', type: 'number', span: 12, unit: '天', min: 1, placeholder: '365' }
    ]
  },

  // 15. 限制条件 — 广告/场地
  restriction: {
    key: 'restriction',
    title: '限制条件',
    fields: [
      { prop: 'industryRestriction', label: '行业限制', type: 'textarea', span: 24, rows: 2, placeholder: '如: 禁止烟草、酒类广告', isExtAttr: true },
      { prop: 'priorityRules', label: '优先规则', type: 'textarea', span: 24, rows: 2, placeholder: '如: 长期租户优先', isExtAttr: true },
      { prop: 'allowedCategories', label: '允许品类', type: 'textarea', span: 24, rows: 2, placeholder: '如: 餐饮、零售、生活服务', isExtAttr: true },
      { prop: 'safetyRequirements', label: '安全要求', type: 'textarea', span: 24, rows: 2, placeholder: '如: 防火等级要求', isExtAttr: true }
    ]
  },

  // 16. 简化限制 — 停车/仓库
  restriction_simple: {
    key: 'restriction_simple',
    title: '限制条件',
    fields: [
      { prop: 'usagePermission', label: '用途许可', type: 'textarea', span: 24, rows: 2, placeholder: '如: 仅限存储非危险品', isExtAttr: true },
      { prop: 'restrictions', label: '限制说明', type: 'textarea', span: 24, rows: 2, placeholder: '如: 24小时出入限制', isExtAttr: true }
    ]
  }
}

/**
 * 根据字段组key列表获取字段组定义
 * @param {string[]} groupKeys - 字段组key数组，如 ['basic', 'rent', 'brand']
 * @returns {Object[]} 匹配的字段组定义数组
 */
export function getFieldGroupsByKeys(groupKeys) {
  if (!groupKeys || !Array.isArray(groupKeys)) return []
  return groupKeys
    .map(key => FIELD_GROUPS[key])
    .filter(group => group != null)
}

/**
 * 从字段组定义中提取所有字段的prop列表
 * @param {Object[]} groups - 字段组定义数组
 * @returns {string[]} prop名称列表
 */
export function getAllFieldProps(groups) {
  const props = []
  for (const group of groups) {
    for (const field of group.fields) {
      props.push(field.prop)
    }
  }
  return props
}

/**
 * 获取所有 extAttr 类型的字段prop
 * @param {Object[]} groups - 字段组定义数组
 * @returns {string[]} 属于 ext_attributes 的字段prop列表
 */
export function getExtAttrFields(groups) {
  const extFields = []
  for (const group of groups) {
    for (const field of group.fields) {
      if (field.isExtAttr) {
        extFields.push(field.prop)
      }
    }
  }
  return extFields
}

export default FIELD_GROUPS
