import { startProcess, checkRunningProcess } from '@/api/workflow/instance'

/**
 * 检查指定业务类型是否配置了审批流程
 * 通过尝试 checkRunningProcess 来间接判断（如果后端支持，直接查 wf_business_process 表更好）
 * 当前策略：先尝试启动，捕获"未配置流程"异常则直接执行
 */
async function checkWorkflowConfig(businessType) {
  try {
    // 尝试查询该业务类型是否有进行中的流程来验证配置
    // 如果后端提供了专门的查询接口，可以替换此处
    await checkRunningProcess({ businessType, businessId: 0 })
    return true
  } catch (error) {
    // 如果后端返回"未配置流程定义"类似错误，则认为无审批
    const msg = error?.message || error?.response?.data?.message || ''
    if (msg.includes('未配置') || msg.includes('not found') || msg.includes('未找到')) {
      return false
    }
    // 其他错误认为有配置（保守策略，避免绕过审批）
    return true
  }
}

/**
 * 提交业务操作（自动判断是否需要审批）
 *
 * @param {Object} options
 * @param {string} options.businessType - 业务类型（如 INTENTION_CONVERT）
 * @param {number|string} options.businessId - 业务ID
 * @param {string} options.businessTitle - 业务标题（审批流程显示用）
 * @param {Function} options.directAction - 无审批时直接执行的异步函数
 * @param {Object} [options.variables={}] - 流程变量
 * @returns {Promise<{needApproval: boolean, processInstanceId?: number}>}
 */
export async function submitWithWorkflow({
  businessType,
  businessId,
  businessTitle,
  businessUrl,
  directAction,
  variables = {}
}) {
  // 1. 检查该业务类型是否配置了审批流程
  const hasWorkflow = await checkWorkflowConfig(businessType)

  if (hasWorkflow) {
    // 2. 检查是否已有进行中的审批
    const runningRes = await checkRunningProcess({ businessType, businessId })
    if (runningRes.data === true || (runningRes.data && runningRes.data.id)) {
      throw new Error('该业务已有进行中的审批流程，请等待审批结果')
    }

    // 3. 发起审批流程
    const result = await startProcess({
      businessType,
      businessId: String(businessId),
      businessTitle,
      businessUrl: businessUrl || '/merchant/workbench',
      variables
    })
    return { needApproval: true, processInstanceId: result.data }
  } else {
    // 4. 无审批流程，直接执行业务操作
    await directAction()
    return { needApproval: false }
  }
}
