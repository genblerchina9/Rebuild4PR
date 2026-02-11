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
    label: '基础信息',
    description: '显示资产的基本状态（在租/空置/预留/维修）',
    permission: 'merchant:workbench:layer:basic',
    icon: 'Document',
    colors: {
      RENTED: {
        color: '#67C23A',
        label: '已出租',
        description: '资产当前已租出'
      },
      AVAILABLE: {
        color: '#409EFF',
        label: '空置',
        description: '资产当前空置可租'
      },
      RESERVED: {
        color: '#9B59B6',
        label: '预留',
        description: '资产已预留'
      },
      MAINTENANCE: {
        color: '#F56C6C',
        label: '维修',
        description: '资产维修中'
      }
    }
  },
  {
    type: LAYER_TYPES.PLANNING,
    label: '招商规划',
    description: '显示每个资产的业态规划（零售/餐饮/娱乐等）',
    permission: 'merchant:workbench:layer:planning',
    icon: 'PieChart',
    colors: {
      RETAIL: {
        color: '#409EFF',
        label: '零售',
        description: '零售业态'
      },
      FOOD: {
        color: '#E6A23C',
        label: '餐饮',
        description: '餐饮业态'
      },
      ENTERTAINMENT: {
        color: '#9B59B6',
        label: '娱乐',
        description: '娱乐业态'
      },
      SERVICE: {
        color: '#67C23A',
        label: '服务',
        description: '服务业态'
      },
      NONE: {
        color: '#DCDFE6',
        label: '未规划',
        description: '尚未进行业态规划'
      }
    }
  },
  {
    type: LAYER_TYPES.PROGRESS,
    label: '招商进度',
    description: '显示招商执行进度（独立于铺位状态，跟踪招商业务流程）',
    permission: 'merchant:workbench:layer:progress',
    icon: 'Promotion',
    // 招商进度与铺位状态是两条独立的状态线：
    //   铺位状态：空置 / 预留 / 已出租 / 维修（物理状态）
    //   招商进度：待招商 → 洽谈中 → 意向中 → 签约中 → 已签约 → 已入驻（业务流程）
    // 地图图层使用以下4种颜色渲染，面板侧展示更细粒度的6种状态
    colors: {
      CONVERTED: {
        color: '#67C23A',
        label: '已签约',
        description: '合同已签署生效（含已入驻）'
      },
      ACTIVE: {
        color: '#E6A23C',
        label: '意向中',
        description: '已达成招商意向，等待签约（含签约中）'
      },
      NEGOTIATING: {
        color: '#F9C74F',
        label: '洽谈中',
        description: '有洽谈记录，正在与商户接触'
      },
      VACANT: {
        color: '#909399',
        label: '待招商',
        description: '无任何招商活动记录'
      }
    }
  },
  {
    type: LAYER_TYPES.OPERATION,
    label: '经营状况',
    description: '显示已入驻商户的经营数据（预留功能）',
    permission: 'merchant:workbench:layer:operation',
    icon: 'DataLine',
    colors: {
      RESERVED: {
        color: '#DCDFE6',
        label: '预留',
        description: '功能暂未实现'
      }
    }
  }
]

// ==================== 生命周期阶段配置 ====================

/**
 * 生命周期阶段定义（7个阶段）
 */
