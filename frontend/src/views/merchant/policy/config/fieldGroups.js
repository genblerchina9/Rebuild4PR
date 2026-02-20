/**
 * 招商政策 - 动态字段组模板定义（i18n 版本）
 *
 * 所有 title / label / unit / placeholder / options.label 均使用 i18n key 字符串，
 * 消费组件（DynamicFieldGroup.vue）在渲染时通过 t(key) 解析为对应语言文本。
 *
 * 字段组结构：
 * - key: 字段组标识（与 base_asset_type.policy_field_groups 中的值对应）
 * - title: 字段组标题 (i18n key)
 * - fields: 字段定义数组
 *   - prop: 对应后端实体字段名（camelCase）
 *   - label: 字段标签 (i18n key)
 *   - type: 表单控件类型 (input|number|select|date|textarea|switch)
 *   - required: 是否必填
 *   - span: el-col span (默认12)
 *   - options: select 类型的选项数组 [{ label: i18n key, value }]
 *   - unit: 单位后缀 (i18n key)
 *   - min/max: 数字范围
 *   - placeholder: 占位文字 (i18n key 或纯数字文本)
 *   - precision: 小数精度
 *   - rows: textarea行数
 *   - isExtAttr: 是否存储在 ext_attributes JSON 中
 */

// ========== 字段组定义 ==========

