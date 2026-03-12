package com.mallmanagesystem.workflow.handler;

import com.mallmanagesystem.entity.ContractPaymentPlan;
import com.mallmanagesystem.mapper.ContractPaymentPlanMapper;
import com.mallmanagesystem.notification.NotificationHelper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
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

    @Override
    public String getBusinessType() {
        return "BILL";
    }

    @Override
    public void onProcessStart(Long businessId, Long processInstanceId) {
        log.info("账单审批流程开始: businessId={}, processInstanceId={}", businessId, processInstanceId);

        // 更新账单状态为审核中
        ContractPaymentPlan plan = new ContractPaymentPlan();
        plan.setId(businessId);
        plan.setStatus("REVIEWING");
        paymentPlanMapper.updateById(plan);
    }

    @Override
    public void onApproved(Long businessId, String comment, Map<String, Object> variables) {
        log.info("账单审批通过: businessId={}", businessId);

        // 更新账单状态为已确认
        ContractPaymentPlan plan = new ContractPaymentPlan();
        plan.setId(businessId);
        plan.setStatus("CONFIRMED");
        paymentPlanMapper.updateById(plan);

        // 获取账单信息用于通知
        ContractPaymentPlan bill = paymentPlanMapper.selectById(businessId);
        if (bill != null) {
            // 通知商户账单已确认，可以确认
            notificationHelper.notify("BILL_READY_FOR_CONFIRM", businessId, bill.getBillNo());
        }
    }

    @Override
    public void onRejected(Long businessId, String comment, Map<String, Object> variables) {
        log.info("账单审批驳回: businessId={}, comment={}", businessId, comment);

        // 更新账单状态退回待审核
        ContractPaymentPlan plan = new ContractPaymentPlan();
        plan.setId(businessId);
        plan.setStatus("PENDING");
        paymentPlanMapper.updateById(plan);

        // 通知提交人账单被驳回
        ContractPaymentPlan bill = paymentPlanMapper.selectById(businessId);
        if (bill != null && bill.getCreateBy() != null) {
            notificationHelper.notify("BILL_REJECTED", businessId, bill.getBillNo(), bill.getCreateBy());
        }
    }
}
