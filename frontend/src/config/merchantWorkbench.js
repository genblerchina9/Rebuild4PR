/**
 * 招商工作台配置
 * 统一管理图层类型、颜色映射、生命周期阶段等配置
 *
 * @author system
 * @version 1.0.0
 * @since 2026-02-02
 */

// ==================== 图层类型枚举 ====================

/**
 * 图层类型常量
 */
export const LAYER_TYPES = {
  BASIC: 'BASIC',         // 基础信息
  PLANNING: 'PLANNING',   // 招商规划
  PROGRESS: 'PROGRESS',   // 招商进度
  OPERATION: 'OPERATION'  // 经营状况
}

// ==================== 图层配置 ====================

/**
 * 图层配置数组（包含颜色映射和权限）
 */
export const LAYER_CONFIG = [
  {
    type: LAYER_TYPES.BASIC,
    label: 'config.layer.basic',
    description: 'config.layerDescription.basic',
    permission: 'merchant:workbench:layer:basic',
    icon: 'Document',
    colors: {
      RENTED: {
        color: '#67C23A',
        label: 'config.basicStatus.rented',
        description: 'config.basicStatus.rentedDesc'
      },
      AVAILABLE: {
        color: '#409EFF',
        label: 'config.basicStatus.available',
        description: 'config.basicStatus.availableDesc'
      },
      RESERVED: {
        color: '#9B59B6',
        label: 'config.basicStatus.reserved',
        description: 'config.basicStatus.reservedDesc'
      },
      MAINTENANCE: {
        color: '#F56C6C',
        label: 'config.basicStatus.maintenance',
        description: 'config.basicStatus.maintenanceDesc'
      }
    }
  },
  {
    type: LAYER_TYPES.PLANNING,
    label: 'config.layer.planning',
    description: 'config.layerDescription.planning',
    permission: 'merchant:workbench:layer:planning',
    icon: 'PieChart',
    colors: {
      RETAIL: {
        color: '#409EFF',
        label: 'config.planningType.retail',
        description: 'config.planningType.retailDesc'
      },
      FOOD: {
        color: '#E6A23C',
        label: 'config.planningType.food',
        description: 'config.planningType.foodDesc'
      },
      ENTERTAINMENT: {
        color: '#9B59B6',
        label: 'config.planningType.entertainment',
        description: 'config.planningType.entertainmentDesc'
      },
      SERVICE: {
        color: '#67C23A',
        label: 'config.planningType.service',
        description: 'config.planningType.serviceDesc'
      },
      NONE: {
        color: '#DCDFE6',
        label: 'config.planningType.none',
        description: 'config.planningType.noneDesc'
      }
    }
  },
  {
    type: LAYER_TYPES.PROGRESS,
    label: 'config.layer.progress',
    description: 'config.layerDescription.progress',
    permission: 'merchant:workbench:layer:progress',
    icon: 'Promotion',
    // 招商进度是一条独立于铺位物理状态的业务管线：
    //   待招商 → 洽谈中 → 意向中 → 已签约 → 装修中 → 已开业
    // 不可招商状态（预留/维修）作为辅助标识
    colors: {
      ENTERED: {
        color: '#67C23A',
        label: 'config.progressStatus.entered',
        description: 'config.progressStatus.enteredDesc'
      },
      RENOVATING: {
        color: '#F39C12',
        label: 'config.progressStatus.renovating',
        description: 'config.progressStatus.renovatingDesc'
      },
      SIGNED: {
        color: '#409EFF',
        label: 'config.progressStatus.signed',
        description: 'config.progressStatus.signedDesc'
      },
      ACTIVE: {
        color: '#E6A23C',
        label: 'config.progressStatus.active',
        description: 'config.progressStatus.activeDesc'
      },
      NEGOTIATING: {
        color: '#F9C74F',
        label: 'config.progressStatus.negotiating',
        description: 'config.progressStatus.negotiatingDesc'
      },
      RESERVED: {
        color: '#9B59B6',
        label: 'config.progressStatus.reserved',
        description: 'config.progressStatus.reservedDesc'
      },
      MAINTENANCE: {
        color: '#F56C6C',
        label: 'config.progressStatus.maintenance',
        description: 'config.progressStatus.maintenanceDesc'
      },
      VACANT: {
        color: '#909399',
        label: 'config.progressStatus.vacant',
        description: 'config.progressStatus.vacantDesc'
      }
    }
  },
  {
    type: LAYER_TYPES.OPERATION,
    label: 'config.layer.operation',
    description: 'config.layerDescription.operation',
    permission: 'merchant:workbench:layer:operation',
    icon: 'DataLine',
    colors: {
      RESERVED: {
        color: '#DCDFE6',
        label: 'config.operationStatus.reserved',
        description: 'config.operationStatus.reservedDesc'
      }
    }
  }
]

