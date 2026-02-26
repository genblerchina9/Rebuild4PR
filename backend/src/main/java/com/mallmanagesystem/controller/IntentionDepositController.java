package com.mallmanagesystem.controller;

import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.dto.IntentionDepositFeeDTO;
import com.mallmanagesystem.entity.BaseFeeItem;
import com.mallmanagesystem.entity.IntentionDepositFee;
import com.mallmanagesystem.entity.IntentionDepositRecord;
import com.mallmanagesystem.service.IIntentionDepositFeeService;
import com.mallmanagesystem.service.IIntentionDepositRecordService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.util.List;

/**
 * 意向金管理控制器
 *
 * @author system
 * @version 1.0.0
 * @since 2026-02-23
 */
@Slf4j
@RestController
@RequestMapping("/merchant/intention-deposit")
@RequiredArgsConstructor
@Validated
public class IntentionDepositController {

    private final IIntentionDepositFeeService intentionDepositFeeService;
    private final IIntentionDepositRecordService intentionDepositRecordService;

    // ========================================
    // 费用配置相关接口
    // ========================================

    /**
     * 获取意向费用清单（可用的费用项）
     */
    @GetMapping("/fee-item-list/{intentionId}")
    @PreAuthorize("hasAuthority('merchant:intentionDeposit:list')")
    public Result<List<BaseFeeItem>> getFeeItemList(@PathVariable @NotNull Long intentionId) {
        try {
            List<BaseFeeItem> feeItems = intentionDepositFeeService.getFeeItemList(intentionId);
            return Result.success(feeItems);
        } catch (Exception e) {
            log.error("获取意向费用清单失败, intentionId: {}", intentionId, e);
            return Result.error("获取费用清单失败");
        }
    }

    /**
     * 获取意向已配置的费用列表
     */
    @GetMapping("/fee-list/{intentionId}")
    @PreAuthorize("hasAuthority('merchant:intentionDeposit:list')")
    public Result<List<IntentionDepositFee>> getConfiguredFees(@PathVariable @NotNull Long intentionId) {
        try {
            List<IntentionDepositFee> fees = intentionDepositFeeService.getConfiguredFees(intentionId);
            return Result.success(fees);
        } catch (Exception e) {
            log.error("获取意向已配置费用列表失败, intentionId: {}", intentionId, e);
            return Result.error("获取已配置费用失败");
        }
    }

