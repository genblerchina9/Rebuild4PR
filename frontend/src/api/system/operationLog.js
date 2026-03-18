import request from '@/utils/request'

/**
 * 分页查询操作日志
 */
export function getLogPage(params) {
  return request({
    url: '/operation-log/page',
    method: 'get',
    params
  })
}

/**
 * 查询日志详情
 */
export function getLogDetail(logId) {
  return request({
    url: `/operation-log/${logId}`,
    method: 'get'
  })
}

/**
 * 导出操作日志
 */
export function exportLogs(params) {
  return request({
    url: '/operation-log/export',
    method: 'post',
    params,
    responseType: 'blob'
  })
}

/**
 * 清空操作日志
 */
export function cleanLogs() {
  return request({
    url: '/operation-log/clean',
    method: 'delete'
  })
}

/**
 * 删除指定时间范围的日志
 */
export function deleteLogs(params) {
  return request({
    url: '/operation-log/delete',
    method: 'delete',
    params
  })
}

/**
 * 获取操作统计
 */
export function getStatistics() {
  return request({
    url: '/operation-log/statistics',
    method: 'get'
  })
}

/**
 * 获取最近操作日志
 */
export function getRecentLogs(limit = 10) {
  return request({
    url: '/operation-log/recent',
    method: 'get',
    params: { limit }
  })
}