export const LIFECYCLE_STAGES = [
  {
    id: 1,
    key: 'ASSET_SETUP',
    name: '资产维护',
    icon: 'Document',
    description: '资产档案初始化',
    color: '#909399',
    actions: []
  },
  {
    id: 2,
    key: 'BUSINESS_PLANNING',
    name: '业态规划',
    icon: 'PieChart',
    description: '业态定位和招商策略',
    color: '#409EFF',
    actions: [
      { label: '设置政策', action: 'SET_POLICY', type: 'primary', icon: 'Tickets', permission: 'merchant:policy:add' }
    ]
  },
  {
    id: 3,
    key: 'MERCHANT_EXECUTION',
    name: '招商执行',
    icon: 'Promotion',
    description: '政策制定→计划→任务→洽谈→意向',
    color: '#E6A23C',
    actions: [
      { label: '新增洽谈', action: 'ADD_NEGOTIATION', type: 'default', icon: 'ChatDotRound', permission: 'merchant:negotiation:add' },
      { label: '创建意向', action: 'CREATE_INTENTION', type: 'primary', icon: 'Plus', permission: 'merchant:intention:add' }
    ]
  },
  {
    id: 4,
    key: 'CONTRACT_SIGNED',
    name: '签约入驻',
    icon: 'Document',
    description: '正式签约和入驻准备',
    color: '#67C23A',
    needWorkflow: true,
    businessType: 'INTENTION_CONVERT',
    actions: [
      { label: '正式签约', action: 'SIGN_CONTRACT', type: 'primary', icon: 'Document', permission: 'merchant:contract:add' },
      { label: '签约转化', action: 'CONVERT_CONTRACT', type: 'success', icon: 'Document', permission: 'merchant:intention:edit', workflow: true }
    ]
  },
  {
    id: 5,
    key: 'BILLING_PAYMENT',
    name: '账单缴费',
    icon: 'Wallet',
    description: '租金账单和缴费管理',
    color: '#F56C6C',
    actions: []
  },
  {
    id: 6,
    key: 'OPERATION_MGMT',
    name: '营运管理',
    icon: 'Monitor',
    description: '进场/装修/开业/日常运营',
    color: '#9B59B6',
    actions: [
      { label: '商户进场', action: 'MERCHANT_ENTER', type: 'success', icon: 'Upload', permission: 'merchant:workbench:enter', workflow: true, businessType: 'MERCHANT_ENTRY' },
      { label: '商户退场', action: 'MERCHANT_EXIT', type: 'danger', icon: 'Download', permission: 'merchant:workbench:exit', workflow: true, businessType: 'MERCHANT_EXIT' }
    ]
  },
  {
    id: 7,
    key: 'CONTRACT_RENEWAL',
    name: '到期处理',
    icon: 'RefreshRight',
    description: '合约到期续约或退场',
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
  { label: '设置招商政策', action: 'SET_POLICY', icon: 'Tickets', permission: 'merchant:policy:add', group: 'policy' },
  { label: '新增洽谈记录', action: 'ADD_NEGOTIATION', icon: 'ChatDotRound', permission: 'merchant:negotiation:add', group: 'negotiate' },
  { label: '创建招商意向', action: 'CREATE_INTENTION', icon: 'Plus', permission: 'merchant:intention:add', group: 'intention', condition: 'noActiveIntention' },
  { divider: true },
  { label: '正式签约', action: 'SIGN_CONTRACT', icon: 'Document', permission: 'merchant:contract:add', group: 'convert', condition: 'hasActiveIntention' },
  { label: '意向签约转化', action: 'CONVERT_CONTRACT', icon: 'Document', permission: 'merchant:intention:edit', group: 'convert', condition: 'hasActiveIntention', workflow: true },
  { label: '取消意向', action: 'CANCEL_INTENTION', icon: 'Close', permission: 'merchant:intention:edit', group: 'convert', condition: 'hasActiveIntention' },
  { label: '查看合同', action: 'VIEW_CONTRACT', icon: 'View', permission: 'merchant:contract:list', group: 'convert', condition: 'hasContract' },
  { divider: true },
  { label: '商户进场', action: 'MERCHANT_ENTER', icon: 'Upload', permission: 'merchant:workbench:enter', group: 'entry', condition: 'isConverted', workflow: true },
  { label: '商户退场', action: 'MERCHANT_EXIT', icon: 'Download', permission: 'merchant:workbench:exit', group: 'entry', condition: 'isRented', workflow: true }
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
        disabledTip: disabled ? '审批进行中，请等待审批结果' : ''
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
