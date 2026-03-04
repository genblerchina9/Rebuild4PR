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
 * 提交审批接口：调用 submitForApproval，自动判断是否走工作流。
 * 审批通过/驳回接口：仅在无工作流时作为降级入口使用。
 * 工作流场景下，审批人通过 /workflow/task/{id}/complete 操作，
 * 引擎自动触发 ContractWorkflowCallback 回调驱动状态变更。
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
     *
     * @param contractId 合同ID
     * @return 操作结果
     */
    @PostMapping("/submit/{contractId}")
    @PreAuthorize("hasAuthority('merchant:contract:status')")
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

    /**
     * 审批通过（降级入口：PENDING -> ACTIVE）
     * <p>工作流场景下，审批人应通过工作流待办页面操作，此接口仅供降级使用。</p>
     *
     * @param contractId 合同ID
     * @param remark     审批意见（可选）
     * @return 操作结果
     */
    @PostMapping("/approve/{contractId}")
    @PreAuthorize("hasAuthority('merchant:contract:approve')")
    @Log(module = "合同审批", function = "审批通过", description = "审批通过合同", businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Void> approve(@PathVariable Long contractId,
                                @RequestParam(required = false) String remark) {
        try {
            Long currentUserId = SecurityUtils.getCurrentUserId();
            log.info("审批通过合同, contractId={}, userId={}", contractId, currentUserId);
            contractApprovalService.approve(contractId, currentUserId, remark);
            return Result.success("审批通过");
        } catch (Exception e) {
            log.error("审批通过合同失败, contractId={}", contractId, e);
            return Result.error("审批通过失败: " + e.getMessage());
        }
    }

    /**
     * 审批驳回（降级入口：PENDING -> DRAFT）
     * <p>工作流场景下，审批人应通过工作流待办页面操作，此接口仅供降级使用。</p>
     *
     * @param contractId 合同ID
     * @param remark     驳回理由（可选）
     * @return 操作结果
     */
    @PostMapping("/reject/{contractId}")
    @PreAuthorize("hasAuthority('merchant:contract:approve')")
    @Log(module = "合同审批", function = "审批驳回", description = "驳回合同审批", businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Void> reject(@PathVariable Long contractId,
                               @RequestParam(required = false) String remark) {
        try {
            Long currentUserId = SecurityUtils.getCurrentUserId();
            log.info("驳回合同审批, contractId={}, userId={}", contractId, currentUserId);
            contractApprovalService.reject(contractId, currentUserId, remark);
            return Result.success("审批已驳回");
        } catch (Exception e) {
            log.error("驳回合同审批失败, contractId={}", contractId, e);
            return Result.error("审批驳回失败: " + e.getMessage());
        }
    }
}
