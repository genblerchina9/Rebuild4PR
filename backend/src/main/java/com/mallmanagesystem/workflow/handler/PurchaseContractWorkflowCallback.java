package com.mallmanagesystem.workflow.handler;

import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.mallmanagesystem.self.entity.SelfPurchaseContract;
import com.mallmanagesystem.self.mapper.SelfPurchaseContractMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * 采购合同审批工作流回调
 *
 * <p>businessType = "PURCHASE_CONTRACT"，处理采购合同的审批流程回调。</p>
 *
 * @author system
 * @since 2026-05-04
 */
@Slf4j
@Component("purchaseContractWorkflowCallback")
@RequiredArgsConstructor
public class PurchaseContractWorkflowCallback implements WorkflowBusinessCallback {

    private final SelfPurchaseContractMapper contractMapper;

    @Override
    public String getBusinessType() {
        return "PURCHASE_CONTRACT";
    }

    /**
     * 流程启动回调 - 将合同设为待审批状态
     */
    @Override
    public void onProcessStart(Long businessId, Long processInstanceId) {
        log.info("【采购合同流程启动】contractId={}, processInstanceId={}", businessId, processInstanceId);
        SelfPurchaseContract contract = contractMapper.selectById(businessId);
        if (contract == null) {
            log.warn("采购合同不存在, contractId={}", businessId);
            return;
        }

        LambdaUpdateWrapper<SelfPurchaseContract> wrapper = new LambdaUpdateWrapper<SelfPurchaseContract>();
        wrapper.eq(SelfPurchaseContract::getId, businessId)
                .set(SelfPurchaseContract::getStatus, "PENDING")
                .set(SelfPurchaseContract::getWorkflowInstanceId, processInstanceId);
        contractMapper.update(null, wrapper);
    }

    /**
     * 审批通过回调 - 合同生效
     */
    @Override
    public void onApproved(Long businessId, String comment, Map<String, Object> variables) {
        log.info("【采购合同审批通过】contractId={}, comment={}", businessId, comment);
        SelfPurchaseContract contract = contractMapper.selectById(businessId);
        if (contract == null) {
            log.warn("采购合同不存在, contractId={}", businessId);
            return;
        }

        LambdaUpdateWrapper<SelfPurchaseContract> wrapper = new LambdaUpdateWrapper<SelfPurchaseContract>();
        wrapper.eq(SelfPurchaseContract::getId, businessId)
                .set(SelfPurchaseContract::getStatus, "ACTIVE");
        contractMapper.update(null, wrapper);
    }

    /**
     * 审批驳回回调 - 退回草稿（允许重新提交）
     */
    @Override
    public void onRejected(Long businessId, String comment, Map<String, Object> variables) {
        log.info("【采购合同审批驳回】contractId={}, reason={}", businessId, comment);
        SelfPurchaseContract contract = contractMapper.selectById(businessId);
        if (contract == null) {
            log.warn("采购合同不存在, contractId={}", businessId);
            return;
        }

        LambdaUpdateWrapper<SelfPurchaseContract> wrapper = new LambdaUpdateWrapper<SelfPurchaseContract>();
        wrapper.eq(SelfPurchaseContract::getId, businessId)
                .set(SelfPurchaseContract::getStatus, "DRAFT")
                .set(SelfPurchaseContract::getWorkflowInstanceId, null);
        contractMapper.update(null, wrapper);
    }

    /**
     * 流程撤回回调 - 恢复为草稿
     */
    @Override
    public void onProcessWithdraw(Long businessId, String comment) {
        log.info("【采购合同流程撤回】contractId={}, reason={}", businessId, comment);
        SelfPurchaseContract contract = contractMapper.selectById(businessId);
        if (contract == null) {
            log.warn("采购合同不存在, contractId={}", businessId);
            return;
        }

        LambdaUpdateWrapper<SelfPurchaseContract> wrapper = new LambdaUpdateWrapper<SelfPurchaseContract>();
        wrapper.eq(SelfPurchaseContract::getId, businessId)
                .set(SelfPurchaseContract::getStatus, "DRAFT")
                .set(SelfPurchaseContract::getWorkflowInstanceId, null);
        contractMapper.update(null, wrapper);
    }

    /**
     * 流程终止回调 - 恢复为草稿
     */
    @Override
    public void onProcessTerminate(Long businessId, String comment) {
        log.info("【采购合同流程终止】contractId={}, reason={}", businessId, comment);
        SelfPurchaseContract contract = contractMapper.selectById(businessId);
        if (contract == null) {
            log.warn("采购合同不存在, contractId={}", businessId);
            return;
        }

        LambdaUpdateWrapper<SelfPurchaseContract> wrapper = new LambdaUpdateWrapper<SelfPurchaseContract>();
        wrapper.eq(SelfPurchaseContract::getId, businessId)
                .set(SelfPurchaseContract::getStatus, "DRAFT")
                .set(SelfPurchaseContract::getWorkflowInstanceId, null);
        contractMapper.update(null, wrapper);
    }

    @Override
    public void onTaskCreated(Long businessId, String nodeName, Long assigneeId, String assigneeName) {
        log.info("【采购合同待办任务】contractId={}, nodeName={}, assignee={}({})",
                businessId, nodeName, assigneeName, assigneeId);
    }

    @Override
    public String getBusinessTitle(Long businessId) {
        SelfPurchaseContract contract = contractMapper.selectById(businessId);
        if (contract != null) {
            return "采购合同审批-" + contract.getContractNo();
        }
        return "采购合同审批-" + businessId;
    }

    @Override
    public String getBusinessUrl(Long businessId) {
        return "/self/purchase-contract?id=" + businessId;
    }
}
