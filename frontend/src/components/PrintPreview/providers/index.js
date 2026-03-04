/**
 * Provider 注册中心
 * 将默认元素 + 业务类型的字段定义注册到 hiprint
 *
 * 默认元素（defaultElementTypeProvider）：文本、图片、线条、矩形、条码、二维码等
 * 业务字段：合同、账单、月度费用、装修通知、催缴通知等业务数据字段
 */
import { contractProvider } from './contractProvider'
import { billProvider } from './billProvider'
import { monthlyFeeProvider } from './monthlyFeeProvider'
import { renovationProvider } from './renovationProvider'
import { collectionProvider } from './collectionProvider'
import { intentionProvider } from './intentionProvider'

/**
 * templateKey → Provider 映射
 */
var PROVIDER_MAP = {
  CONTRACT: contractProvider,
  BILL: billProvider,
  MONTHLY_FEE: monthlyFeeProvider,
  RENOVATION_NOTICE: renovationProvider,
  COLLECTION_NOTICE: collectionProvider,
  INTENTION: intentionProvider,
}

// 防止重复注册
var _registered = false

/**
 * 注册指定业务类型的 Provider（含默认基础元素）
 * @param {object} hiprintModule - 完整的 hiprint 模块引用（import('vue-plugin-hiprint') 的结果）
 * @param {string} templateKey - 业务类型 key
 */
export function registerProvider(hiprintModule, templateKey) {
  // 防止重复注册导致字段重复
  if (_registered) return
  _registered = true

  window.autoConnect = false

  var hiprint = hiprintModule.hiprint || hiprintModule
  var providers = []

  // 1. 加入默认基础元素 Provider（文本、图片、线条、矩形、条码、二维码等）
  if (hiprintModule.defaultElementTypeProvider) {
    providers.push(new hiprintModule.defaultElementTypeProvider())
  }

  // 2. 加入业务字段 Provider
  var providerFactory = PROVIDER_MAP[templateKey]
  if (providerFactory) {
    providers.push(providerFactory(hiprint))
  }

  hiprint.init({ providers: providers })
}

/**
 * 注册所有 Provider（含默认基础元素）
 * @param {object} hiprintModule - 完整的 hiprint 模块引用
 */
export function registerAllProviders(hiprintModule) {
  if (_registered) return
  _registered = true

  window.autoConnect = false

  var hiprint = hiprintModule.hiprint || hiprintModule
  var providers = []

  if (hiprintModule.defaultElementTypeProvider) {
    providers.push(new hiprintModule.defaultElementTypeProvider())
  }

  Object.values(PROVIDER_MAP).forEach(function (factory) {
    providers.push(factory(hiprint))
  })

  hiprint.init({ providers: providers })
}

/**
 * 重置注册状态（切换模板类型时需要重新注册）
 */
export function resetProviderRegistration() {
  _registered = false
}

/**
 * 获取所有可用的业务类型 key 列表
 */
export function getAvailableKeys() {
  return Object.keys(PROVIDER_MAP)
}