// ==================== 生命周期阶段配置 ====================

/**
 * 生命周期阶段定义（8个阶段）
 */
export const LIFECYCLE_STAGES = [
  {
    id: 1,
    key: 'ASSET_SETUP',
    name: 'config.lifecycle.assetSetup',
    icon: 'Document',
    description: 'config.lifecycle.assetSetupDesc',
    color: '#909399',
    actions: []
  },
  {
    id: 2,
    key: 'BUSINESS_PLANNING',
    name: 'config.lifecycle.businessPlanning',
    icon: 'PieChart',
    description: 'config.lifecycle.businessPlanningDesc',
    color: '#409EFF',
    actions: [
      { label: 'config.lifecycleAction.setPolicy', action: 'SET_POLICY', type: 'primary', icon: 'Tickets', permission: 'merchant:policy:add' }
    ]
  },
  {
    id: 3,
    key: 'MERCHANT_EXECUTION',
    name: 'config.lifecycle.merchantExecution',
    icon: 'Promotion',
    description: 'config.lifecycle.merchantExecutionDesc',
    color: '#E6A23C',
    actions: [
      { label: 'config.lifecycleAction.addNegotiation', action: 'ADD_NEGOTIATION', type: 'default', icon: 'ChatDotRound', permission: 'merchant:negotiation:add' },
      { label: 'config.lifecycleAction.createIntention', action: 'CREATE_INTENTION', type: 'primary', icon: 'Plus', permission: 'merchant:intention:add' }
    ]
  },
  {
    id: 4,
    key: 'FORMAL_PLACEMENT',
    name: 'config.lifecycle.formalPlacement',
    icon: 'MapPin',
    description: 'config.lifecycle.formalPlacementDesc',
    color: '#00BFA5',
    actions: [
      { label: 'config.lifecycleAction.createPlacement', action: 'CREATE_FORMAL_PLACEMENT', type: 'primary', icon: 'MapPin', permission: 'merchant:placement:add' }
    ]
  },
  {
    id: 5,
    key: 'CONTRACT_SIGNED',
    name: 'config.lifecycle.contractSigned',
    icon: 'Document',
    description: 'config.lifecycle.contractSignedDesc',
    color: '#67C23A',
    needWorkflow: true,
    businessType: 'INTENTION_CONVERT',
    actions: [
      { label: 'config.lifecycleAction.signContract', action: 'SIGN_CONTRACT', type: 'primary', icon: 'Document', permission: 'merchant:contract:add' },
      { label: 'config.lifecycleAction.convertContract', action: 'CONVERT_CONTRACT', type: 'success', icon: 'Document', permission: 'merchant:intention:edit', workflow: true }
    ]
  },
  {
    id: 6,
    key: 'BILLING_PAYMENT',
    name: 'config.lifecycle.billingPayment',
    icon: 'Wallet',
    description: 'config.lifecycle.billingPaymentDesc',
    color: '#F56C6C',
    actions: []
  },
  {
    id: 7,
    key: 'OPERATION_MGMT',
    name: 'config.lifecycle.operationMgmt',
    icon: 'Monitor',
    description: 'config.lifecycle.operationMgmtDesc',
    color: '#9B59B6',
    actions: [
      { label: 'config.lifecycleAction.merchantEnter', action: 'MERCHANT_ENTER', type: 'success', icon: 'Upload', permission: 'merchant:workbench:enter', workflow: true, businessType: 'MERCHANT_ENTRY' },
      { label: 'config.lifecycleAction.viewRenovation', action: 'VIEW_RENOVATION', type: 'warning', icon: 'Hammer', permission: 'operation:renovation:list' },
      { label: 'config.lifecycleAction.merchantExit', action: 'MERCHANT_EXIT', type: 'danger', icon: 'Download', permission: 'merchant:workbench:exit', workflow: true, businessType: 'MERCHANT_EXIT' }
    ]
  },
  {
    id: 8,
    key: 'CONTRACT_RENEWAL',
    name: 'config.lifecycle.contractRenewal',
    icon: 'RefreshRight',
    description: 'config.lifecycle.contractRenewalDesc',
    color: '#909399',
    actions: []
  }
]

/**
 * 生命周期状态类型
 */
export const LIFECYCLE_STATUS = {
  COMPLETED: 'COMPLETED',     // 已完成
  IN_PROGRESS: 'IN_PROGRESS', // 进行中
  PENDING: 'PENDING'          // 待开始
}

/**
 * 生命周期状态图标映射
 */
export const LIFECYCLE_STATUS_ICONS = {
  COMPLETED: 'CircleCheck',     // ✓ 已完成
  IN_PROGRESS: 'CaretRight',    // ▶ 进行中
  PENDING: 'CirclePlus'         // ○ 待开始
}

