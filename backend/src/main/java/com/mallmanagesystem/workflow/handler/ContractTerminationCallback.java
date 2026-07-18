package com.mallmanagesystem.workflow.handler;

import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.mallmanagesystem.entity.ContractTermination;
import com.mallmanagesystem.notification.NotificationHelper;
import com.mallmanagesystem.service.IContractTerminationService;
import com.mallmanagesystem.service.IMerchantAccountService;
import com.mallmanagesystem.workflow.entity.WfProcessInstance;
import com.mallmanagesystem.workflow.entity.WfTask;
import com.mallmanagesystem.workflow.mapper.WfProcessInstanceMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 合同退场工作流回调
 *
 * <p>三节点审批流程：招商确认 → 财务结算确认 → 运营交还确认</p>
 * <ul>
 *   <li>招商确认通过：铺位→PENDING_EXIT, 合同→TERMINATING, 取消未来费用</li>
 *   <li>全部通过：铺位→AVAILABLE, 合同→TERMINATED, 关闭意向</li>
 *   <li>任一驳回：回退所有状态</li>
 * </ul>
 */
@Slf4j
@Component
public class ContractTerminationCallback implements WorkflowBusinessCallback {

    private final IContractTerminationService terminationService;
    private final NotificationHelper notificationHelper;
    private final WfProcessInstanceMapper processInstanceMapper;
    private final IMerchantAccountService merchantAccountService;

    public ContractTerminationCallback(@Lazy IContractTerminationService terminationService,
                                       NotificationHelper notificationHelper,
                                       WfProcessInstanceMapper processInstanceMapper,
                                       IMerchantAccountService merchantAccountService) {
        this.terminationService = terminationService;
        this.notificationHelper = notificationHelper;
        this.processInstanceMapper = processInstanceMapper;
        this.merchantAccountService = merchantAccountService;
    }

    @Override
    public String getBusinessType() {
        return "CONTRACT_TERMINATION";
    }

    /**
     * 流程启动 → 退场状态为 PENDING
     */
    @Override
    public void onProcessStart(Long businessId, Long processInstanceId) {
        log.info("【退场流程启动】terminationId={}, processInstanceId={}", businessId, processInstanceId);
        ContractTermination termination = terminationService.getById(businessId);
        if (termination == null) {
            log.warn("退场申请不存在, terminationId={}", businessId);
            return;
        }
        termination.setStatus("PENDING");
        termination.setApprovalStatus("PENDING");
        termination.setApprovalInstanceId(processInstanceId);
        terminationService.updateById(termination);

        // 发送提交通知（商管端）
        notificationHelper.notify("EXIT_SUBMITTED", businessId, termination.getTerminationNo());

        // 通知商户：退场流程已发起
        notifyMerchant("TERMINATION_NOTIFY", termination);
    }

    /**
     * 任务完成回调 - 根据节点名称触发不同业务逻辑
     */
    @Override
    public void onTaskComplete(Long businessId, WfTask task, String action) {
        String nodeName = task.getTaskName();
        log.info("【退场任务完成】terminationId={}, nodeName={}, action={}, operator={}",
                businessId, nodeName, action, task.getAssigneeName());

        // 仅在审批通过时触发业务逻辑
        if (!"approve".equals(action) && !"APPROVE".equals(action)) {
            return;
        }

        // 招商确认节点通过 → 提前释放资源
        if ("招商确认".equals(nodeName) || "node_recruitment".equals(task.getNodeId())) {
            terminationService.onRecruitmentConfirmed(businessId);
        }

        // 财务结算确认节点通过 → 仅日志
        if ("财务结算确认".equals(nodeName) || "node_finance".equals(task.getNodeId())) {
            log.info("【财务结算确认通过】terminationId={}", businessId);
        }

        // 通知商户审批进度
        ContractTermination termination = terminationService.getById(businessId);
        if (termination != null) {
            notifyMerchant("TERMINATION_PROGRESS", termination);
        }
    }

    /**
     * 审批全部通过 → 退场完成
     */
    @Override
    public void onApproved(Long businessId, String comment, Map<String, Object> variables) {
        log.info("【退场审批全部通过】terminationId={}, comment={}", businessId, comment);
        terminationService.onTerminationApproved(businessId);

        // 通知商管端
        ContractTermination termination = terminationService.getById(businessId);
        if (termination != null) {
            String notifyTarget = resolveInitiatorName(termination);
            notificationHelper.notify("EXIT_APPROVED", businessId, termination.getTerminationNo(), notifyTarget);

            // 通知商户：退场已完成
            notifyMerchant("TERMINATION_COMPLETED", termination);
        }
    }

