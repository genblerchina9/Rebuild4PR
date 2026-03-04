package com.mallmanagesystem.workflow.handler;

import com.mallmanagesystem.entity.WorkOrder;
import com.mallmanagesystem.notification.NotificationHelper;
import com.mallmanagesystem.service.IDispatchService;
import com.mallmanagesystem.service.IWorkOrderService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * 工单审批工作流回调
 *
 * @author system
 * @since 2026-03-03
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class WorkOrderWorkflowCallback implements WorkflowBusinessCallback {

    private final IWorkOrderService workOrderService;
    private final IDispatchService dispatchService;
    private final NotificationHelper notificationHelper;

    @Override
    public String getBusinessType() {
        return "WORK_ORDER";
    }

    @Override
    public void onProcessStart(Long businessId, Long processInstanceId) {
        log.info("工单审批流程启动: orderId={}, processInstanceId={}", businessId, processInstanceId);
        WorkOrder order = workOrderService.getById(businessId);
        if (order != null) {
            order.setApprovalInstanceId(processInstanceId);
            order.setApprovalStatus("PENDING");
            order.setStatus("PENDING_APPROVAL");
            workOrderService.updateById(order);
        }
    }

    @Override
    public void onApproved(Long businessId, String comment, Map<String, Object> variables) {
        log.info("工单审批通过: orderId={}", businessId);
        WorkOrder order = workOrderService.getById(businessId);
        if (order == null) return;

        order.setApprovalStatus("APPROVED");
        order.setStatus("PENDING");
        workOrderService.updateById(order);

        // 审批通过后自动派单
        try {
            workOrderService.autoAssignOrder(businessId);
        } catch (Exception e) {
            log.warn("审批通过后自动派单失败: {}", e.getMessage());
        }

        // 通知创建人
        try {
            notificationHelper.notify("WORK_ORDER_APPROVED", businessId,
                    order.getOrderNo(), order.getCreateBy());
        } catch (Exception e) {
            log.warn("发送审批通过通知失败: {}", e.getMessage());
        }
    }

    @Override
    public void onRejected(Long businessId, String comment, Map<String, Object> variables) {
        log.info("工单审批驳回: orderId={}", businessId);
        WorkOrder order = workOrderService.getById(businessId);
        if (order == null) return;

        order.setApprovalStatus("REJECTED");
        order.setStatus("PENDING");
        order.setApprovalInstanceId(null);
        workOrderService.updateById(order);

        try {
            notificationHelper.notify("WORK_ORDER_REJECTED", businessId,
                    order.getOrderNo(), order.getCreateBy());
        } catch (Exception e) {
            log.warn("发送审批驳回通知失败: {}", e.getMessage());
        }
    }

    @Override
    public void onProcessWithdraw(Long businessId, String comment) {
        log.info("工单审批撤回: orderId={}", businessId);
        WorkOrder order = workOrderService.getById(businessId);
        if (order == null) return;

        order.setStatus("PENDING");
        order.setApprovalStatus(null);
        order.setApprovalInstanceId(null);
        workOrderService.updateById(order);
    }

    @Override
    public String getBusinessTitle(Long businessId) {
        WorkOrder order = workOrderService.getById(businessId);
        if (order != null) {
            return "工单审批-" + order.getOrderNo();
        }
        return "工单审批-" + businessId;
    }

    @Override
    public String getBusinessUrl(Long businessId) {
        return "/property/workorder?id=" + businessId;
    }
}
