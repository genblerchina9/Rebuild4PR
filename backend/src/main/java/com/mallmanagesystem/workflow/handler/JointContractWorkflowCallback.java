package com.mallmanagesystem.workflow.handler;

import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.mallmanagesystem.joint.entity.JointContract;
import com.mallmanagesystem.joint.service.IJointContractService;
import com.mallmanagesystem.service.IMerchantProductService;
import com.mallmanagesystem.entity.MerchantProduct;
import com.mallmanagesystem.workflow.entity.WfTask;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

/**
 * 联营合同审批工作流回调（父类型）
 *
 * <p>businessType = "JOINT_CONTRACT"（父类型），通过 wf_business_type 的 parent_code 回退机制，
 * 同时服务 JOINT_CONTRACT_NEW（新签）、JOINT_CONTRACT_RENEW（续签）、JOINT_CONTRACT_CHANGE（变更）三个子类型。</p>
 *
 * <p>审批通过时行为按合同类型区分：
 * <ul>
 *   <li>新签(NEW)：合同生效 + 自动按扣率批量建档商品</li>
 *   <li>续签(RENEW)：合同生效，跳过商品建档（铺位已有商品）</li>
 *   <li>变更(CHANGE)：合同生效，跳过商品建档</li>
 * </ul>
 * </p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class JointContractWorkflowCallback implements WorkflowBusinessCallback {

    private final IJointContractService jointContractService;
    private final IMerchantProductService merchantProductService;

    @Override
    public String getBusinessType() {
        return "JOINT_CONTRACT";
    }

    /**
     * 流程启动回调 - 将合同设为待审批状态
     */
    @Override
    public void onProcessStart(Long businessId, Long processInstanceId) {
        log.info("【联营合同流程启动】contractId={}, processInstanceId={}", businessId, processInstanceId);
        JointContract contract = jointContractService.getById(businessId);
        if (contract == null) {
            log.warn("联营合同不存在, contractId={}", businessId);
            return;
        }
        contract.setStatus("PENDING");
        contract.setWorkflowInstanceId(String.valueOf(processInstanceId));
        jointContractService.updateById(contract);
    }

    /**
     * 审批通过回调 - 合同生效 + 自动建档商品
     *
     * <p>仅新签合同触发商品建档（续签/变更不重复建档）。</p>
     */
    @Override
    public void onApproved(Long businessId, String comment, Map<String, Object> variables) {
        log.info("【联营合同审批通过】contractId={}, comment={}", businessId, comment);
        JointContract contract = jointContractService.getById(businessId);
        if (contract == null) {
            log.warn("联营合同不存在, contractId={}", businessId);
            return;
        }

        // 更新合同状态为生效
        contract.setStatus("EFFECTIVE");
        jointContractService.updateById(contract);

        // 仅新签合同：自动建档商品
        boolean isNew = contract.getContractType() == null || "NEW".equals(contract.getContractType());
        if (isNew) {
            try {
                List<MerchantProduct> products = merchantProductService.generateProductsForJoint(contract);
                log.info("联营合同审批通过，商品自动建档成功, contractId={}, productCount={}",
                        businessId, products != null ? products.size() : 0);
            } catch (Exception e) {
                log.error("联营合同商品自动建档失败, contractId={}, error={}", businessId, e.getMessage(), e);
            }
        }
    }

    /**
     * 审批驳回回调 - 合同退回草稿
     */
    @Override
    public void onRejected(Long businessId, String comment, Map<String, Object> variables) {
        log.info("【联营合同审批驳回】contractId={}, reason={}", businessId, comment);
        JointContract contract = jointContractService.getById(businessId);
        if (contract == null) {
            log.warn("联营合同不存在, contractId={}", businessId);
            return;
        }
        contract.setStatus("DRAFT");
        contract.setWorkflowInstanceId(null);
        jointContractService.updateById(contract);
    }

    /**
     * 流程撤回回调 - 恢复为草稿
     */
    @Override
    public void onProcessWithdraw(Long businessId, String comment) {
        log.info("【联营合同流程撤回】contractId={}, reason={}", businessId, comment);
        JointContract contract = jointContractService.getById(businessId);
        if (contract == null) {
            log.warn("联营合同不存在, contractId={}", businessId);
            return;
        }

        LambdaUpdateWrapper<JointContract> wrapper = new LambdaUpdateWrapper<JointContract>();
        wrapper.eq(JointContract::getId, businessId)
                .set(JointContract::getStatus, "DRAFT")
                .set(JointContract::getWorkflowInstanceId, null);
        jointContractService.update(wrapper);
    }

    /**
     * 流程终止回调 - 恢复为草稿
     */
    @Override
    public void onProcessTerminate(Long businessId, String comment) {
        log.info("【联营合同流程终止】contractId={}, reason={}", businessId, comment);
        JointContract contract = jointContractService.getById(businessId);
        if (contract == null) {
            log.warn("联营合同不存在, contractId={}", businessId);
            return;
        }

        LambdaUpdateWrapper<JointContract> wrapper = new LambdaUpdateWrapper<JointContract>();
        wrapper.eq(JointContract::getId, businessId)
                .set(JointContract::getStatus, "DRAFT")
                .set(JointContract::getWorkflowInstanceId, null);
        jointContractService.update(wrapper);
    }

    @Override
    public void onTaskCreated(Long businessId, String nodeName, Long assigneeId, String assigneeName) {
        log.info("【联营合同待办任务】contractId={}, nodeName={}, assignee={}({})",
                businessId, nodeName, assigneeName, assigneeId);
    }

    @Override
    public String getBusinessTitle(Long businessId) {
        JointContract contract = jointContractService.getById(businessId);
        if (contract != null) {
            return "联营合同审批-" + contract.getContractNo();
        }
        return "联营合同审批-" + businessId;
    }

    @Override
    public String getBusinessUrl(Long businessId) {
        return "/contract/joint-contract?id=" + businessId;
    }
}