    /**
     * 审批驳回 → 回退所有状态
     */
    @Override
    public void onRejected(Long businessId, String comment, Map<String, Object> variables) {
        log.info("【退场审批驳回】terminationId={}, reason={}", businessId, comment);
        terminationService.onTerminationRejected(businessId);

        // 通知发起人
        ContractTermination termination = terminationService.getById(businessId);
        if (termination != null) {
            String notifyTarget = resolveInitiatorName(termination);
            Map<String, String> extra = new HashMap<String, String>();
            extra.put("comment", comment != null ? comment : "未填写原因");
            notificationHelper.notify("EXIT_REJECTED", businessId, termination.getTerminationNo(), notifyTarget, extra);
        }
    }

    /**
     * 流程撤回 → 回退状态至DRAFT
     */
    @Override
    public void onProcessWithdraw(Long businessId, String comment) {
        log.info("【退场流程撤回】terminationId={}, reason={}", businessId, comment);
        terminationService.onTerminationRejected(businessId);

        // 撤回时状态设为DRAFT而非CANCELLED
        LambdaUpdateWrapper<ContractTermination> wrapper = new LambdaUpdateWrapper<>();
        wrapper.eq(ContractTermination::getId, businessId)
                .set(ContractTermination::getStatus, "DRAFT")
                .set(ContractTermination::getApprovalStatus, null)
                .set(ContractTermination::getApprovalInstanceId, null);
        terminationService.update(wrapper);
    }

    /**
     * 流程终止 → 回退状态至DRAFT
     */
    @Override
    public void onProcessTerminate(Long businessId, String comment) {
        log.info("【退场流程终止】terminationId={}, reason={}", businessId, comment);
        terminationService.onTerminationRejected(businessId);

        LambdaUpdateWrapper<ContractTermination> wrapper = new LambdaUpdateWrapper<>();
        wrapper.eq(ContractTermination::getId, businessId)
                .set(ContractTermination::getStatus, "DRAFT")
                .set(ContractTermination::getApprovalStatus, null)
                .set(ContractTermination::getApprovalInstanceId, null);
        terminationService.update(wrapper);
    }

    @Override
    public void onTaskCreated(Long businessId, String nodeName, Long assigneeId, String assigneeName) {
        log.info("【退场待办任务】terminationId={}, nodeName={}, assignee={}({})",
                businessId, nodeName, assigneeName, assigneeId);
    }

    @Override
    public String getBusinessTitle(Long businessId) {
        ContractTermination termination = terminationService.getById(businessId);
        if (termination != null) {
            return "退场审批-" + termination.getTerminationNo();
        }
        return "退场审批-" + businessId;
    }

    @Override
    public String getBusinessUrl(Long businessId) {
        ContractTermination termination = terminationService.getById(businessId);
        if (termination != null) {
            return "/contract/detail/" + termination.getContractId() + "?tab=termination";
        }
        return "/contract/detail/" + businessId;
    }

    /**
     * 通知商户用户
     */
    private void notifyMerchant(String templateKey, ContractTermination termination) {
        try {
            if (termination.getMerchantId() != null) {
                List<Long> userIds = merchantAccountService.getUserIdsByMerchantId(termination.getMerchantId());
                if (!userIds.isEmpty()) {
                    notificationHelper.notifyUsers(templateKey, userIds,
                            termination.getId(), termination.getTerminationNo());
                }
            }
        } catch (Exception e) {
            log.warn("通知商户失败, templateKey={}, terminationId={}", templateKey, termination.getId(), e);
        }
    }

    /**
     * 解析流程发起人
     */
    private String resolveInitiatorName(ContractTermination termination) {
        if (termination.getApprovalInstanceId() != null) {
            try {
                WfProcessInstance instance = processInstanceMapper.selectById(termination.getApprovalInstanceId());
                if (instance != null && instance.getInitiatorName() != null) {
                    return instance.getInitiatorName();
                }
            } catch (Exception e) {
                log.warn("查询流程实例失败, instanceId={}", termination.getApprovalInstanceId(), e);
            }
        }
        return termination.getCreateBy();
    }
}
