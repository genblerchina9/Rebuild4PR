/**
 * 资产类型配置
 * 统一管理不同资产类型的显示配置
 */

// 资产类型定义
export const ASSET_TYPES = {
  SHOP: {
    type: 'SHOP',
    label: 'config.assetType.shop',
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
    label: 'config.assetType.advertising',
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
    label: 'config.assetType.sharedSpace',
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
    label: 'config.assetType.warehouse',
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
    label: 'config.assetType.parking',
    color: '#607D8B',
    shape: 'rect',
    icon: 'Car',
    api: {
      list: '/asset/parking/list',
      create: '/asset/parking/create',
      update: '/asset/parking/update',
      delete: '/asset/parking'
    }
  },
  OFFICE_SPACE: {
    type: 'OFFICE_SPACE',
    label: 'config.assetType.officeSpace',
    color: '#00897B',
    shape: 'rect',
    icon: 'Building2',
    api: {
      list: '/asset/office-space/list',
      create: '/asset/office-space/create',
      update: '/asset/office-space/update',
      delete: '/asset/office-space'
    }
  }
}

// 资产状态定义
export const ASSET_STATUS = {
  AVAILABLE: {
    value: 'AVAILABLE',
    label: 'config.assetStatus.available',
    color: '#10B981',
    bgColor: 'rgba(16, 185, 129, 0.1)'
  },
  RENTED: {
    value: 'RENTED',
    label: 'config.assetStatus.rented',
    color: '#3B82F6',
    bgColor: 'rgba(59, 130, 246, 0.1)'
  },
  MAINTENANCE: {
    value: 'MAINTENANCE',
    label: 'config.assetStatus.maintenance',
    color: '#F59E0B',
    bgColor: 'rgba(245, 158, 11, 0.1)'
  },
  RESERVED: {
    value: 'RESERVED',
    label: 'config.assetStatus.reserved',
    color: '#8B5CF6',
    bgColor: 'rgba(139, 92, 246, 0.1)'
  },
  SPLIT: {
    value: 'SPLIT',
    label: 'config.assetStatus.split',
    color: '#9CA3AF',
    bgColor: 'rgba(156, 163, 175, 0.1)'
  },
  MERGED: {
    value: 'MERGED',
    label: 'config.assetStatus.merged',
    color: '#9CA3AF',
    bgColor: 'rgba(156, 163, 175, 0.1)'
  }
}

// 广告位类型
export const ADVERTISING_TYPES = {
  INDOOR: { value: 'INDOOR', label: 'config.advertisingType.indoor' },
  OUTDOOR: { value: 'OUTDOOR', label: 'config.advertisingType.outdoor' },
  ELEVATOR: { value: 'ELEVATOR', label: 'config.advertisingType.elevator' },
  COMMON_AREA: { value: 'COMMON_AREA', label: 'config.advertisingType.commonArea' }
}

// 广告位展示形式
export const DISPLAY_TYPES = {
  STATIC: { value: 'STATIC', label: 'config.displayType.static' },
  DIGITAL: { value: 'DIGITAL', label: 'config.displayType.digital' },
  LED: { value: 'LED', label: 'config.displayType.led' }
}

// 共享空间类型
export const SHARED_SPACE_TYPES = {
  ACTIVITY: { value: 'ACTIVITY', label: 'config.sharedSpaceType.activity' },
  EXHIBITION: { value: 'EXHIBITION', label: 'config.sharedSpaceType.exhibition' },
  CORRIDOR: { value: 'CORRIDOR', label: 'config.sharedSpaceType.corridor' },
  OTHER: { value: 'OTHER', label: 'config.sharedSpaceType.other' }
}

// 仓库存储类型
export const STORAGE_TYPES = {
  NORMAL: { value: 'NORMAL', label: 'config.storageType.normal' },
  REFRIGERATED: { value: 'REFRIGERATED', label: 'config.storageType.refrigerated' },
  FROZEN: { value: 'FROZEN', label: 'config.storageType.frozen' }
}

// 车位类型
export const PARKING_TYPES = {
  NORMAL: { value: 'NORMAL', label: 'config.parkingType.normal' },
  DISABLED: { value: 'DISABLED', label: 'config.parkingType.disabled' },
  VIP: { value: 'VIP', label: 'config.parkingType.vip' },
  ELECTRIC: { value: 'ELECTRIC', label: 'config.parkingType.electric' }
}

// 写字间类型
export const OFFICE_SPACE_TYPES = {
  STANDARD: { value: 'STANDARD', label: 'config.officeSpaceType.standard' },
  OPEN_PLAN: { value: 'OPEN_PLAN', label: 'config.officeSpaceType.openPlan' },
  SUITE: { value: 'SUITE', label: 'config.officeSpaceType.suite' }
}

// 铺位类型
export const SHOP_TYPES = {
  RETAIL: { value: 'RETAIL', label: 'config.shopType.retail' },
  FOOD: { value: 'FOOD', label: 'config.shopType.food' },
  ENTERTAINMENT: { value: 'ENTERTAINMENT', label: 'config.shopType.entertainment' },
  SERVICE: { value: 'SERVICE', label: 'config.shopType.service' }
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
  OFFICE_SPACE_TYPES,
  SHOP_TYPES,
  getAssetTypeConfig,
  getStatusConfig,
  getStatusColor,
  getAssetTypeColor,
  getDisplayColor,
  getAssetTypeOptions,
  getStatusOptions
}
