import request from '@/utils/request'

/**
 * 获取编码规则列表
 */
export function listCodeRules() {
  return request({
    url: '/code-rule/list',
    method: 'get'
  })
}

/**
 * 获取单条编码规则
 */
export function getCodeRule(ruleCode) {
  return request({
    url: `/code-rule/${ruleCode}`,
    method: 'get'
  })
}

/**
 * 更新编码规则
 */
export function updateCodeRule(data) {
  return request({
    url: '/code-rule/update',
    method: 'put',
    data
  })
}

/**
 * 获取编码配置（供业务前端使用）
 */
export function getCodeConfig(ruleCode) {
  return request({
    url: `/code-rule/config/${ruleCode}`,
    method: 'get'
  })
}

/**
 * 预览编码生成
 */
export function previewCode(ruleCode, params) {
  return request({
    url: `/code-rule/preview/${ruleCode}`,
    method: 'post',
    data: params || {}
  })
}

/**
 * 生成下一个编码
 */
export function generateNextCode(ruleCode, params) {
  return request({
    url: `/code-rule/generate/${ruleCode}`,
    method: 'post',
    data: params || {}
  })
}

/**
 * 校验编码格式
 */
export function validateCode(ruleCode, code, parentCode) {
  return request({
    url: `/code-rule/validate/${ruleCode}`,
    method: 'post',
    data: { code, parentCode }
  })
}
