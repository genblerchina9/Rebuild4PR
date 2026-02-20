package com.mallmanagesystem.service.impl;

import com.mallmanagesystem.common.BusinessException;
import com.mallmanagesystem.entity.MerchantContract;
import com.mallmanagesystem.service.IContractApprovalService;
import com.mallmanagesystem.service.IContractMonthlyFeeService;
import com.mallmanagesystem.service.IContractPaymentPlanService;
import com.mallmanagesystem.service.IMerchantContractService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 合同审批服务桩实现
 * <p>
 * 当前为简易桩实现，直接变更合同状态和审批状态。
 * 后续对接 IWorkflowService 时，在此处启动流程实例并由回调驱动状态变更。
 * </p>
 *
 * @author system
 * @version 1.0.0
 * @since 2026-02-15
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ContractApprovalServiceImpl implements IContractApprovalService {

    private final IMerchantContractService merchantContractService;
    private final IContractMonthlyFeeService monthlyFeeService;
    private final IContractPaymentPlanService paymentPlanService;

    // TODO: 对接工作流引擎时注入 IWorkflowService
    // private final IWorkflowService workflowService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean submitForApproval(Long contractId, Long submitterId) {
        MerchantContract contract = getContractOrThrow(contractId);

        // 校验：仅草稿状态可提交审批
        if (!"DRAFT".equals(contract.getContractStatus())) {
            throw BusinessException.badRequest("仅草稿状态的合同可以提交审批，当前状态: " + contract.getContractStatus());
        }

        // TODO: 对接工作流引擎时，在此启动审批流程
        // Long instanceId = workflowService.startProcess(
        //     "contract_approval", "CONTRACT", contractId,
        //     "合同审批-" + contract.getContractNo(), Map.of("submitterId", submitterId));
        // contract.setApprovalInstanceId(instanceId);

        // 桩实现：直接将合同状态改为 PENDING
        contract.setContractStatus("PENDING");
        contract.setApprovalStatus("PENDING");
        boolean result = merchantContractService.updateById(contract);

        log.info("合同审批已提交, contractId={}, contractNo={}, submitterId={}",
                contractId, contract.getContractNo(), submitterId);
        return result;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean approve(Long contractId, Long approverId, String remark) {
        MerchantContract contract = getContractOrThrow(contractId);

        // 校验：仅待审批状态可审批通过
        if (!"PENDING".equals(contract.getContractStatus())) {
            throw BusinessException.badRequest("仅待审批状态的合同可以审批通过，当前状态: " + contract.getContractStatus());
        }

        // TODO: 对接工作流引擎时，在此完成审批任务
        // workflowService.completeTask(taskId, "APPROVE", remark);

        // 桩实现：直接将合同状态改为 ACTIVE
        contract.setContractStatus("ACTIVE");
        contract.setApprovalStatus("APPROVED");
        boolean result = merchantContractService.updateById(contract);

        // ========== 自动生成首期账单 ==========
        if (result) {
            try {
                generateFirstPeriodBilling(contractId);
                log.info("合同生效，首期账单自动生成成功, contractId={}", contractId);
            } catch (Exception e) {
                // 账单生成失败不影响合同生效，记录日志
                log.error("首期账单自动生成失败, contractId={}, error={}", contractId, e.getMessage(), e);
                // 可选：发送通知给相关人员处理
            }
        }

        log.info("合同审批通过, contractId={}, contractNo={}, approverId={}, remark={}",
                contractId, contract.getContractNo(), approverId, remark);
        return result;
    }

    /**
     * 生成首期账单（首期月度费用 + 首期应付计划）
     */
    private void generateFirstPeriodBilling(Long contractId) {
        // 1. 生成月度费用
        monthlyFeeService.generateMonthlyFee(contractId);

        // 2. 生成首期应付计划
        paymentPlanService.generateFirstPeriodPlan(contractId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean reject(Long contractId, Long approverId, String remark) {
        MerchantContract contract = getContractOrThrow(contractId);

        // 校验：仅待审批状态可驳回
        if (!"PENDING".equals(contract.getContractStatus())) {
            throw BusinessException.badRequest("仅待审批状态的合同可以驳回，当前状态: " + contract.getContractStatus());
        }

        // TODO: 对接工作流引擎时，在此完成驳回任务
        // workflowService.completeTask(taskId, "REJECT", remark);

        // 桩实现：直接将合同状态退回 DRAFT
        contract.setContractStatus("DRAFT");
        contract.setApprovalStatus("REJECTED");
        boolean result = merchantContractService.updateById(contract);

        log.info("合同审批驳回, contractId={}, contractNo={}, approverId={}, remark={}",
                contractId, contract.getContractNo(), approverId, remark);
        return result;
    }

    /**
     * 查询合同，不存在则抛异常
     */
    private MerchantContract getContractOrThrow(Long contractId) {
        if (contractId == null) {
            throw BusinessException.badRequest("合同ID不能为空");
        }
        MerchantContract contract = merchantContractService.getById(contractId);
        if (contract == null) {
            throw BusinessException.notFound("合同不存在, id=" + contractId);
        }
        return contract;
    }
}
