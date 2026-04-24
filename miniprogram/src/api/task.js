import request from '@/utils/request'

/** 通过业务类型和业务ID获取待办任务ID */
export function getTodoTaskIdByBusiness(businessType, businessId) {
  return request.get('/workflow/task/todo/by-business', {
    businessType: businessType,
    businessId: businessId
  })
}
