package com.mallmanagesystem.workflow.handler.sample;

import com.mallmanagesystem.workflow.entity.WfTask;
import com.mallmanagesystem.workflow.handler.WorkflowBusinessCallback;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

/**
 * 合同审批工作流回调示例
 *
 * <p>这是一个示例实现，展示业务模块如何接入工作流系统。</p>
 *
 * <p>业务模块只需实现 WorkflowBusinessCallback 接口，并注册为Spring Bean，
 * 工作流引擎会自动发现并在相应事件发生时调用对应方法。</p>
 *
 * <h3>接入步骤：</h3>
 * <ol>
 *   <li>创建实现 WorkflowBusinessCallback 接口的类</li>
 *   <li>添加 @Component 注解注册为Spring Bean</li>
 *   <li>实现 getBusinessType() 返回业务类型标识（需与流程定义中的businessType一致）</li>
 *   <li>实现 onApproved() 和 onRejected() 方法处理审批结果</li>
 *   <li>可选：实现其他回调方法响应更多流程事件</li>
 * </ol>
 *
 * <h3>注意事项：</h3>
 * <ul>
 *   <li>回调方法在事务内执行，失败不会影响流程主逻辑</li>
 *   <li>建议在回调中只做必要的状态更新，复杂逻辑可通过事件监听异步处理</li>
 *   <li>业务类型(businessType)需唯一，不能重复注册</li>
 * </ul>
 *
 * @author system
 * @version 1.0.0
 */
@Slf4j
@Component
public class ContractWorkflowCallback implements WorkflowBusinessCallback {

    // 注入业务服务（示例）
    // @Autowired
    // private ContractService contractService;

    /**
     * 返回业务类型标识
     * 此值需与流程定义和启动流程时传入的businessType一致
     */
    @Override
    public String getBusinessType() {
        return "CONTRACT";
    }

    /**
     * 流程审批通过回调
     * 在这里更新业务状态为"已通过"
     *
     * @param businessId 业务ID（合同ID）
     * @param comment    最终审批意见
     * @param variables  流程变量（可获取审批过程中收集的数据）
     */
    @Override
    public void onApproved(Long businessId, String comment, Map<String, Object> variables) {
        log.info("【合同审批通过】contractId={}, comment={}", businessId, comment);

        // 示例：更新合同状态为已生效
        // contractService.approve(businessId);

        // 示例：可以从variables中获取审批过程收集的数据
        // Object approvalAmount = variables.get("approvalAmount");

        // 示例：发送通知
        // notificationService.sendContractApprovedNotification(businessId);
    }

    /**
     * 流程审批拒绝回调
     * 在这里更新业务状态为"已拒绝"
     *
     * @param businessId 业务ID（合同ID）
     * @param comment    拒绝原因
     * @param variables  流程变量
     */
    @Override
    public void onRejected(Long businessId, String comment, Map<String, Object> variables) {
        log.info("【合同审批拒绝】contractId={}, reason={}", businessId, comment);

        // 示例：更新合同状态为已拒绝
        // contractService.reject(businessId, comment);

        // 示例：发送拒绝通知
        // notificationService.sendContractRejectedNotification(businessId, comment);
    }

    /**
     * 流程启动时回调（可选）
     * 可用于更新业务状态为"审批中"
     */
    @Override
    public void onProcessStart(Long businessId, Long processInstanceId) {
        log.info("【合同流程启动】contractId={}, processInstanceId={}", businessId, processInstanceId);

        // 示例：更新合同状态为审批中
        // contractService.updateStatus(businessId, "APPROVING");

        // 示例：记录流程实例ID到业务表
        // contractService.setProcessInstanceId(businessId, processInstanceId);
    }

    /**
     * 任务创建时回调（可选）
     * 可用于发送待办通知
     */
    @Override
    public void onTaskCreated(Long businessId, String nodeName, Long assigneeId, String assigneeName) {
        log.info("【合同待办任务】contractId={}, nodeName={}, assignee={}({})",
                businessId, nodeName, assigneeName, assigneeId);

        // 示例：发送待办通知
        // notificationService.sendTodoNotification(assigneeId, "您有一份合同待审批", businessId);

        // 示例：发送短信/邮件通知
        // smsService.sendApprovalReminder(assigneeId, "合同审批", nodeName);
    }

    /**
     * 任务完成时回调（可选）
     * 可用于记录审批日志
     */
    @Override
    public void onTaskComplete(Long businessId, WfTask task, String action) {
        log.info("【合同任务完成】contractId={}, taskName={}, action={}, operator={}",
                businessId, task.getTaskName(), action, task.getAssigneeName());

        // 示例：记录审批操作日志
        // auditLogService.logApprovalAction(businessId, task, action);
    }

    /**
     * 流程撤回时回调（可选）
     */
    @Override
    public void onProcessWithdraw(Long businessId, String comment) {
        log.info("【合同流程撤回】contractId={}, reason={}", businessId, comment);

        // 示例：恢复合同状态为草稿
        // contractService.updateStatus(businessId, "DRAFT");
    }

    /**
     * 流程终止时回调（可选）
     */
    @Override
    public void onProcessTerminate(Long businessId, String comment) {
        log.info("【合同流程终止】contractId={}, reason={}", businessId, comment);

        // 示例：更新合同状态为已取消
        // contractService.updateStatus(businessId, "CANCELLED");
    }

    /**
     * 动态解析审批人（可选）
     * 根据业务数据动态确定某个节点的审批人
     *
     * @param businessId 业务ID
     * @param nodeId     节点ID
     * @return 审批人ID列表，返回null表示使用流程定义中配置的审批人
     */
    @Override
    public List<Long> resolveAssignees(Long businessId, String nodeId) {
        // 示例：根据合同金额决定审批人
        // Contract contract = contractService.getById(businessId);
        // if (contract.getAmount() > 100000) {
        //     return List.of(contract.getDeptManager(), contract.getFinanceManager());
        // }
        return null; // 返回null使用默认配置
    }

    /**
     * 获取业务标题（可选）
     * 用于在审批列表中显示业务信息
     */
    @Override
    public String getBusinessTitle(Long businessId) {
        // 示例：返回合同标题
        // return contractService.getById(businessId).getTitle();
        return "合同-" + businessId;
    }

    /**
     * 获取业务详情URL（可选）
     * 用于在审批页面跳转到业务详情
     */
    @Override
    public String getBusinessUrl(Long businessId) {
        return "/contract/detail/" + businessId;
    }

    /**
     * 回调优先级（可选）
     * 数值越小优先级越高
     */
    @Override
    public int getOrder() {
        return 0;
    }
}
