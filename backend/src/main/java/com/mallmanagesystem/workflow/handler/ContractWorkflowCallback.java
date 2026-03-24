package com.mallmanagesystem.workflow.handler;

import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.mallmanagesystem.entity.MerchantContract;
import com.mallmanagesystem.entity.MerchantIntention;
import com.mallmanagesystem.mapper.MerchantIntentionMapper;
import com.mallmanagesystem.notification.NotificationHelper;
import com.mallmanagesystem.service.IContractHistoryService;
import com.mallmanagesystem.service.IContractPaymentPlanService;
import com.mallmanagesystem.service.IMerchantAccountService;
import com.mallmanagesystem.service.IMerchantContractService;
import com.mallmanagesystem.service.IMerchantProductService;
import com.mallmanagesystem.service.IRenovationService;
import com.mallmanagesystem.workflow.entity.WfProcessInstance;
import com.mallmanagesystem.workflow.entity.WfTask;
import com.mallmanagesystem.workflow.mapper.WfProcessInstanceMapper;
import com.mallmanagesystem.service.IMerchantDepositService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;

/**
 * 合同审批工作流回调
 *
 * <p>接入工作流引擎的正式回调实现。
 * 工作流引擎在流程事件发生时自动调用对应方法，驱动合同状态变更。</p>
 *
 * @author system
 * @version 2.0.0
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ContractWorkflowCallback implements WorkflowBusinessCallback {

    private final IMerchantContractService merchantContractService;
    private final IContractPaymentPlanService paymentPlanService;
    private final IMerchantProductService merchantProductService;
    private final IRenovationService renovationService;
    private final IContractHistoryService contractHistoryService;
    private final IMerchantAccountService merchantAccountService;
    private final MerchantIntentionMapper merchantIntentionMapper;
    private final NotificationHelper notificationHelper;
    private final WfProcessInstanceMapper processInstanceMapper;
    private final IMerchantDepositService merchantDepositService;

    @Override
    public String getBusinessType() {
        return "CONTRACT";
    }

    /**
     * 流程启动回调 - 将合同设为待审批状态
     */
    @Override
    public void onProcessStart(Long businessId, Long processInstanceId) {
        log.info("【合同流程启动】contractId={}, processInstanceId={}", businessId, processInstanceId);
        MerchantContract contract = merchantContractService.getById(businessId);
        if (contract == null) {
            log.warn("合同不存在, contractId={}", businessId);
            return;
        }
        contract.setContractStatus("PENDING");
        contract.setApprovalStatus("PENDING");
        contract.setApprovalInstanceId(processInstanceId);
        merchantContractService.updateById(contract);
    }

    /**
     * 审批通过回调 - 合同生效 + 意向转化 + 生成首期账单
     *
     * <p>续签合同与新签合同的差异处理：
     * <ul>
     *   <li>续签：原合同保持ACTIVE直到到期，不立即归档；跳过开业筹备和商品建档（铺位已在运营）</li>
     *   <li>新签：保存初始快照；自动创建开业筹备记录和商品建档</li>
     * </ul>
     * </p>
     */
    @Override
    public void onApproved(Long businessId, String comment, Map<String, Object> variables) {
        log.info("【合同审批通过】contractId={}, comment={}", businessId, comment);
        MerchantContract contract = merchantContractService.getById(businessId);
        if (contract == null) {
            log.warn("合同不存在, contractId={}", businessId);
            return;
        }

        boolean isRenewal = "RENEWAL".equals(contract.getContractType());

        // 续签合同：如果原合同尚未到期，进入"待生效"状态
        if (isRenewal && contract.getParentContractId() != null) {
            MerchantContract parentContract = merchantContractService.getById(contract.getParentContractId());
            boolean parentStillActive = parentContract != null
                    && "ACTIVE".equals(parentContract.getContractStatus())
                    && parentContract.getContractEnd() != null
                    && !parentContract.getContractEnd().isBefore(java.time.LocalDate.now());
            if (parentStillActive) {
                contract.setContractStatus("PENDING_EFFECTIVE");
                log.info("续签审批通过，原合同未到期，续签合同进入待生效: renewalId={}, parentEnd={}",
                        businessId, parentContract.getContractEnd());
            } else {
                contract.setContractStatus("ACTIVE");
            }
        } else {
            contract.setContractStatus("ACTIVE");
        }
        contract.setApprovalStatus("APPROVED");
        merchantContractService.updateById(contract);

        // 续签合同审批通过：保存历史快照（原合同保持ACTIVE，等到期后再归档）
        if (isRenewal && contract.getParentContractId() != null) {
            try {
                MerchantContract parentContract = merchantContractService.getById(contract.getParentContractId());
                if (parentContract != null && !"ARCHIVED".equals(parentContract.getContractStatus())) {
                    // 计算结构化 diff
                    String changeDiffJson = merchantContractService.buildContractDiffJson(
                            parentContract.getId(), contract.getId());

                    // 保存原合同快照（含 diff）
                    int parentVersion = parentContract.getVersion() != null ? parentContract.getVersion() : 1;
                    contractHistoryService.saveSnapshot(parentContract.getId(), parentVersion,
                            "RENEWAL", contract.getId(),
                            "续签审批通过 → " + contract.getContractNo(), changeDiffJson, contract.getCreateBy());
                    // 原合同保持ACTIVE，不立即归档——等原合同到期后由定时任务自动归档
                    log.info("续签审批通过，原合同保持ACTIVE待到期归档: parentId={}, parentEnd={}, newId={}, newStart={}",
                            parentContract.getId(), parentContract.getContractEnd(), businessId, contract.getContractStart());
                }
            } catch (Exception e) {
                log.error("续签保存历史快照失败, parentId={}", contract.getParentContractId(), e);
            }
        }

        // 新签合同初始存档（首次生效时保存初始快照）
        if ("NEW".equals(contract.getContractType()) || contract.getContractType() == null) {
            try {
                contractHistoryService.saveSnapshot(businessId, 1, "INITIAL",
                        null, "合同首次生效", contract.getCreateBy());
            } catch (Exception e) {
                log.error("保存初始快照失败, contractId={}", businessId, e);
            }
        }

        // 关联意向状态更新为 CONVERTED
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

        // 生成首期正式账单（仅直接生效的合同，待生效合同在激活时再生成）
        if ("ACTIVE".equals(contract.getContractStatus())) {
            try {
                paymentPlanService.generateFirstPeriodPlan(businessId);
                log.info("合同生效，首期账单生成成功, contractId={}", businessId);
            } catch (Exception e) {
                log.error("首期账单生成失败, contractId={}, error={}", businessId, e.getMessage(), e);
            }
        }

        // 仅新签合同：自动建档默认商品（续签铺位已有商品，无需重复建档）
        if (!isRenewal) {
            try {
                merchantProductService.generateDefaultProduct(contract);
                log.info("合同生效，商品自动建档成功, contractId={}", businessId);
            } catch (Exception e) {
                log.error("商品自动建档失败, contractId={}, error={}", businessId, e.getMessage(), e);
            }
        }

        // 仅新签合同：自动创建开业筹备记录（续签铺位已在运营，无需重新进场）
        if (!isRenewal) {
            try {
                renovationService.createFromContract(contract);
            } catch (Exception e) {
                log.error("开业筹备记录创建失败, contractId={}, error={}", businessId, e.getMessage(), e);
            }
        }

        // 仅新签合同：自动为商户创建系统账号
        if (!isRenewal) {
            try {
                merchantAccountService.provisionMerchantAccount(contract);
            } catch (Exception e) {
                log.error("商户自动开户失败, contractId={}, error={}", businessId, e.getMessage(), e);
            }
        }

        // 发送通知给流程发起人（提交审批的人，非合同创建人）
        String notifyTarget = resolveInitiatorName(contract);
        notificationHelper.notify("CONTRACT_APPROVED", businessId, contract.getContractNo(), notifyTarget);

        // 合同审批通过后，自动生成保证金应收（检测合同中的 DEPOSIT/INTENTION 类费用项目）
        try {
            merchantDepositService.autoGenerateFromContract(
                    contract.getId(),
                    contract.getContractNo(),
                    contract.getMerchantId(),
                    contract.getMerchantName()
            );
        } catch (Exception e) {
            log.error("自动生成保证金失败, contractId={}, error={}", businessId, e.getMessage(), e);
        }
    }

    /**
     * 审批驳回回调 - 合同退回草稿
     */
    @Override
    public void onRejected(Long businessId, String comment, Map<String, Object> variables) {
        log.info("【合同审批驳回】contractId={}, reason={}", businessId, comment);
        MerchantContract contract = merchantContractService.getById(businessId);
        if (contract == null) {
            log.warn("合同不存在, contractId={}", businessId);
            return;
        }

        contract.setContractStatus("DRAFT");
        contract.setApprovalStatus("REJECTED");
        merchantContractService.updateById(contract);

        // 发送通知给流程发起人（提交审批的人，非合同创建人），并携带驳回原因
        String notifyTarget = resolveInitiatorName(contract);
        Map<String, String> extra = new HashMap<String, String>();
        extra.put("comment", comment != null ? comment : "未填写原因");
        notificationHelper.notify("CONTRACT_REJECTED", businessId, contract.getContractNo(), notifyTarget, extra);
    }

    /**
     * 流程撤回回调 - 恢复为草稿
     */
    @Override
    public void onProcessWithdraw(Long businessId, String comment) {
        log.info("【合同流程撤回】contractId={}, reason={}", businessId, comment);
        MerchantContract contract = merchantContractService.getById(businessId);
        if (contract == null) {
            log.warn("合同不存在, contractId={}", businessId);
            return;
        }

        // 使用 LambdaUpdateWrapper 显式将 null 字段写入数据库（updateById 默认跳过 null）
        LambdaUpdateWrapper<MerchantContract> wrapper = new LambdaUpdateWrapper<>();
        wrapper.eq(MerchantContract::getId, businessId)
                .set(MerchantContract::getContractStatus, "DRAFT")
                .set(MerchantContract::getApprovalStatus, null)
                .set(MerchantContract::getApprovalInstanceId, null);
        merchantContractService.update(wrapper);
    }

    /**
     * 流程终止回调 - 恢复为草稿
     */
    @Override
    public void onProcessTerminate(Long businessId, String comment) {
        log.info("【合同流程终止】contractId={}, reason={}", businessId, comment);
        MerchantContract contract = merchantContractService.getById(businessId);
        if (contract == null) {
            log.warn("合同不存在, contractId={}", businessId);
            return;
        }

        // 使用 LambdaUpdateWrapper 显式将 null 字段写入数据库（updateById 默认跳过 null）
        LambdaUpdateWrapper<MerchantContract> wrapper = new LambdaUpdateWrapper<>();
        wrapper.eq(MerchantContract::getId, businessId)
                .set(MerchantContract::getContractStatus, "DRAFT")
                .set(MerchantContract::getApprovalStatus, null)
                .set(MerchantContract::getApprovalInstanceId, null);
        merchantContractService.update(wrapper);
    }

    /**
     * 任务创建回调（日志记录）
     */
    @Override
    public void onTaskCreated(Long businessId, String nodeName, Long assigneeId, String assigneeName) {
        log.info("【合同待办任务】contractId={}, nodeName={}, assignee={}({})",
                businessId, nodeName, assigneeName, assigneeId);
    }

    /**
     * 任务完成回调（日志记录）
     */
    @Override
    public void onTaskComplete(Long businessId, WfTask task, String action) {
        log.info("【合同任务完成】contractId={}, taskName={}, action={}, operator={}",
                businessId, task.getTaskName(), action, task.getAssigneeName());
    }

    /**
     * 解析流程发起人用户名（提交审批的人）
     * 优先从流程实例获取 initiatorName，找不到则降级为 contract.createBy
     */
    private String resolveInitiatorName(MerchantContract contract) {
        if (contract.getApprovalInstanceId() != null) {
            try {
                WfProcessInstance instance = processInstanceMapper.selectById(contract.getApprovalInstanceId());
                if (instance != null && instance.getInitiatorName() != null) {
                    return instance.getInitiatorName();
                }
            } catch (Exception e) {
                log.warn("查询流程实例失败, instanceId={}", contract.getApprovalInstanceId(), e);
            }
        }
        return contract.getCreateBy();
    }

    @Override
    public String getBusinessTitle(Long businessId) {
        MerchantContract contract = merchantContractService.getById(businessId);
        if (contract != null) {
            return "合同审批-" + contract.getContractNo();
        }
        return "合同审批-" + businessId;
    }

    @Override
    public String getBusinessUrl(Long businessId) {
        return "/contract/rent?id=" + businessId;
    }
}
