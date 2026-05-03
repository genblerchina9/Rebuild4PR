package com.mallmanagesystem.controller;

import com.mallmanagesystem.annotation.Log;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.service.IContractApprovalService;
import com.mallmanagesystem.util.SecurityUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

/**
 * 合同审批控制器
 * <p>
 * 提交/撤回审批接口。审批通过/驳回通过工作流系统操作，
 * 引擎自动触发回调驱动状态变更。
 * </p>
 *
 * @author system
 * @version 2.0.0
 * @since 2026-02-15
 */
@Slf4j
@RestController
@RequestMapping("/api/merchant/contract/approval")
@RequiredArgsConstructor
public class ContractApprovalController {

    private final IContractApprovalService contractApprovalService;

    /**
     * 提交合同审批（DRAFT -> PENDING）
     * <p>若已配置工作流，则启动审批流程；否则直接变更为待审批状态。</p>
     */
    @PostMapping("/submit/{contractId}")
    @PreAuthorize("hasAuthority('merchant:contract:submit')")
    @Log(module = "合同审批", function = "提交审批", description = "提交合同审批", businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Void> submitForApproval(@PathVariable Long contractId) {
        try {
            Long currentUserId = SecurityUtils.getCurrentUserId();
            log.info("提交合同审批, contractId={}, userId={}", contractId, currentUserId);
            contractApprovalService.submitForApproval(contractId, currentUserId);
            return Result.success("提交审批成功");
        } catch (Exception e) {
            log.error("提交合同审批失败, contractId={}", contractId, e);
            return Result.error("提交审批失败: " + e.getMessage());
        }
    }
}
