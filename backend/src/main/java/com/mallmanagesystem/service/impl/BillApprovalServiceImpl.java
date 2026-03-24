package com.mallmanagesystem.service.impl;

import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.mallmanagesystem.common.BusinessException;
import com.mallmanagesystem.entity.ContractPaymentPlan;
import com.mallmanagesystem.entity.MerchantContract;
import com.mallmanagesystem.mapper.ContractPaymentPlanMapper;
import com.mallmanagesystem.mapper.MerchantContractMapper;
import com.mallmanagesystem.notification.NotificationHelper;
import com.mallmanagesystem.service.IBillApprovalService;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.workflow.dto.ProcessProgressDTO;
import com.mallmanagesystem.workflow.entity.WfApprovalRecord;
import com.mallmanagesystem.workflow.service.IWorkflowService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 账单审批服务实现
 *
 * @author system
 * @version 1.0.0
 * @since 2026-03-12
 */
@Slf4j
@Service
public class BillApprovalServiceImpl implements IBillApprovalService {

    @Resource
    private ContractPaymentPlanMapper paymentPlanMapper;

    @Resource
    private MerchantContractMapper merchantContractMapper;

    @Resource
    private IWorkflowService workflowService;

    @Resource
    private NotificationHelper notificationHelper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<Void> submitForApproval(List<Long> billIds) {
        if (billIds == null || billIds.isEmpty()) {
            return Result.error("账单ID列表不能为空");
        }

        try {
            // 查询账单
            List<ContractPaymentPlan> bills = paymentPlanMapper.selectBatchIds(billIds);
            if (bills.isEmpty()) {
                return Result.error("未找到任何账单");
            }

            // 验证账单状态
            for (ContractPaymentPlan bill : bills) {
                if (!"PENDING".equals(bill.getStatus()) && !"OVERDUE".equals(bill.getStatus())) {
                    return Result.error("账单 " + bill.getBillNo() + " 状态不是待审核或逾期，无法提交审批");
                }
            }

            // 提交到工作流
            int successCount = 0;
            int failCount = 0;
            for (Long billId : billIds) {
                try {
                    ContractPaymentPlan bill = paymentPlanMapper.selectById(billId);
                    if (bill == null) {
                        log.warn("账单不存在: billId={}", billId);
                        failCount++;
                        continue;
                    }

                    // 使用两级审批流程
                    ContractPaymentPlan updated = submitBillApproval(billId);
                    if (updated != null) {
                        successCount++;
                    } else {
                        failCount++;
                    }
                } catch (Exception e) {
                    failCount++;
                    log.error("提交账单审批失败: billId={}, error={}", billId, e.getMessage(), e);
                }
            }

            if (failCount == 0) {
                return Result.success();
            } else if (successCount == 0) {
                return Result.error("所有账单提交失败");
            } else {
                return Result.error("部分账单提交失败: 成功" + successCount + "条，失败" + failCount + "条");
            }
        } catch (Exception e) {
            log.error("提交账单审批失败", e);
            return Result.error("提交失败: " + e.getMessage());
        }
    }

    @Override
    public Result<List<Map<String, Object>>> getApprovalHistory(Long billId) {
        try {
            List<WfApprovalRecord> records = workflowService.getApprovalRecordsByBusiness("BILL", billId);

            List<Map<String, Object>> result = records.stream()
                    .map(record -> {
                        Map<String, Object> map = new HashMap<>();
                        map.put("taskId", record.getTaskId());
                        map.put("nodeName", record.getNodeName());
                        map.put("operatorName", record.getOperatorName());
                        map.put("action", record.getAction());
                        map.put("actionName", record.getActionName());
                        map.put("comment", record.getComment());
                        map.put("operateTime", record.getOperateTime());
                        return map;
                    })
                    .collect(Collectors.toList());

            return Result.success(result);
        } catch (Exception e) {
            log.error("获取审批历史失败: billId={}, error={}", billId, e.getMessage(), e);
            return Result.error("获取失败: " + e.getMessage());
        }
    }

