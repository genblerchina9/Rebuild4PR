package com.mallmanagesystem.service.impl;

import com.mallmanagesystem.common.BusinessException;
import com.mallmanagesystem.entity.MerchantContract;
import com.mallmanagesystem.entity.MerchantIntention;
import com.mallmanagesystem.mapper.MerchantIntentionMapper;
import com.mallmanagesystem.notification.NotificationHelper;
import com.mallmanagesystem.service.IContractApprovalService;
import com.mallmanagesystem.service.IContractHistoryService;
import com.mallmanagesystem.service.IContractPaymentPlanService;
import com.mallmanagesystem.service.IMerchantContractService;
import com.mallmanagesystem.service.IMerchantProductService;
import com.mallmanagesystem.service.IRenovationService;
import com.mallmanagesystem.workflow.service.IWorkflowService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.Map;

/**
 * 合同审批服务实现
 * <p>
 * 已对接工作流引擎。submitForApproval 会启动审批流程，
 * 审批通过/驳回由工作流回调 ContractWorkflowCallback 驱动。
 * 当工作流服务不可用时，自动降级为直接变更状态。
 * </p>
 *
 * @author system
 * @version 2.0.0
 * @since 2026-02-15
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ContractApprovalServiceImpl implements IContractApprovalService {

    private final IMerchantContractService merchantContractService;
    private final IContractPaymentPlanService paymentPlanService;
    private final IMerchantProductService merchantProductService;
    private final IRenovationService renovationService;
    private final IContractHistoryService contractHistoryService;
    private final MerchantIntentionMapper merchantIntentionMapper;
    private final NotificationHelper notificationHelper;

    /**
     * 工作流服务（可选依赖，不存在时降级为桩实现）
     */
    @Autowired(required = false)
    private IWorkflowService workflowService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean submitForApproval(Long contractId, Long submitterId) {
        MerchantContract contract = getContractOrThrow(contractId);

        // 校验：仅草稿状态可提交审批
        if (!"DRAFT".equals(contract.getContractStatus())) {
            throw BusinessException.badRequest("仅草稿状态的合同可以提交审批，当前状态: " + contract.getContractStatus());
        }

        if (workflowService != null) {
            // 工作流模式：启动审批流程，引擎会触发 onProcessStart 回调更新状态
            Map<String, Object> variables = new HashMap<>();
            variables.put("submitterId", submitterId);
            variables.put("contractNo", contract.getContractNo());

            // 根据合同类型动态确定业务类型，支持子类型独立审批流程
            String businessType = "CONTRACT";
            if ("RENEWAL".equals(contract.getContractType())) {
                businessType = "CONTRACT_RENEWAL";
            } else if ("AMENDMENT".equals(contract.getContractType())) {
                businessType = "CONTRACT_AMENDMENT";
            }

            try {
                // processKey 传 null，由 wf_business_process 配置自动解析（支持父类型回退）
                Long instanceId = workflowService.startProcess(
                        null, businessType, contractId,
                        "合同审批-" + contract.getContractNo(), variables, contract.getMerchantId());
                log.info("合同审批流程已启动, contractId={}, contractNo={}, processInstanceId={}",
                        contractId, contract.getContractNo(), instanceId);
            } catch (Exception e) {
                log.warn("工作流启动失败，降级为直接审批模式, contractId={}, error={}", contractId, e.getMessage());
                // 降级：直接变更状态
                contract.setContractStatus("PENDING");
                contract.setApprovalStatus("PENDING");
                merchantContractService.updateById(contract);
            }
        } else {
            // 降级模式：直接将合同状态改为 PENDING
            log.info("工作流服务不可用，使用降级模式");
            contract.setContractStatus("PENDING");
            contract.setApprovalStatus("PENDING");
            merchantContractService.updateById(contract);
        }

        log.info("合同审批已提交, contractId={}, contractNo={}, submitterId={}",
                contractId, contract.getContractNo(), submitterId);

        notificationHelper.notify("CONTRACT_SUBMITTED", contractId, contract.getContractNo());

        return true;
    }

    /**
     * 审批通过（降级入口）
     * <p>
     * 工作流场景下，审批通过由引擎回调 ContractWorkflowCallback.onApproved() 驱动。
     * 此方法仅作为无工作流时的降级入口。
     * </p>
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean approve(Long contractId, Long approverId, String remark) {
        MerchantContract contract = getContractOrThrow(contractId);

        // 校验：仅待审批状态可审批通过
        if (!"PENDING".equals(contract.getContractStatus())) {
            throw BusinessException.badRequest("仅待审批状态的合同可以审批通过，当前状态: " + contract.getContractStatus());
        }

        // 续签合同：如果原合同尚未到期，进入"待生效"状态；否则直接生效
        if ("RENEWAL".equals(contract.getContractType()) && contract.getParentContractId() != null) {
            MerchantContract parentContract = merchantContractService.getById(contract.getParentContractId());
            boolean parentStillActive = parentContract != null
                    && "ACTIVE".equals(parentContract.getContractStatus())
                    && parentContract.getContractEnd() != null
                    && !parentContract.getContractEnd().isBefore(java.time.LocalDate.now());
            if (parentStillActive) {
                contract.setContractStatus("PENDING_EFFECTIVE");
                log.info("续签审批通过(降级)，原合同未到期，续签合同进入待生效: renewalId={}, parentEnd={}",
                        contractId, parentContract.getContractEnd());
            } else {
                contract.setContractStatus("ACTIVE");
            }
        } else {
            contract.setContractStatus("ACTIVE");
        }
        contract.setApprovalStatus("APPROVED");
        boolean result = merchantContractService.updateById(contract);

        if (result) {
            // 续签合同：保存历史快照；仅当续签合同直接ACTIVE时才归档原合同
            if ("RENEWAL".equals(contract.getContractType()) && contract.getParentContractId() != null) {
                try {
                    MerchantContract parentContract = merchantContractService.getById(contract.getParentContractId());
                    if (parentContract != null && !"ARCHIVED".equals(parentContract.getContractStatus())) {
                        int parentVersion = parentContract.getVersion() != null ? parentContract.getVersion() : 1;
                        contractHistoryService.saveSnapshot(parentContract.getId(), parentVersion,
                                "RENEWAL", contract.getId(),
                                "续签审批通过 → " + contract.getContractNo(), contract.getCreateBy());
                        // 仅当续签合同直接生效时归档原合同；待生效时原合同继续ACTIVE，等定时任务归档
                        if ("ACTIVE".equals(contract.getContractStatus())) {
                            parentContract.setContractStatus("ARCHIVED");
                            merchantContractService.updateById(parentContract);
                            log.info("续签审批通过(降级)，原合同已归档: parentId={}", parentContract.getId());
                        } else {
                            log.info("续签审批通过(降级)，续签合同待生效，原合同保持ACTIVE: parentId={}", parentContract.getId());
                        }
                    }
                } catch (Exception e) {
                    log.error("续签归档原合同失败(降级), parentId={}", contract.getParentContractId(), e);
                }
            }

            // 新签合同初始存档
            if ("NEW".equals(contract.getContractType()) || contract.getContractType() == null) {
                try {
                    contractHistoryService.saveSnapshot(contractId, 1, "INITIAL",
                            null, "合同首次生效", contract.getCreateBy());
                } catch (Exception e) {
                    log.error("保存初始快照失败(降级), contractId={}", contractId, e);
                }
            }

            // 合同生效后，将关联意向状态标记为 CONVERTED
            if (contract.getIntentionId() != null) {
                try {
                    MerchantIntention intention = merchantIntentionMapper.selectById(contract.getIntentionId());
                    if (intention != null && "ACTIVE".equals(intention.getIntentionStatus())) {
                        intention.setIntentionStatus("CONVERTED");
                        merchantIntentionMapper.updateById(intention);
                        log.info("意向状态已更新为CONVERTED, intentionId={}", contract.getIntentionId());
                    }
                } catch (Exception e) {
                    log.error("更新意向状态失败, intentionId={}", contract.getIntentionId(), e);
                }
            }

            // 合同生效后自动生成首期正式账单
            try {
                paymentPlanService.generateFirstPeriodPlan(contractId);
                log.info("合同生效，首期账单生成成功, contractId={}", contractId);
            } catch (Exception e) {
                log.error("首期账单生成失败, contractId={}, error={}", contractId, e.getMessage(), e);
            }

            // 自动建档默认商品
            try {
                merchantProductService.generateDefaultProduct(contract);
                log.info("合同生效，商品自动建档成功, contractId={}", contractId);
            } catch (Exception e) {
                log.error("商品自动建档失败, contractId={}, error={}", contractId, e.getMessage(), e);
            }

            // 自动创建开业筹备记录
            try {
                renovationService.createFromContract(contract);
            } catch (Exception e) {
                log.error("开业筹备记录创建失败, contractId={}, error={}", contractId, e.getMessage(), e);
            }
        }

        log.info("合同审批通过(降级模式), contractId={}, contractNo={}, approverId={}, remark={}",
                contractId, contract.getContractNo(), approverId, remark);

        notificationHelper.notify("CONTRACT_APPROVED", contractId, contract.getContractNo(), contract.getCreateBy());

        return result;
    }

    /**
     * 审批驳回（降级入口）
     * <p>
     * 工作流场景下，审批驳回由引擎回调 ContractWorkflowCallback.onRejected() 驱动。
     * 此方法仅作为无工作流时的降级入口。
     * </p>
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean reject(Long contractId, Long approverId, String remark) {
        MerchantContract contract = getContractOrThrow(contractId);

        // 校验：仅待审批状态可驳回
        if (!"PENDING".equals(contract.getContractStatus())) {
            throw BusinessException.badRequest("仅待审批状态的合同可以驳回，当前状态: " + contract.getContractStatus());
        }

        // 直接将合同状态退回 DRAFT（降级模式）
        contract.setContractStatus("DRAFT");
        contract.setApprovalStatus("REJECTED");
        boolean result = merchantContractService.updateById(contract);

        log.info("合同审批驳回(降级模式), contractId={}, contractNo={}, approverId={}, remark={}",
                contractId, contract.getContractNo(), approverId, remark);

        notificationHelper.notify("CONTRACT_REJECTED", contractId, contract.getContractNo(), contract.getCreateBy());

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