export const FIELD_GROUPS = {
  // 1. 基本信息 — 全部资源类型共用
  basic: {
    key: 'basic',
    title: 'merchant.policy.fg.groupBasic',
    fields: [
      { prop: 'policyName', label: 'merchant.policy.fg.policyName', type: 'input', required: true, span: 12, placeholder: 'merchant.policy.fg.phPolicyName' },
      { prop: 'policyType', label: 'merchant.policy.fg.policyType', type: 'select', required: true, span: 12,
        options: [
          { label: 'merchant.policy.fg.optRentStrategy', value: 'RENT' },
          { label: 'merchant.policy.fg.optPromotionStrategy', value: 'PROMOTION' },
          { label: 'merchant.policy.fg.optOther', value: 'OTHER' }
        ]
      },
      { prop: 'effectiveDate', label: 'merchant.policy.fg.effectiveDate', type: 'date', span: 12, placeholder: 'merchant.policy.fg.phEffectiveDate' },
      { prop: 'expiryDate', label: 'merchant.policy.fg.expiryDate', type: 'date', span: 12, placeholder: 'merchant.policy.fg.phExpiryDate' },
      { prop: 'status', label: 'common.status', type: 'select', span: 12,
        options: [
          { label: 'common.enable', value: 1 },
          { label: 'common.disable', value: 0 }
        ]
      },
      { prop: 'sortOrder', label: 'common.sort', type: 'number', span: 12, min: 0, placeholder: '0' },
      { prop: 'remark', label: 'common.remark', type: 'textarea', span: 24, rows: 2, placeholder: 'common.remarkPlaceholder' }
    ]
  },

  // 2. 租金策略 — 铺位
  rent: {
    key: 'rent',
    title: 'merchant.policy.fg.groupRent',
    fields: [
      { prop: 'rentCalculation', label: 'merchant.policy.fg.rentCalculation', type: 'select', required: true, span: 12,
        options: [
          { label: 'merchant.policy.fg.optRentFixed', value: 'FIXED' },
          { label: 'merchant.policy.fg.optRentCommission', value: 'COMMISSION' },
          { label: 'merchant.policy.fg.optRentGuaranteed', value: 'GUARANTEED_HIGHER' },
          { label: 'merchant.policy.fg.optRentFixedPlusExcess', value: 'FIXED_PLUS_EXCESS' }
        ]
      },
      { prop: 'standardRent', label: 'merchant.policy.fg.standardRent', type: 'number', span: 12, unit: 'merchant.policy.fg.unitYuanSqmMonth', min: 0, precision: 2, placeholder: '0.00' },
      { prop: 'minRent', label: 'merchant.policy.fg.minRent', type: 'number', span: 12, unit: 'merchant.policy.fg.unitYuanSqmMonth', min: 0, precision: 2, placeholder: '0.00' },
      { prop: 'maxRent', label: 'merchant.policy.fg.maxRent', type: 'number', span: 12, unit: 'merchant.policy.fg.unitYuanSqmMonth', min: 0, precision: 2, placeholder: '0.00' },
      { prop: 'commissionRate', label: 'merchant.policy.fg.commissionRate', type: 'number', span: 12, unit: 'merchant.policy.fg.unitPercent', min: 0, max: 100, precision: 2, placeholder: '0.00' },
      { prop: 'guaranteedAmount', label: 'merchant.policy.fg.guaranteedAmount', type: 'number', span: 12, unit: 'merchant.policy.fg.unitYuanMonth', min: 0, precision: 2, placeholder: '0.00' },
      { prop: 'excessThreshold', label: 'merchant.policy.fg.excessThreshold', type: 'number', span: 12, unit: 'merchant.policy.fg.unitYuanMonth', min: 0, precision: 2, placeholder: '0.00' }
    ]
  },

  // 3. 简化租金 — 仓库
  rent_simple: {
    key: 'rent_simple',
    title: 'merchant.policy.fg.groupRentSimple',
    fields: [
      { prop: 'standardRent', label: 'merchant.policy.fg.standardRent', type: 'number', span: 12, unit: 'merchant.policy.fg.unitYuanSqmMonth', min: 0, precision: 2, placeholder: '0.00' },
      { prop: 'minRent', label: 'merchant.policy.fg.minRent', type: 'number', span: 12, unit: 'merchant.policy.fg.unitYuanSqmMonth', min: 0, precision: 2, placeholder: '0.00' },
      { prop: 'maxRent', label: 'merchant.policy.fg.maxRent', type: 'number', span: 12, unit: 'merchant.policy.fg.unitYuanSqmMonth', min: 0, precision: 2, placeholder: '0.00' }
    ]
  },

  // 4. 物管费用 — 铺位、仓库
  management: {
    key: 'management',
    title: 'merchant.policy.fg.groupManagement',
    fields: [
      { prop: 'managementFee', label: 'merchant.policy.fg.managementFee', type: 'number', span: 12, unit: 'merchant.policy.fg.unitYuanSqmMonth', min: 0, precision: 2, placeholder: '0.00' },
      { prop: 'promotionFund', label: 'merchant.policy.fg.promotionFund', type: 'number', span: 12, unit: 'merchant.policy.fg.unitYuanMonth', min: 0, precision: 2, placeholder: '0.00' }
    ]
  },

  // 5. 合同期限 — 铺位、仓库
  lease_term: {
    key: 'lease_term',
    title: 'merchant.policy.fg.groupLeaseTerm',
    fields: [
      { prop: 'minLeaseYears', label: 'merchant.policy.fg.minLeaseYears', type: 'number', span: 12, unit: 'merchant.policy.fg.unitYear', min: 1, placeholder: '1' },
      { prop: 'maxLeaseYears', label: 'merchant.policy.fg.maxLeaseYears', type: 'number', span: 12, unit: 'merchant.policy.fg.unitYear', min: 1, placeholder: '10' },
      { prop: 'paymentMethod', label: 'merchant.policy.fg.paymentMethod', type: 'select', span: 12,
        options: [
          { label: 'merchant.policy.fg.optPayMonthly', value: 'MONTHLY' },
          { label: 'merchant.policy.fg.optPayQuarterly', value: 'QUARTERLY' },
          { label: 'merchant.policy.fg.optPaySemiAnnual', value: 'SEMI_ANNUAL' },
          { label: 'merchant.policy.fg.optPayYearly', value: 'YEARLY' }
        ]
      },
      { prop: 'depositMonths', label: 'merchant.policy.fg.depositMonths', type: 'number', span: 12, unit: 'merchant.policy.fg.unitMonth', min: 0, placeholder: '3' }
    ]
  },

  // 6. 简化期限 — 共享空间、车位
  lease_term_simple: {
    key: 'lease_term_simple',
    title: 'merchant.policy.fg.groupLeaseTermSimple',
    fields: [
      { prop: 'minRentalPeriod', label: 'merchant.policy.fg.minRentalPeriod', type: 'number', span: 12, unit: 'merchant.policy.fg.unitDay', min: 1, placeholder: '1' },
      { prop: 'maxRentalPeriod', label: 'merchant.policy.fg.maxRentalPeriod', type: 'number', span: 12, unit: 'merchant.policy.fg.unitDay', min: 1, placeholder: '365' },
      { prop: 'depositMonths', label: 'merchant.policy.fg.depositMonths', type: 'number', span: 12, unit: 'merchant.policy.fg.unitMonth', min: 0, placeholder: '1' },
      { prop: 'paymentMethod', label: 'merchant.policy.fg.paymentMethod', type: 'select', span: 12,
        options: [
          { label: 'merchant.policy.fg.optPayMonthly', value: 'MONTHLY' },
          { label: 'merchant.policy.fg.optPayQuarterly', value: 'QUARTERLY' },
          { label: 'merchant.policy.fg.optPayYearly', value: 'YEARLY' }
        ]
      }
    ]
  },

  // 7. 优惠激励 — 铺位
  incentive: {
    key: 'incentive',
    title: 'merchant.policy.fg.groupIncentive',
    fields: [
      { prop: 'rentFreePeriod', label: 'merchant.policy.fg.rentFreePeriod', type: 'number', span: 12, unit: 'merchant.policy.fg.unitMonth', min: 0, placeholder: '0' },
      { prop: 'operationFreePeriod', label: 'merchant.policy.fg.operationFreePeriod', type: 'number', span: 12, unit: 'merchant.policy.fg.unitMonth', min: 0, placeholder: '0' },
      { prop: 'decorationPeriod', label: 'merchant.policy.fg.decorationPeriod', type: 'number', span: 12, unit: 'merchant.policy.fg.unitMonth', min: 0, placeholder: '0' },
      { prop: 'decorationSubsidy', label: 'merchant.policy.fg.decorationSubsidy', type: 'number', span: 12, unit: 'merchant.policy.fg.unitYuan', min: 0, precision: 2, placeholder: '0.00' }
    ]
  },

  // 8. 简化优惠 — 广告/场地/停车/仓库
  incentive_simple: {
    key: 'incentive_simple',
    title: 'merchant.policy.fg.groupIncentiveSimple',
    fields: [
      { prop: 'rentFreePeriod', label: 'merchant.policy.fg.freePeriod', type: 'number', span: 12, unit: 'merchant.policy.fg.unitMonth', min: 0, placeholder: '0' },
      { prop: 'depositMonths', label: 'merchant.policy.fg.depositMonths', type: 'number', span: 12, unit: 'merchant.policy.fg.unitMonth', min: 0, placeholder: '1' }
    ]
  },

  // 9. 租金递增 — 铺位
  increment: {
    key: 'increment',
    title: 'merchant.policy.fg.groupIncrement',
    fields: [
      { prop: 'annualIncreaseRate', label: 'merchant.policy.fg.annualIncreaseRate', type: 'number', span: 12, unit: 'merchant.policy.fg.unitPercent', min: 0, max: 100, precision: 2, placeholder: '0.00' },
      { prop: 'increaseCycle', label: 'merchant.policy.fg.increaseCycle', type: 'number', span: 12, unit: 'merchant.policy.fg.unitYear', min: 1, placeholder: '1' }
    ]
  },

  // 10. 系数设置 — 铺位
  coefficient: {
    key: 'coefficient',
    title: 'merchant.policy.fg.groupCoefficient',
    fields: [
      { prop: 'floorCoefficient', label: 'merchant.policy.fg.floorCoefficient', type: 'number', span: 8, min: 0, precision: 2, placeholder: '1.00' },
      { prop: 'positionCoefficient', label: 'merchant.policy.fg.positionCoefficient', type: 'number', span: 8, min: 0, precision: 2, placeholder: '1.00' },
      { prop: 'rentAreaType', label: 'merchant.policy.fg.rentAreaType', type: 'select', span: 8,
        options: [
          { label: 'merchant.policy.fg.optAreaBuilding', value: 'BUILDING' },
          { label: 'merchant.policy.fg.optAreaUsable', value: 'USABLE' }
        ]
      }
    ]
  },

  // 11. 品牌要求 — 铺位
  brand: {
    key: 'brand',
    title: 'merchant.policy.fg.groupBrand',
    fields: [
      { prop: 'brandLevelRequirement', label: 'merchant.policy.fg.brandLevel', type: 'select', span: 12,
        options: [
          { label: 'merchant.policy.fg.optBrandIntlTop', value: 'INTERNATIONAL_TOP' },
          { label: 'merchant.policy.fg.optBrandIntlSecond', value: 'INTERNATIONAL_SECOND' },
          { label: 'merchant.policy.fg.optBrandNatTop', value: 'NATIONAL_TOP' },
          { label: 'merchant.policy.fg.optBrandNatSecond', value: 'NATIONAL_SECOND' },
          { label: 'merchant.policy.fg.optBrandRegional', value: 'REGIONAL' },
          { label: 'merchant.policy.fg.optBrandAny', value: 'ANY' }
        ]
      },
      { prop: 'preferredBrands', label: 'merchant.policy.fg.preferredBrands', type: 'textarea', span: 24, rows: 2, placeholder: 'merchant.policy.fg.phPreferredBrands' },
      { prop: 'alternativeBrands', label: 'merchant.policy.fg.alternativeBrands', type: 'textarea', span: 24, rows: 2, placeholder: 'merchant.policy.fg.phAlternativeBrands' }
    ]
  },

  // 12. 经营要求 — 铺位
  operation: {
    key: 'operation',
    title: 'merchant.policy.fg.groupOperation',
    fields: [
      { prop: 'minTurnover', label: 'merchant.policy.fg.minTurnover', type: 'number', span: 12, unit: 'merchant.policy.fg.unitYuanMonth', min: 0, precision: 2, placeholder: '0.00' },
      { prop: 'minEfficiency', label: 'merchant.policy.fg.minEfficiency', type: 'number', span: 12, unit: 'merchant.policy.fg.unitYuanSqmMonth', min: 0, precision: 2, placeholder: '0.00' },
      { prop: 'operationHours', label: 'merchant.policy.fg.operationHours', type: 'input', span: 12, placeholder: 'merchant.policy.fg.phOperationHours' },
      { prop: 'exclusivityClause', label: 'merchant.policy.fg.exclusivityClause', type: 'textarea', span: 24, rows: 3, placeholder: 'merchant.policy.fg.phExclusivityClause' }
    ]
  },

  // 13. 业态布局 — 铺位
  layout: {
    key: 'layout',
    title: 'merchant.policy.fg.groupLayout',
    fields: [
      { prop: 'businessTypeId', label: 'merchant.policy.fg.businessType', type: 'number', span: 12, placeholder: 'merchant.policy.fg.phBusinessTypeId' },
      { prop: 'layoutRequirements', label: 'merchant.policy.fg.layoutRequirements', type: 'textarea', span: 24, rows: 2, placeholder: 'merchant.policy.fg.phLayoutRequirements' },
      { prop: 'otherConditions', label: 'merchant.policy.fg.otherConditions', type: 'textarea', span: 24, rows: 2, placeholder: 'merchant.policy.fg.phOtherConditions' }
    ]
  },

  // 14. 计费策略 — 广告/场地/车位
  billing: {
    key: 'billing',
    title: 'merchant.policy.fg.groupBilling',
    fields: [
      { prop: 'billingCycle', label: 'merchant.policy.fg.billingCycle', type: 'select', required: true, span: 12,
        options: [
          { label: 'merchant.policy.fg.optBillingDay', value: 'DAY' },
          { label: 'merchant.policy.fg.optBillingWeek', value: 'WEEK' },
          { label: 'merchant.policy.fg.optBillingMonth', value: 'MONTH' },
          { label: 'merchant.policy.fg.optBillingYear', value: 'YEAR' },
          { label: 'merchant.policy.fg.optBillingSession', value: 'SESSION' }
        ]
      },
      { prop: 'standardRent', label: 'merchant.policy.fg.standardPrice', type: 'number', span: 12, unit: 'merchant.policy.fg.unitYuan', min: 0, precision: 2, placeholder: '0.00' },
      { prop: 'minRent', label: 'merchant.policy.fg.minPrice', type: 'number', span: 12, unit: 'merchant.policy.fg.unitYuan', min: 0, precision: 2, placeholder: '0.00' },
      { prop: 'maxRent', label: 'merchant.policy.fg.maxPrice', type: 'number', span: 12, unit: 'merchant.policy.fg.unitYuan', min: 0, precision: 2, placeholder: '0.00' },
      { prop: 'minRentalPeriod', label: 'merchant.policy.fg.minRentalPeriod', type: 'number', span: 12, unit: 'merchant.policy.fg.unitDay', min: 1, placeholder: '1' },
      { prop: 'maxRentalPeriod', label: 'merchant.policy.fg.maxRentalPeriod', type: 'number', span: 12, unit: 'merchant.policy.fg.unitDay', min: 1, placeholder: '365' }
    ]
  },

  // 15. 限制条件 — 广告/场地
  restriction: {
    key: 'restriction',
    title: 'merchant.policy.fg.groupRestriction',
    fields: [
      { prop: 'industryRestriction', label: 'merchant.policy.fg.industryRestriction', type: 'textarea', span: 24, rows: 2, placeholder: 'merchant.policy.fg.phIndustryRestriction', isExtAttr: true },
      { prop: 'priorityRules', label: 'merchant.policy.fg.priorityRules', type: 'textarea', span: 24, rows: 2, placeholder: 'merchant.policy.fg.phPriorityRules', isExtAttr: true },
      { prop: 'allowedCategories', label: 'merchant.policy.fg.allowedCategories', type: 'textarea', span: 24, rows: 2, placeholder: 'merchant.policy.fg.phAllowedCategories', isExtAttr: true },
      { prop: 'safetyRequirements', label: 'merchant.policy.fg.safetyRequirements', type: 'textarea', span: 24, rows: 2, placeholder: 'merchant.policy.fg.phSafetyRequirements', isExtAttr: true }
    ]
  },

  // 16. 简化限制 — 停车/仓库
  restriction_simple: {
    key: 'restriction_simple',
    title: 'merchant.policy.fg.groupRestriction',
    fields: [
      { prop: 'usagePermission', label: 'merchant.policy.fg.usagePermission', type: 'textarea', span: 24, rows: 2, placeholder: 'merchant.policy.fg.phUsagePermission', isExtAttr: true },
      { prop: 'restrictions', label: 'merchant.policy.fg.restrictions', type: 'textarea', span: 24, rows: 2, placeholder: 'merchant.policy.fg.phRestrictions', isExtAttr: true }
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
