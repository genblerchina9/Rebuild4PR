package com.mallmanagesystem.controller;

import com.mallmanagesystem.annotation.Log;
import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.dto.PayableBillDTO;
import com.mallmanagesystem.dto.PaymentOutDTO;
import com.mallmanagesystem.dto.PaymentWriteOffDTO;
import com.mallmanagesystem.service.IPaymentWriteOffService;
import com.mallmanagesystem.vo.PayableBillVO;
import com.mallmanagesystem.vo.PaymentWriteOffVO;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/finance/payment-writeoff")
@RequiredArgsConstructor
public class PaymentWriteOffController {

    private final IPaymentWriteOffService paymentWriteOffService;

    @GetMapping("/payable-bills")
    @PreAuthorize("hasAuthority('bill:pay:list')")
    public Result<PageResult<PayableBillVO>> getPayableBills(PayableBillDTO dto) {
        return Result.success(paymentWriteOffService.getPayableBills(dto));
    }

    @PostMapping("/payment-out")
    @PreAuthorize("hasAuthority('payment:out:create')")
    @Log(module = "付款管理", function = "付款登记", description = "创建付款记录",
         businessType = Log.BusinessType.INSERT, operationType = "ADD")
    public Result<Long> createPaymentOut(@RequestBody PaymentOutDTO dto) {
        return paymentWriteOffService.createPaymentOut(dto);
    }

    @PostMapping("/{id}/submit-approval")
    @PreAuthorize("hasAuthority('payment:out:approve')")
    @Log(module = "付款管理", function = "提交审批", description = "提交付款审批",
         businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Void> submitApproval(@PathVariable Long id) {
        return paymentWriteOffService.submitPaymentApproval(id);
    }

    @PostMapping("/{id}/confirm")
    @PreAuthorize("hasAuthority('payment:out:approve')")
    @Log(module = "付款管理", function = "确认付款", description = "确认付款完成",
         businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Void> confirmPayment(@PathVariable Long id) {
        return paymentWriteOffService.confirmPayment(id);
    }

    @PostMapping("/write-off")
    @PreAuthorize("hasAuthority('payment:writeoff')")
    @Log(module = "付款管理", function = "付款销账", description = "执行付款销账",
         businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<PaymentWriteOffVO> writeOff(@RequestBody PaymentWriteOffDTO dto) {
        return paymentWriteOffService.writeOff(dto);
    }

    @GetMapping("/{id}/available-bills")
    @PreAuthorize("hasAuthority('payment:writeoff')")
    public Result<List<PayableBillVO>> getAvailableBills(@PathVariable Long id) {
        return paymentWriteOffService.getAvailableBillsForWriteOff(id);
    }
}