    /**
     * 保存意向费用配置
     */
    @PostMapping("/fee-save/{intentionId}")
    @PreAuthorize("hasAuthority('merchant:intentionDeposit:edit')")
    public Result<Void> saveFees(
            @PathVariable @NotNull Long intentionId,
            @Valid @RequestBody List<IntentionDepositFeeDTO> feeList) {
        try {
            boolean result = intentionDepositFeeService.saveFees(intentionId, feeList);
            if (result) {
                return Result.success();
            } else {
                return Result.error("保存费用配置失败");
            }
        } catch (Exception e) {
            log.error("保存意向费用配置失败, intentionId: {}", intentionId, e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 删除意向费用配置
     */
    @DeleteMapping("/fee-delete/{intentionId}")
    @PreAuthorize("hasAuthority('merchant:intentionDeposit:delete')")
    public Result<Void> deleteFees(@PathVariable @NotNull Long intentionId) {
        try {
            boolean result = intentionDepositFeeService.deleteFees(intentionId);
            if (result) {
                return Result.success();
            } else {
                return Result.error("删除费用配置失败");
            }
        } catch (Exception e) {
            log.error("删除意向费用配置失败, intentionId: {}", intentionId, e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 计算意向金总额
     */
    @GetMapping("/fee-total/{intentionId}")
    @PreAuthorize("hasAuthority('merchant:intentionDeposit:list')")
    public Result<BigDecimal> calculateTotalAmount(@PathVariable @NotNull Long intentionId) {
        try {
            BigDecimal totalAmount = intentionDepositFeeService.calculateTotalAmount(intentionId);
            return Result.success(totalAmount);
        } catch (Exception e) {
            log.error("计算意向金总额失败, intentionId: {}", intentionId, e);
            return Result.error("计算总额失败");
        }
    }

    // ========================================
    // 收款记录相关接口
    // ========================================

    /**
     * 分页查询收款记录
     */
    @GetMapping("/record/page")
    @PreAuthorize("hasAuthority('merchant:intentionDeposit:list')")
    public Result<PageResult<IntentionDepositRecord>> getRecordPage(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "20") Integer size,
            @RequestParam(required = false) Long intentionId,
            @RequestParam(required = false) String recordNo,
            @RequestParam(required = false) String status) {
        try {
            PageResult<IntentionDepositRecord> pageResult = intentionDepositRecordService.getRecordPage(
                    page, size, intentionId, recordNo, status);
            return Result.success(pageResult);
        } catch (Exception e) {
            log.error("分页查询收款记录失败", e);
            return Result.error("查询收款记录失败");
        }
    }

    /**
     * 根据意向ID获取收款记录列表
     */
    @GetMapping("/record/list/{intentionId}")
    @PreAuthorize("hasAuthority('merchant:intentionDeposit:list')")
    public Result<List<IntentionDepositRecord>> getRecordsByIntentionId(@PathVariable @NotNull Long intentionId) {
        try {
            List<IntentionDepositRecord> records = intentionDepositRecordService.getRecordsByIntentionId(intentionId);
            return Result.success(records);
        } catch (Exception e) {
            log.error("根据意向ID获取收款记录失败, intentionId: {}", intentionId, e);
            return Result.error("获取收款记录失败");
        }
    }

    /**
     * 录入收款
     */
    @PostMapping("/record/receive")
    @PreAuthorize("hasAuthority('merchant:intentionDeposit:receive')")
    public Result<Void> receivePayment(@Valid @RequestBody IntentionDepositRecord record) {
        try {
            boolean result = intentionDepositRecordService.receivePayment(record);
            if (result) {
                return Result.success();
            } else {
                return Result.error("录入收款失败");
            }
        } catch (Exception e) {
            log.error("录入收款失败", e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 获取可抵扣意向金金额
     */
    @GetMapping("/record/available-deduct/{intentionId}")
    @PreAuthorize("hasAuthority('merchant:intentionDeposit:list')")
    public Result<BigDecimal> getAvailableDeduct(@PathVariable @NotNull Long intentionId) {
        try {
            BigDecimal amount = intentionDepositRecordService.getAvailableDeduct(intentionId);
            return Result.success(amount);
        } catch (Exception e) {
            log.error("获取可抵扣意向金失败, intentionId: {}", intentionId, e);
            return Result.error("获取可抵扣金额失败");
        }
    }

    /**
     * 发起抵扣
     */
    @PutMapping("/record/{id}/deduct")
    @PreAuthorize("hasAuthority('merchant:intentionDeposit:deduct')")
    public Result<Void> deductDeposit(
            @PathVariable @NotNull Long id,
            @RequestParam @NotNull BigDecimal deductAmount,
            @RequestParam(required = false) Long contractId) {
        try {
            boolean result = intentionDepositRecordService.deductDeposit(id, deductAmount, contractId);
            if (result) {
                return Result.success();
            } else {
                return Result.error("发起抵扣失败");
            }
        } catch (Exception e) {
            log.error("发起抵扣失败, id: {}, deductAmount: {}", id, deductAmount, e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 申请退款
     */
    @PutMapping("/record/{id}/refund-apply")
    @PreAuthorize("hasAuthority('merchant:intentionDeposit:refund')")
    public Result<Void> applyRefund(
            @PathVariable @NotNull Long id,
            @RequestParam @NotBlank String refundReason) {
        try {
            boolean result = intentionDepositRecordService.applyRefund(id, refundReason);
            if (result) {
                return Result.success();
            } else {
                return Result.error("申请退款失败");
            }
        } catch (Exception e) {
            log.error("申请退款失败, id: {}", id, e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 批准退款
     */
    @PutMapping("/record/{id}/refund-approve")
    @PreAuthorize("hasAuthority('merchant:intentionDeposit:refund')")
    public Result<Void> approveRefund(@PathVariable @NotNull Long id) {
        try {
            boolean result = intentionDepositRecordService.approveRefund(id);
            if (result) {
                return Result.success();
            } else {
                return Result.error("批准退款失败");
            }
        } catch (Exception e) {
            log.error("批准退款失败, id: {}", id, e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 完成退款
     */
    @PutMapping("/record/{id}/refund-complete")
    @PreAuthorize("hasAuthority('merchant:intentionDeposit:refund')")
    public Result<Void> completeRefund(
            @PathVariable @NotNull Long id,
            @RequestParam(required = false) String voucher) {
        try {
            boolean result = intentionDepositRecordService.completeRefund(id, voucher);
            if (result) {
                return Result.success();
            } else {
                return Result.error("完成退款失败");
            }
        } catch (Exception e) {
            log.error("完成退款失败, id: {}", id, e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 检查收款单号是否存在
     */
    @GetMapping("/record/check-no")
    @PreAuthorize("hasAuthority('merchant:intentionDeposit:list')")
    public Result<Boolean> checkRecordNoExists(
            @RequestParam @NotBlank String recordNo,
            @RequestParam(required = false) Long excludeId) {
        try {
            boolean exists = intentionDepositRecordService.checkRecordNoExists(recordNo, excludeId);
            return Result.success(!exists);
        } catch (Exception e) {
            log.error("检查收款单号是否存在失败, recordNo: {}, excludeId: {}", recordNo, excludeId, e);
            return Result.error("检查收款单号失败");
        }
    }
}
