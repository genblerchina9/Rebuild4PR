/**
 * 微信订阅消息工具
 * 用于请求用户授权并记录订阅状态
 *
 * 使用前需在微信公众平台 → 订阅消息 中配置模板，
 * 将模板 ID 填入下方 TEMPLATE_IDS
 */

// 订阅消息模板 ID（需在微信公众平台配置后替换）
var TEMPLATE_IDS = {
  // 工单状态变更通知
  WORK_ORDER_STATUS: '',
  // 审批结果通知
  APPROVAL_RESULT: '',
  // 账单到期提醒
  BILL_DUE_REMINDER: ''
}

/**
 * 请求订阅消息授权
 * @param {string[]} tmplIds 模板 ID 数组（最多3个）
 * @returns {Promise<Object>} 各模板的授权结果 { templateId: 'accept'|'reject'|'ban' }
 */
export function requestSubscribe(tmplIds) {
  // 过滤空模板 ID
  var validIds = (tmplIds || []).filter(function(id) { return !!id })
  if (validIds.length === 0) {
    return Promise.resolve({})
  }

  return new Promise(function(resolve) {
    uni.requestSubscribeMessage({
      tmplIds: validIds,
      success: function(res) {
        resolve(res)
      },
      fail: function() {
        resolve({})
      }
    })
  })
}

/**
 * 请求工单相关订阅
 * @returns {Promise<Object>}
 */
export function subscribeWorkOrder() {
  var ids = [TEMPLATE_IDS.WORK_ORDER_STATUS].filter(Boolean)
  return requestSubscribe(ids)
}

/**
 * 请求审批相关订阅
 * @returns {Promise<Object>}
 */
export function subscribeApproval() {
  var ids = [TEMPLATE_IDS.APPROVAL_RESULT].filter(Boolean)
  return requestSubscribe(ids)
}

/**
 * 请求账单相关订阅
 * @returns {Promise<Object>}
 */
export function subscribeBilling() {
  var ids = [TEMPLATE_IDS.BILL_DUE_REMINDER].filter(Boolean)
  return requestSubscribe(ids)
}

/**
 * 一次性请求所有常用订阅（最多3个模板）
 * 适合在首页或关键操作后调用
 * @returns {Promise<Object>}
 */
export function subscribeAll() {
  var ids = [
    TEMPLATE_IDS.WORK_ORDER_STATUS,
    TEMPLATE_IDS.APPROVAL_RESULT,
    TEMPLATE_IDS.BILL_DUE_REMINDER
  ].filter(Boolean)
  return requestSubscribe(ids.slice(0, 3))
}

/**
 * 获取模板 ID 配置（供外部读取）
 */
export function getTemplateIds() {
  return TEMPLATE_IDS
}

/**
 * 检查是否已配置模板 ID
 * @returns {boolean}
 */
export function hasTemplateConfig() {
  var keys = Object.keys(TEMPLATE_IDS)
  for (var i = 0; i < keys.length; i++) {
    if (TEMPLATE_IDS[keys[i]]) return true
  }
  return false
}
