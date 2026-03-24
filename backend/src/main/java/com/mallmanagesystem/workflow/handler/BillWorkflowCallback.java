package com.mallmanagesystem.workflow.handler;

import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.mallmanagesystem.entity.ContractPaymentPlan;
import com.mallmanagesystem.entity.MerchantContract;
import com.mallmanagesystem.mapper.ContractPaymentPlanMapper;
import com.mallmanagesystem.mapper.MerchantContractMapper;
import com.mallmanagesystem.notification.NotificationHelper;
import com.mallmanagesystem.service.IMerchantAccountService;
import com.mallmanagesystem.workflow.entity.WfTask;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * 账单工作流回调
 * <p>
 * 处理账单审批流程中的状态变更和通知发送
 * </p>
 *
 * @author system
 * @version 1.0.0
 * @since 2026-03-12
 */
@Slf4j
@Component
public class BillWorkflowCallback implements WorkflowBusinessCallback {

    @Resource
    private ContractPaymentPlanMapper paymentPlanMapper;

    @Resource
    private NotificationHelper notificationHelper;

    @Resource
    private MerchantContractMapper merchantContractMapper;

    @Resource
    private IMerchantAccountService merchantAccountService;

    @Override
    public String getBusinessType() {
        return "BILL";
    }

    @Override
    public void onProcessStart(Long businessId, Long processInstanceId) {
        log.info("账单审批流程开始: businessId={}, processInstanceId={}", businessId, processInstanceId);

        try {
            ContractPaymentPlan bill = paymentPlanMapper.selectById(businessId);
            if (bill == null) {
                log.warn("账单不存在，无法启动审批流程: businessId={}", businessId);
                return;
            }

            // 更新账单状态为审批中
            LambdaUpdateWrapper<ContractPaymentPlan> updateWrapper = new LambdaUpdateWrapper<>();
            updateWrapper.eq(ContractPaymentPlan::getId, businessId)
                    .set(ContractPaymentPlan::getStatus, "REVIEWING")
                    .set(ContractPaymentPlan::getApprovalStatus, "APPROVING")
                    .set(ContractPaymentPlan::getApprovalInstanceId, processInstanceId);
            paymentPlanMapper.update(null, updateWrapper);

            log.debug("账单状态更新为审批中: businessId={}, billNo={}", businessId, bill.getBillNo());

            // 注意：不再发送 BILL_APPROVAL_SUBMITTED 通知
            // WorkflowNotificationListener.onTaskCreated 会自动发送 WORKFLOW_TASK_ASSIGNED 通知给审批人
            // 避免重复通知
        } catch (Exception e) {
            log.error("更新账单状态失败: businessId={}, error={}", businessId, e.getMessage(), e);
        }
    }

    @Override
    public void onApproved(Long businessId, String comment, Map<String, Object> variables) {
        log.info("账单审批通过: businessId={}, comment={}", businessId, comment);

        try {
            ContractPaymentPlan bill = paymentPlanMapper.selectById(businessId);
            if (bill == null) {
                log.warn("账单不存在，无法完成审批: businessId={}", businessId);
                return;
            }

            // 更新账单状态为已确认，审批状态为已通过
            LambdaUpdateWrapper<ContractPaymentPlan> updateWrapper = new LambdaUpdateWrapper<>();
            updateWrapper.eq(ContractPaymentPlan::getId, businessId)
                    .set(ContractPaymentPlan::getStatus, "CONFIRMED")
                    .set(ContractPaymentPlan::getApprovalStatus, "APPROVED");
            paymentPlanMapper.update(null, updateWrapper);

            log.debug("账单状态更新为已确认: businessId={}, billNo={}", businessId, bill.getBillNo());

            // 通知财务经理账单已确认（仅在流程最终完成时发送，财务经理已在 finance_approve 节点收到待办通知）
            // 注意：finance_approve 节点配置了 notifyAssignee=true，财务经理的任务创建时已收到通知
            // 此处仅补充通知财务经理流程已最终确认，避免重复通知财务经理（finance_approve 节点通知 + 此处）
            // 如果希望财务经理只在最终完成时收到通知，可取消下面的注释：
            // try {
            //     notificationHelper.notify("BILL_CONFIRMED", businessId, bill.getBillNo());
            // } catch (Exception e) {
            //     log.warn("发送账单确认通知失败: businessId={}, error={}", businessId, e.getMessage());
            // }

            // 通知商户账单已确认（通过 contractId 查找商户用户）
            try {
                List<Long> merchantUserIds = resolveMerchantUserIds(bill);
                if (merchantUserIds != null && !merchantUserIds.isEmpty()) {
                    notificationHelper.notifyUsers("BILL_READY_FOR_CONFIRM", merchantUserIds, businessId, bill.getBillNo());
                }
            } catch (Exception e) {
                log.warn("发送商户通知失败: businessId={}, error={}", businessId, e.getMessage());
            }
        } catch (Exception e) {
            log.error("处理账单审批通过失败: businessId={}, error={}", businessId, e.getMessage(), e);
        }
    }

