import request from '@/utils/request'

// 分页查询操作日志
export function getLogPage(params) {
  return request({
    url: '/operation-log/page',
    method: 'get',
    params
  })
}

// 获取日志详情
export function getLogDetail(logId) {
  return request({
    url: `/operation-log/${logId}`,
    method: 'get'
  })
}

// 获取最近日志
export function getRecentLogs(limit) {
  return request({
    url: '/operation-log/recent',
    method: 'get',
    params: { limit }
  })
}

// 清空日志
export function cleanLogs() {
  return request({
    url: '/operation-log/clean',
    method: 'delete'
  })
}
