import request from '@/utils/request'

/**
 * 分页查询定时任务日志
 */
export function getJobLogPage(params) {
  return request({
    url: '/job-log/page',
    method: 'get',
    params
  })
}

/**
 * 获取所有已注册的任务名称
 */
export function getTaskNames() {
  return request({
    url: '/job-log/tasks',
    method: 'get'
  })
}

/**
 * 清理历史日志
 */
export function cleanJobLogs(retainDays = 30) {
  return request({
    url: '/job-log/clean',
    method: 'delete',
    params: { retainDays }
  })
}

/**
 * 手动触发指定任务
 */
export function triggerTask(taskName) {
  return request({
    url: `/job-log/trigger/${encodeURIComponent(taskName)}`,
    method: 'post'
  })
}
