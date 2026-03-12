package com.mallmanagesystem.service.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.mallmanagesystem.entity.ContractPaymentPlan;
import com.mallmanagesystem.mapper.ContractPaymentPlanMapper;
import com.mallmanagesystem.service.IBillApprovalService;
import com.mallmanagesystem.common.Result;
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
    private IWorkflowService workflowService;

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
                if (!"PENDING".equals(bill.getStatus())) {
                    return Result.error("账单 " + bill.getBillNo() + " 状态不是待审核，无法提交审批");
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

                    Map<String, Object> variables = new HashMap<>();
                    variables.put("billNo", bill.getBillNo());
                    variables.put("planAmount", bill.getPlanAmount());

                    Long instanceId = workflowService.startProcess(
                            null, "BILL", billId,
                            "账单审批-" + bill.getBillNo(), variables);

                    if (instanceId != null) {
                        successCount++;
                        log.info("账单审批流程已启动: billId={}, billNo={}, processInstanceId={}",
                                billId, bill.getBillNo(), instanceId);
                    } else {
                        failCount++;
                        log.warn("账单审批流程启动失败: billId={}", billId);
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
}
