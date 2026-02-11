/**
 * 资产类型配置
 * 统一管理不同资产类型的显示配置
 */

// 资产类型定义
export const ASSET_TYPES = {
  SHOP: {
    type: 'SHOP',
    label: '铺位',
    color: '#409EFF',
    shape: 'rect',
    icon: 'Shop',
    api: {
      list: '/asset/shop/list',
      create: '/asset/shop/create',
      update: '/asset/shop/update',
      delete: '/asset/shop'
    }
  },
  ADVERTISING: {
    type: 'ADVERTISING',
    label: '广告位',
    color: '#E91E63',
    shape: 'rect',
    icon: 'Picture',
    api: {
      list: '/asset/advertising/list',
      create: '/asset/advertising/create',
      update: '/asset/advertising/update',
      delete: '/asset/advertising'
    }
  },
  SHARED_SPACE: {
    type: 'SHARED_SPACE',
    label: '共享空间',
    color: '#9C27B0',
    shape: 'polygon',
    icon: 'OfficeBuilding',
    api: {
      list: '/asset/shared-space/list',
      create: '/asset/shared-space/create',
      update: '/asset/shared-space/update',
      delete: '/asset/shared-space'
    }
  },
  WAREHOUSE: {
    type: 'WAREHOUSE',
    label: '仓库',
    color: '#795548',
    shape: 'rect',
    icon: 'Box',
    api: {
      list: '/asset/warehouse/list',
      create: '/asset/warehouse/create',
      update: '/asset/warehouse/update',
      delete: '/asset/warehouse'
    }
  },
  PARKING: {
    type: 'PARKING',
    label: '车位',
    color: '#607D8B',
    shape: 'rect',
    icon: 'Car',
    api: {
      list: '/asset/parking/list',
      create: '/asset/parking/create',
      update: '/asset/parking/update',
      delete: '/asset/parking'
    }
  }
}

// 资产状态定义
export const ASSET_STATUS = {
  AVAILABLE: {
    value: 'AVAILABLE',
    label: '可租',
    color: '#10B981',
    bgColor: 'rgba(16, 185, 129, 0.1)'
  },
  RENTED: {
    value: 'RENTED',
    label: '已租',
    color: '#3B82F6',
    bgColor: 'rgba(59, 130, 246, 0.1)'
  },
  MAINTENANCE: {
    value: 'MAINTENANCE',
    label: '维修中',
    color: '#F59E0B',
    bgColor: 'rgba(245, 158, 11, 0.1)'
  },
  RESERVED: {
    value: 'RESERVED',
    label: '预留',
    color: '#8B5CF6',
    bgColor: 'rgba(139, 92, 246, 0.1)'
  }
}

// 广告位类型
export const ADVERTISING_TYPES = {
  INDOOR: { value: 'INDOOR', label: '室内' },
  OUTDOOR: { value: 'OUTDOOR', label: '室外' },
  ELEVATOR: { value: 'ELEVATOR', label: '电梯' },
  COMMON_AREA: { value: 'COMMON_AREA', label: '公共区域' }
}

// 广告位展示形式
export const DISPLAY_TYPES = {
  STATIC: { value: 'STATIC', label: '静态' },
  DIGITAL: { value: 'DIGITAL', label: '数字' },
  LED: { value: 'LED', label: 'LED屏' }
}

// 共享空间类型
export const SHARED_SPACE_TYPES = {
  ACTIVITY: { value: 'ACTIVITY', label: '活动区' },
  EXHIBITION: { value: 'EXHIBITION', label: '展示区' },
  CORRIDOR: { value: 'CORRIDOR', label: '连廊' },
  OTHER: { value: 'OTHER', label: '其他' }
}

// 仓库存储类型
export const STORAGE_TYPES = {
  NORMAL: { value: 'NORMAL', label: '常温' },
  REFRIGERATED: { value: 'REFRIGERATED', label: '冷藏' },
  FROZEN: { value: 'FROZEN', label: '冷冻' }
}

// 车位类型
export const PARKING_TYPES = {
  NORMAL: { value: 'NORMAL', label: '普通' },
  DISABLED: { value: 'DISABLED', label: '无障碍' },
  VIP: { value: 'VIP', label: '贵宾' },
  ELECTRIC: { value: 'ELECTRIC', label: '充电' }
}

// 铺位类型
export const SHOP_TYPES = {
  RETAIL: { value: 'RETAIL', label: '零售' },
  FOOD: { value: 'FOOD', label: '餐饮' },
  ENTERTAINMENT: { value: 'ENTERTAINMENT', label: '娱乐' },
  SERVICE: { value: 'SERVICE', label: '服务' }
}

/**
 * 获取资产类型配置
 * @param {string} type 资产类型
 * @returns {Object} 配置对象
 */
export function getAssetTypeConfig(type) {
  return ASSET_TYPES[type] || null
}

/**
 * 获取状态配置
 * @param {string} status 状态值
 * @returns {Object} 配置对象
 */
export function getStatusConfig(status) {
  return ASSET_STATUS[status] || null
}

/**
 * 获取状态颜色
 * @param {string} status 状态值
 * @returns {string} 颜色值
 */
export function getStatusColor(status) {
  const config = ASSET_STATUS[status]
  return config ? config.color : '#9CA3AF'
}

/**
 * 获取资产类型颜色
 * @param {string} type 资产类型
 * @returns {string} 颜色值
 */
export function getAssetTypeColor(type) {
  const config = ASSET_TYPES[type]
  return config ? config.color : '#9CA3AF'
}

/**
 * 获取显示颜色（优先使用状态颜色）
 * @param {string} assetType 资产类型
 * @param {string} status 状态
 * @returns {string} 颜色值
 */
export function getDisplayColor(assetType, status) {
  // 优先使用状态颜色
  const statusColor = getStatusColor(status)
  if (statusColor !== '#9CA3AF') {
    return statusColor
  }
  // 回退到资产类型颜色
  return getAssetTypeColor(assetType)
}

/**
 * 获取所有资产类型选项（用于下拉选择）
 * @returns {Array} 选项数组
 */
export function getAssetTypeOptions() {
  return Object.values(ASSET_TYPES).map(item => ({
    value: item.type,
    label: item.label
  }))
}

/**
 * 获取所有状态选项（用于下拉选择）
 * @returns {Array} 选项数组
 */
export function getStatusOptions() {
  return Object.values(ASSET_STATUS).map(item => ({
    value: item.value,
    label: item.label
  }))
}

export default {
  ASSET_TYPES,
  ASSET_STATUS,
  ADVERTISING_TYPES,
  DISPLAY_TYPES,
  SHARED_SPACE_TYPES,
  STORAGE_TYPES,
  PARKING_TYPES,
  SHOP_TYPES,
  getAssetTypeConfig,
  getStatusConfig,
  getStatusColor,
  getAssetTypeColor,
  getDisplayColor,
  getAssetTypeOptions,
  getStatusOptions
}