    // ==================== 两级审批流程扩展方法实现 ====================

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ContractPaymentPlan submitBillApproval(Long billId) {
        if (billId == null) {
            throw BusinessException.badRequest("账单ID不能为空");
        }

        ContractPaymentPlan bill = paymentPlanMapper.selectById(billId);
        if (bill == null) {
            throw BusinessException.notFound("账单不存在");
        }

        // 验证账单状态：只有 PENDING 或 OVERDUE 状态可以提交
        if (!"PENDING".equals(bill.getStatus()) && !"OVERDUE".equals(bill.getStatus())) {
            throw BusinessException.badRequest("只有待付或逾期状态的账单可以提交审批");
        }

        // 验证是否有正式账单号
        if (bill.getBillNo() == null) {
            throw BusinessException.badRequest("只能提交正式账单进行审批");
        }

        // 检查是否已有进行中的审批流程
        if (workflowService.hasRunningProcess("BILL", billId)) {
            throw BusinessException.badRequest("该账单已有进行中的审批流程");
        }

        // 准备流程变量
        Map<String, Object> variables = new HashMap<>();
        variables.put("billNo", bill.getBillNo());
        variables.put("planAmount", bill.getPlanAmount());
        variables.put("merchantName", bill.getMerchantName());

        // 启动两级审批流程
        Long instanceId = workflowService.startProcess(
                "BILL_CONFIRM_TWO_LEVEL",
                "BILL",
                billId,
                "账单审批-" + bill.getBillNo(),
                variables,
                getMerchantIdFromBill(bill));

        if (instanceId == null) {
            throw new RuntimeException("启动审批流程失败");
        }

        // 更新账单状态为审批中
        LambdaUpdateWrapper<ContractPaymentPlan> updateWrapper = new LambdaUpdateWrapper<>();
        updateWrapper.eq(ContractPaymentPlan::getId, billId)
                .set(ContractPaymentPlan::getStatus, "REVIEWING")
                .set(ContractPaymentPlan::getApprovalStatus, "APPROVING")
                .set(ContractPaymentPlan::getApprovalInstanceId, instanceId);
        paymentPlanMapper.update(null, updateWrapper);

        log.info("账单审批流程已启动: billId={}, billNo={}, processInstanceId={}",
                billId, bill.getBillNo(), instanceId);

        // 注意：不再发送 BILL_APPROVAL_SUBMITTED 通知
        // WorkflowNotificationListener.onTaskCreated 会自动发送 WORKFLOW_TASK_ASSIGNED 通知给审批人
        // 避免重复通知

        return paymentPlanMapper.selectById(billId);
    }

    @Override
    public boolean canSubmitApproval(Long billId) {
        if (billId == null) {
            return false;
        }

        ContractPaymentPlan bill = paymentPlanMapper.selectById(billId);
        if (bill == null) {
            return false;
        }

        // 只有 PENDING 或 OVERDUE 状态且有账单号的可以提交
        if (!"PENDING".equals(bill.getStatus()) && !"OVERDUE".equals(bill.getStatus())) {
            return false;
        }

        if (bill.getBillNo() == null) {
            return false;
        }

        // 检查是否已有进行中的审批流程
        return !workflowService.hasRunningProcess("BILL", billId);
    }

    @Override
    public ProcessProgressDTO getApprovalProgress(Long billId) {
        if (billId == null) {
            return null;
        }

        ContractPaymentPlan bill = paymentPlanMapper.selectById(billId);
        if (bill == null || bill.getApprovalInstanceId() == null) {
            return null;
        }

        return workflowService.getProcessProgress(bill.getApprovalInstanceId());
    }

    @Override
    public boolean isInApproval(Long billId) {
        if (billId == null) {
            return false;
        }

        ContractPaymentPlan bill = paymentPlanMapper.selectById(billId);
        if (bill == null) {
            return false;
        }

        return "APPROVING".equals(bill.getApprovalStatus());
    }

    private Long getMerchantIdFromBill(ContractPaymentPlan bill) {
        if (bill == null || bill.getContractId() == null) {
            return null;
        }
        try {
            MerchantContract contract = merchantContractMapper.selectById(bill.getContractId());
            if (contract != null) {
                return contract.getMerchantId();
            }
        } catch (Exception e) {
            log.warn("获取账单商户ID失败: billId={}, contractId={}, error={}",
                    bill.getId(), bill.getContractId(), e.getMessage());
        }
        return null;
    }
}