    @Override
    public void onRejected(Long businessId, String comment, Map<String, Object> variables) {
        log.info("账单审批驳回: businessId={}, comment={}", businessId, comment);

        try {
            ContractPaymentPlan bill = paymentPlanMapper.selectById(businessId);
            if (bill == null) {
                log.warn("账单不存在，无法处理驳回: businessId={}", businessId);
                return;
            }

            // 更新账单状态退回到待付，审批状态为已驳回
            // 注意：保留 approvalInstanceId 以便查看审批历史记录
            LambdaUpdateWrapper<ContractPaymentPlan> updateWrapper = new LambdaUpdateWrapper<>();
            updateWrapper.eq(ContractPaymentPlan::getId, businessId)
                    .set(ContractPaymentPlan::getStatus, "PENDING")
                    .set(ContractPaymentPlan::getApprovalStatus, "REJECTED");
            paymentPlanMapper.update(null, updateWrapper);

            log.debug("账单状态退回到待审核: businessId={}, billNo={}", businessId, bill.getBillNo());

            // 注意：不再发送 BILL_REJECTED 通知
            // WorkflowNotificationListener.onProcessCompleted 会自动发送驳回通知给申请人
            // 避免重复通知
        } catch (Exception e) {
            log.error("处理账单审批驳回失败: businessId={}, error={}", businessId, e.getMessage(), e);
        }
    }

    @Override
    public void onTaskComplete(Long businessId, WfTask task, String action) {
        log.info("账单审批任务完成: businessId={}, taskId={}, action={}", businessId, task.getId(), action);

        try {
            ContractPaymentPlan bill = paymentPlanMapper.selectById(businessId);
            if (bill == null) {
                log.warn("账单不存在: businessId={}", businessId);
                return;
            }

            // 根据节点发送不同通知
            String nodeId = task.getNodeId();
            if ("APPROVE".equals(action)) {
                if ("operation_approve".equals(nodeId)) {
                    // 营运审批通过，通过 notifyUsers 直接通知财务经理（不走模板的 recipientRoles，避免与 finance_approve 节点通知重复）
                    // finance_approve 节点的 notifyAssignee=true 已通过 WorkflowNodeNotificationHandler 通知财务经理
                    // 此处额外通知财务经理：让他知道营运已通过，任务即将到达
                    // 但由于 finance_approve 节点也会通知财务经理（待办通知），此处注释掉以避免重复
                    // try {
                    //     notificationHelper.notifyUsers("BILL_OPERATION_APPROVED", merchantUserIds, businessId, bill.getBillNo());
                    // } catch (Exception e) {
                    //     log.warn("发送营运通过通知失败: businessId={}, error={}", businessId, e.getMessage());
                    // }
                }
            }
        } catch (Exception e) {
            log.error("处理任务完成回调失败: businessId={}, error={}", businessId, e.getMessage(), e);
        }
    }

    @Override
    public void onProcessWithdraw(Long businessId, String comment) {
        log.info("账单审批流程撤回: businessId={}, comment={}", businessId, comment);

        try {
            ContractPaymentPlan bill = paymentPlanMapper.selectById(businessId);
            if (bill == null) {
                log.warn("账单不存在，无法处理撤回: businessId={}", businessId);
                return;
            }

            // 更新账单状态退回到待付，审批状态为待提交
            LambdaUpdateWrapper<ContractPaymentPlan> updateWrapper = new LambdaUpdateWrapper<>();
            updateWrapper.eq(ContractPaymentPlan::getId, businessId)
                    .set(ContractPaymentPlan::getStatus, "PENDING")
                    .set(ContractPaymentPlan::getApprovalStatus, "PENDING")
                    .set(ContractPaymentPlan::getApprovalInstanceId, null);
            paymentPlanMapper.update(null, updateWrapper);

            log.debug("账单状态退回到待审核: businessId={}, billNo={}", businessId, bill.getBillNo());
        } catch (Exception e) {
            log.error("处理账单审批撤回失败: businessId={}, error={}", businessId, e.getMessage(), e);
        }
    }

    @Override
    public String getBusinessTitle(Long businessId) {
        try {
            ContractPaymentPlan bill = paymentPlanMapper.selectById(businessId);
            if (bill != null) {
                return "账单审批-" + bill.getBillNo();
            }
        } catch (Exception e) {
            log.warn("获取账单标题失败: businessId={}, error={}", businessId, e.getMessage());
        }
        return "账单审批-" + businessId;
    }

    @Override
    public String getBusinessUrl(Long businessId) {
        return "/bill/detail/" + businessId;
    }

    /**
     * 通过账单关联的合同查找商户用户ID列表
     */
    private List<Long> resolveMerchantUserIds(ContractPaymentPlan bill) {
        if (bill.getContractId() == null) {
            return Collections.emptyList();
        }
        try {
            MerchantContract contract = merchantContractMapper.selectById(bill.getContractId());
            if (contract != null && contract.getMerchantId() != null) {
                return merchantAccountService.getUserIdsByMerchantId(contract.getMerchantId());
            }
        } catch (Exception e) {
            log.warn("解析商户用户失败: contractId={}, error={}", bill.getContractId(), e.getMessage());
        }
        return Collections.emptyList();
    }
}
