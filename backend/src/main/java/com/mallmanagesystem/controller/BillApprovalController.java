package com.mallmanagesystem.controller;

import com.mallmanagesystem.annotation.Log;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.service.IBillApprovalService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import java.util.List;
import java.util.Map;

/**
 * 账单审批控制器
 *
 * @author system
 * @version 1.0.0
 * @since 2026-03-12
 */
@RestController
@RequestMapping("/bill/approval")
public class BillApprovalController {

    @Resource
    private IBillApprovalService billApprovalService;

    /**
     * 提交账单审批
     */
    @PostMapping("/submit")
    @PreAuthorize("hasAuthority('bill:approval:submit')")
    @Log(module = "账单审批", function = "提交审批", description = "提交账单审批",
            businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Void> submitForApproval(@RequestBody Map<String, List<Long>> params) {
        List<Long> billIds = params.get("billIds");
        return billApprovalService.submitForApproval(billIds);
    }

    /**
     * 获取审批历史
     */
    @GetMapping("/history/{billId}")
    @PreAuthorize("hasAuthority('bill:approval:query')")
    public Result<List<Map<String, Object>>> getApprovalHistory(@PathVariable Long billId) {
        return billApprovalService.getApprovalHistory(billId);
    }
}
