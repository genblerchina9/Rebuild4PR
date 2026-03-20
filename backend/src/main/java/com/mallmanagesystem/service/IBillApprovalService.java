package com.mallmanagesystem.service;

import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.entity.ContractPaymentPlan;
import com.mallmanagesystem.workflow.dto.ProcessProgressDTO;

import java.util.List;
import java.util.Map;

/**
 * 账单审批服务
 * <p>
 * 处理账单确认的两级审批流程（营运经理 → 财务经理）
 * </p>
 *
 * @author system
 * @version 1.0.0
 * @since 2026-03-12
 */
public interface IBillApprovalService {

    /**
     * 提交账单审批（批量）
     *
     * @param billIds 账单ID列表
     * @return 提交结果
     */
    Result<Void> submitForApproval(List<Long> billIds);

    /**
     * 获取审批历史
     *
     * @param billId 账单ID
     * @return 审批历史记录
     */
    Result<List<Map<String, Object>>> getApprovalHistory(Long billId);

    // ==================== 两级审批流程扩展方法 ====================

    /**
     * 提交单个账单审批
     * <p>
     * 将账单状态从 PENDING/OVERDUE 改为 REVIEWING，并启动审批流程
     * </p>
     *
     * @param billId 账单ID
     * @return 更新后的账单
     */
    ContractPaymentPlan submitBillApproval(Long billId);

    /**
     * 检查账单是否可以提交审批
     *
     * @param billId 账单ID
     * @return true-可以提交，false-不可提交
     */
    boolean canSubmitApproval(Long billId);

    /**
     * 获取账单的审批进度
     *
     * @param billId 账单ID
     * @return 审批进度信息
     */
    ProcessProgressDTO getApprovalProgress(Long billId);

    /**
     * 检查账单是否正在审批中
     *
     * @param billId 账单ID
     * @return true-正在审批中
     */
    boolean isInApproval(Long billId);
}