/**
 * 生命周期状态颜色映射
 */
export const LIFECYCLE_STATUS_COLORS = {
  COMPLETED: '#67C23A',     // 绿色
  IN_PROGRESS: '#409EFF',   // 蓝色
  PENDING: '#DCDFE6'        // 灰色
}

// ==================== 工具函数 ====================

/**
 * 根据图层类型获取图层配置
 * @param {string} layerType 图层类型
 * @returns {Object|null} 图层配置对象
 */
export function getLayerConfig(layerType) {
  return LAYER_CONFIG.find(layer => layer.type === layerType) || null
}

/**
 * 根据图层类型和颜色键获取颜色配置
 * @param {string} layerType 图层类型
 * @param {string} colorKey 颜色键
 * @returns {Object|null} 颜色配置对象
 */
export function getColorConfig(layerType, colorKey) {
  const layerConfig = getLayerConfig(layerType)
  return layerConfig ? layerConfig.colors[colorKey] || null : null
}

/**
 * 根据图层类型获取所有图例项
 * @param {string} layerType 图层类型
 * @returns {Array} 图例项数组
 */
export function getLegendItems(layerType) {
  const layerConfig = getLayerConfig(layerType)
  if (!layerConfig) return []

  return Object.entries(layerConfig.colors).map(([key, value]) => ({
    key,
    color: value.color,
    label: value.label,
    description: value.description
  }))
}

/**
 * 获取有权限的图层配置列表
 * @param {Array} permissions 用户权限列表
 * @returns {Array} 有权限的图层配置数组
 */
export function getAuthorizedLayers(permissions) {
  return LAYER_CONFIG.filter(layer => {
    return permissions.includes(layer.permission)
  })
}

/**
 * 根据阶段键获取生命周期阶段配置
 * @param {string} stageKey 阶段键
 * @returns {Object|null} 阶段配置对象
 */
export function getLifecycleStage(stageKey) {
  return LIFECYCLE_STAGES.find(stage => stage.key === stageKey) || null
}

/**
 * 根据阶段顺序获取生命周期阶段配置
 * @param {number} stageId 阶段ID
 * @returns {Object|null} 阶段配置对象
 */
export function getLifecycleStageById(stageId) {
  return LIFECYCLE_STAGES.find(stage => stage.id === stageId) || null
}

/**
 * 获取生命周期状态图标
 * @param {string} status 状态（COMPLETED/IN_PROGRESS/PENDING）
 * @returns {string} 图标名称
 */
export function getLifecycleStatusIcon(status) {
  return LIFECYCLE_STATUS_ICONS[status] || 'CirclePlus'
}

/**
 * 获取生命周期状态颜色
 * @param {string} status 状态（COMPLETED/IN_PROGRESS/PENDING）
 * @returns {string} 颜色值
 */
export function getLifecycleStatusColor(status) {
  return LIFECYCLE_STATUS_COLORS[status] || '#DCDFE6'
}

/**
 * 获取图层选项列表（用于下拉选择）
 * @param {Array} permissions 用户权限列表
 * @returns {Array} 选项数组
 */
export function getLayerOptions(permissions = []) {
  const layers = permissions.length > 0
    ? getAuthorizedLayers(permissions)
    : LAYER_CONFIG

  return layers.map(layer => ({
    value: layer.type,
    label: layer.label,
    icon: layer.icon,
    description: layer.description
  }))
}

/**
 * 验证图层类型是否有效
 * @param {string} layerType 图层类型
 * @returns {boolean} 是否有效
 */
export function isValidLayerType(layerType) {
  return Object.values(LAYER_TYPES).includes(layerType)
}

// ==================== 右键菜单配置 ====================

/**
 * 右键上下文菜单项配置
 * - permission: 权限标识，前端 v-hasPermi / 编程式检查
 * - condition: 业务状态条件（noActiveIntention / hasActiveIntention / isConverted / isRented）
 * - workflow: 标记该操作可能需要走审批流程
 */
