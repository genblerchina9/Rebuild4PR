import request from '../utils/request'

// 微信登录
export function wxLogin(code) {
  return request.post('/public/wx/login', { code })
}

// 绑定系统账号
export function wxBind(data) {
  return request.post('/public/wx/bind', data)
}

// 解绑微信
export function wxUnbind() {
  return request.post('/mobile/wx/unbind')
}
