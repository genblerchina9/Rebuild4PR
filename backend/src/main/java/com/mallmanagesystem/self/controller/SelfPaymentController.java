package com.mallmanagesystem.self.controller;

import com.mallmanagesystem.annotation.Log;
import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.self.dto.SelfPaymentQueryDTO;
import com.mallmanagesystem.self.dto.SelfPaymentSubmitDTO;
import com.mallmanagesystem.self.service.ISelfPaymentService;
import com.mallmanagesystem.self.vo.SelfPaymentVO;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/self/payment")
@RequiredArgsConstructor
public class SelfPaymentController {

    private final ISelfPaymentService selfPaymentService;

    @GetMapping("/page")
    @PreAuthorize("hasAuthority('self:payment:list')")
    public Result<PageResult<SelfPaymentVO>> page(SelfPaymentQueryDTO dto) {
        return selfPaymentService.page(dto);
    }

    @PostMapping("/submit")
    @PreAuthorize("hasAuthority('self:payment:create')")
    @Log(module = "自营付款", function = "提交付款", description = "提交自营付款申请",
            businessType = Log.BusinessType.INSERT, operationType = "ADD")
    public Result<Long> submitPayment(@RequestBody SelfPaymentSubmitDTO dto) {
        return selfPaymentService.submitPayment(dto);
    }

    @PostMapping("/{id}/confirm")
    @PreAuthorize("hasAuthority('self:payment:confirm')")
    @Log(module = "自营付款", function = "确认付款", description = "确认自营付款",
            businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Void> confirmPayment(@PathVariable Long id) {
        return selfPaymentService.confirmPayment(id);
    }

    @PostMapping("/{id}/reject")
    @PreAuthorize("hasAuthority('self:payment:confirm')")
    @Log(module = "自营付款", function = "驳回付款", description = "驳回自营付款",
            businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Void> rejectPayment(@PathVariable Long id, @RequestParam(required = false) String reason) {
        return selfPaymentService.rejectPayment(id, reason);
    }
}
