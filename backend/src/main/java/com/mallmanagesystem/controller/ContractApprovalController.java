package com.mallmanagesystem.controller;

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
 * 提供合同审批流程的提交、通过、驳回接口。
 * 当前为桩实现，后续对接工作流引擎。
 * </p>
 *
 * @author system
 * @version 1.0.0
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
     *
     * @param contractId 合同ID
     * @return 操作结果
     */
    @PostMapping("/submit/{contractId}")
    @PreAuthorize("hasAuthority('merchant:contract:status')")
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
     * 审批通过（PENDING -> ACTIVE）
     *
     * @param contractId 合同ID
     * @param remark     审批意见（可选）
     * @return 操作结果
     */
    @PostMapping("/approve/{contractId}")
    @PreAuthorize("hasAuthority('merchant:contract:approve')")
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
     * 审批驳回（PENDING -> DRAFT）
     *
     * @param contractId 合同ID
     * @param remark     驳回理由（可选）
     * @return 操作结果
     */
    @PostMapping("/reject/{contractId}")
    @PreAuthorize("hasAuthority('merchant:contract:approve')")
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