export const CONTEXT_MENU_ITEMS = [
  { label: 'config.contextMenu.setBusinessType', action: 'SET_BUSINESS_TYPE', icon: 'Tags', permission: 'asset:shop:edit', group: 'planning' },
  { label: 'config.contextMenu.setPolicy', action: 'SET_POLICY', icon: 'Tickets', permission: 'merchant:policy:add', group: 'policy' },
  { label: 'config.contextMenu.addNegotiation', action: 'ADD_NEGOTIATION', icon: 'ChatDotRound', permission: 'merchant:negotiation:add', group: 'negotiate' },
  { label: 'config.contextMenu.createIntention', action: 'CREATE_INTENTION', icon: 'Plus', permission: 'merchant:intention:add', group: 'intention', condition: 'noActiveIntention' },
  { divider: true },
  { label: 'config.contextMenu.signContract', action: 'SIGN_CONTRACT', icon: 'Document', permission: 'merchant:contract:add', group: 'convert', condition: 'hasActiveIntention' },
  { label: 'config.contextMenu.convertContract', action: 'CONVERT_CONTRACT', icon: 'Document', permission: 'merchant:intention:edit', group: 'convert', condition: 'hasActiveIntention', workflow: true },
  { label: 'config.contextMenu.cancelIntention', action: 'CANCEL_INTENTION', icon: 'Close', permission: 'merchant:intention:edit', group: 'convert', condition: 'hasActiveIntention' },
  { label: 'config.contextMenu.viewContract', action: 'VIEW_CONTRACT', icon: 'View', permission: 'merchant:contract:list', group: 'convert', condition: 'hasContract' },
  { divider: true },
  { label: 'config.contextMenu.merchantEnter', action: 'MERCHANT_ENTER', icon: 'Upload', permission: 'merchant:workbench:enter', group: 'entry', condition: 'isConverted', workflow: true },
  { label: 'config.contextMenu.merchantExit', action: 'MERCHANT_EXIT', icon: 'Download', permission: 'merchant:workbench:exit', group: 'entry', condition: 'isRented', workflow: true },
  { divider: true },
  { label: 'config.contextMenu.viewRenovation', action: 'VIEW_RENOVATION', icon: 'Hammer', permission: 'operation:renovation:list', group: 'navigate', condition: 'hasContract' },
  { label: 'config.contextMenu.viewPlacement', action: 'VIEW_PLACEMENT', icon: 'LayoutGrid', permission: 'merchant:placement:list', group: 'navigate' },
  { label: 'config.contextMenu.viewBusinessPlan', action: 'VIEW_BUSINESS_PLAN', icon: 'PieChart', permission: 'merchant:businessPlan:list', group: 'navigate' }
]

// ==================== 业务状态条件评估 ====================

/**
 * 评估菜单项的业务状态条件
 * @param {string} condition 条件名称
 * @param {Object} assetDetail 铺位详情数据
 * @returns {boolean}
 */
export function evaluateCondition(condition, assetDetail) {
  if (!condition) return true
  const intentionStatus = assetDetail?.intentionStatus
  const status = assetDetail?.status

  switch (condition) {
    case 'noActiveIntention':
      return !intentionStatus || intentionStatus === 'EXPIRED' || intentionStatus === 'CANCELLED'
    case 'hasActiveIntention':
      return intentionStatus === 'ACTIVE'
    case 'hasContract':
      return !!assetDetail?.contractId
    case 'isConverted':
      return intentionStatus === 'CONVERTED' && status !== 'RENTED'
    case 'isRented':
      return status === 'RENTED'
    default:
      return true
  }
}

/**
 * 根据铺位状态 + 权限 + 审批状态 三重过滤，获取可用操作列表
 * @param {Object} assetDetail 铺位详情
 * @param {Array} pendingApprovals 进行中的审批列表
 * @param {Function} hasPermission 权限检查函数 (permissionString) => boolean
 * @returns {Array} 可用操作数组
 */
export function getAvailableActions(assetDetail, pendingApprovals = [], hasPermission = () => true) {
  const hasRunningApproval = pendingApprovals.length > 0

  return CONTEXT_MENU_ITEMS
    .filter(item => {
      // 分隔线保留
      if (item.divider) return true
      // 权限过滤
      if (item.permission && !hasPermission(item.permission)) return false
      // 业务状态过滤
      if (!evaluateCondition(item.condition, assetDetail)) return false
      return true
    })
    .map(item => {
      if (item.divider) return item
      // 审批锁定：有进行中审批时，workflow 操作禁用
      const disabled = item.workflow && hasRunningApproval
      return {
        ...item,
        disabled,
        disabledTip: disabled ? 'config.approvalPendingTip' : ''
      }
    })
    // 移除连续分隔线和首尾分隔线
    .filter((item, index, arr) => {
      if (!item.divider) return true
      if (index === 0 || index === arr.length - 1) return false
      return !arr[index - 1]?.divider
    })
}

// ==================== 默认导出 ====================

export default {
  // 常量
  LAYER_TYPES,
  LAYER_CONFIG,
  LIFECYCLE_STAGES,
  LIFECYCLE_STATUS,
  LIFECYCLE_STATUS_ICONS,
  LIFECYCLE_STATUS_COLORS,
  CONTEXT_MENU_ITEMS,

  // 工具函数
  getLayerConfig,
  getColorConfig,
  getLegendItems,
  getAuthorizedLayers,
  getLifecycleStage,
  getLifecycleStageById,
  getLifecycleStatusIcon,
  getLifecycleStatusColor,
  getLayerOptions,
  isValidLayerType,
  evaluateCondition,
  getAvailableActions
}
