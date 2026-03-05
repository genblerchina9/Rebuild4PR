import request from '@/utils/request'

// 商户账号分页列表
export function getMerchantAccountPage(params) {
  return request({
    url: '/merchant/account/page',
    method: 'get',
    params
  })
}

// 新增商户账号
export function addMerchantAccount(data) {
  return request({
    url: '/merchant/account/add',
    method: 'post',
    data
  })
}

// 解绑商户账号
export function unbindMerchantAccount(userId) {
  return request({
    url: `/merchant/account/${userId}/unbind`,
    method: 'put'
  })
}

// 重置商户账号密码
export function resetMerchantPassword(userId) {
  return request({
    url: `/merchant/account/${userId}/reset-password`,
    method: 'put'
  })
}

// 搜索可绑定的用户
export function searchBindableUsers(keyword) {
  return request({
    url: '/merchant/account/search-users',
    method: 'get',
    params: { keyword }
  })
}

// 绑定已有账号到商户
export function bindExistingAccount(data) {
  return request({
    url: '/merchant/account/bind',
    method: 'post',
    data
  })
}

// 切换商户账号状态
export function toggleMerchantAccountStatus(userId, status) {
  return request({
    url: `/merchant/account/${userId}/status`,
    method: 'put',
    params: { status }
  })
}
