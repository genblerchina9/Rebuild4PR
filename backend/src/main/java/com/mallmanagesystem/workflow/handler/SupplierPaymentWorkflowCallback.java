package com.mallmanagesystem.workflow.handler;

import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.mallmanagesystem.entity.PaymentRecord;
import com.mallmanagesystem.mapper.PaymentRecordMapper;
import com.mallmanagesystem.notification.NotificationHelper;
import com.mallmanagesystem.workflow.entity.WfTask;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.Map;

/**
 * 供应商付款工作流回调
 */
@Slf4j
@Component
public class SupplierPaymentWorkflowCallback implements WorkflowBusinessCallback {

    @Resource
    private PaymentRecordMapper paymentRecordMapper;

    @Resource
    private NotificationHelper notificationHelper;

    @Override
    public String getBusinessType() {
        return "SUPPLIER_PAYMENT";
    }

    @Override
    public void onProcessStart(Long businessId, Long processInstanceId) {
        log.info("供应商付款审批流程开始: paymentRecordId={}, processInstanceId={}", businessId, processInstanceId);
        updatePaymentStatus(businessId, "REVIEWING");
    }

    @Override
    public void onApproved(Long businessId, String comment, Map<String, Object> variables) {
        log.info("供应商付款审批通过: paymentRecordId={}", businessId);
        updatePaymentStatus(businessId, "CONFIRMED");

        try {
            PaymentRecord record = paymentRecordMapper.selectById(businessId);
            if (record != null) {
                String bizNo = record.getBankReceiptNo() != null ? record.getBankReceiptNo() : "PAY-" + businessId;
                notificationHelper.notify("PAYMENT_APPROVED", businessId, bizNo, record.getCreateBy());
            }
        } catch (Exception e) {
            log.warn("发送付款审批通过通知失败: {}", e.getMessage());
        }
    }

    @Override
    public void onRejected(Long businessId, String comment, Map<String, Object> variables) {
        log.info("供应商付款审批驳回: paymentRecordId={}", businessId);
        updatePaymentStatus(businessId, "REJECTED");

        try {
            PaymentRecord record = paymentRecordMapper.selectById(businessId);
            if (record != null) {
                String bizNo = record.getBankReceiptNo() != null ? record.getBankReceiptNo() : "PAY-" + businessId;
                notificationHelper.notify("PAYMENT_REJECTED", businessId, bizNo, record.getCreateBy());
            }
        } catch (Exception e) {
            log.warn("发送付款审批驳回通知失败: {}", e.getMessage());
        }
    }

    @Override
    public void onProcessWithdraw(Long businessId, String comment) {
        log.info("供应商付款审批流程撤回: paymentRecordId={}", businessId);
        updatePaymentStatus(businessId, "PENDING");
    }

    @Override
    public String getBusinessTitle(Long businessId) {
        return "供应商付款审批-PAY-" + businessId;
    }

    @Override
    public String getBusinessUrl(Long businessId) {
        return "/finance/payment/detail?id=" + businessId;
    }

    private void updatePaymentStatus(Long paymentRecordId, String status) {
        try {
            LambdaUpdateWrapper<PaymentRecord> wrapper = new LambdaUpdateWrapper<>();
            wrapper.eq(PaymentRecord::getId, paymentRecordId)
                    .set(PaymentRecord::getStatus, status);
            paymentRecordMapper.update(null, wrapper);
        } catch (Exception e) {
            log.error("更新付款记录状态失败: paymentRecordId={}, status={}", paymentRecordId, status, e);
        }
    }
}