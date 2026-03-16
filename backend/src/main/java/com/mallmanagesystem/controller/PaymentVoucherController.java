package com.mallmanagesystem.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.mallmanagesystem.annotation.Log;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.dto.PaymentVoucherSubmitDTO;
import com.mallmanagesystem.entity.PaymentVoucher;
import com.mallmanagesystem.service.IPaymentVoucherService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;
import javax.validation.constraints.NotNull;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 付款凭证管理Controller
 *
 * @author system
 * @version 1.0.0
 * @since 2026-03-16
 */
@Slf4j
@RestController
@RequestMapping("/merchant/payment-voucher")
@RequiredArgsConstructor
@Validated
public class PaymentVoucherController {

    private final IPaymentVoucherService voucherService;

    /**
     * 商户提交付款凭证
     */
    @PostMapping("/submit")
    @PreAuthorize("hasAuthority('merchant:paymentPlan:pay')")
    @Log(module = "付款凭证", function = "提交凭证", description = "商户提交付款凭证",
            businessType = Log.BusinessType.INSERT, operationType = "ADD")
    public Result<PaymentVoucher> submitVoucher(@RequestBody @Valid PaymentVoucherSubmitDTO dto) {
        try {
            PaymentVoucher voucher = voucherService.submitVoucher(dto);
            return Result.success(voucher);
        } catch (Exception e) {
            log.error("提交付款凭证失败", e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 根据账单ID查询凭证列表
     */
    @GetMapping("/plan/{planId}")
    @PreAuthorize("hasAuthority('merchant:paymentPlan:query')")
    public Result<List<PaymentVoucher>> getVouchersByPlanId(@PathVariable @NotNull Long planId) {
        try {
            List<PaymentVoucher> list = voucherService.getVouchersByPlanId(planId);
            return Result.success(list);
        } catch (Exception e) {
            log.error("查询凭证列表失败, planId: {}", planId, e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 处理凭证（标记为已处理）
     */
    @PutMapping("/process/{id}")
    @PreAuthorize("hasAuthority('merchant:paymentPlan:pay')")
    @Log(module = "付款凭证", function = "处理凭证", description = "标记凭证为已处理",
            businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Void> processVoucher(
            @PathVariable @NotNull Long id,
            @RequestBody(required = false) Map<String, String> body) {
        try {
            String processRemark = body != null ? body.get("processRemark") : null;
            boolean result = voucherService.markAsProcessed(id, processRemark);
            if (result) {
                return Result.success();
            } else {
                return Result.error("处理凭证失败");
            }
        } catch (Exception e) {
            log.error("处理凭证失败, id: {}", id, e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 驳回凭证
     */
    @PutMapping("/reject/{id}")
    @PreAuthorize("hasAuthority('merchant:paymentPlan:pay')")
    @Log(module = "付款凭证", function = "驳回凭证", description = "驳回付款凭证",
            businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Void> rejectVoucher(
            @PathVariable @NotNull Long id,
            @RequestBody Map<String, String> body) {
        try {
            String processRemark = body.get("processRemark");
            if (processRemark == null || processRemark.trim().isEmpty()) {
                return Result.error("请填写驳回原因");
            }
            boolean result = voucherService.rejectVoucher(id, processRemark);
            if (result) {
                return Result.success();
            } else {
                return Result.error("驳回凭证失败");
            }
        } catch (Exception e) {
            log.error("驳回凭证失败, id: {}", id, e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 分页查询待处理凭证
     */
    @GetMapping("/pending-page")
    @PreAuthorize("hasAuthority('merchant:paymentPlan:pay')")
    public Result<Page<PaymentVoucher>> getPendingPage(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "20") Integer size,
            @RequestParam(required = false) String merchantName,
            @RequestParam(required = false) String billNo) {
        try {
            Page<PaymentVoucher> pageParam = new Page<>(page, size);
            Page<PaymentVoucher> result = voucherService.getPendingVoucherPage(pageParam, merchantName, billNo);
            return Result.success(result);
        } catch (Exception e) {
            log.error("查询待处理凭证失败", e);
            return Result.error(e.getMessage());
        }
    }
}
