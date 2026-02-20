package com.mallmanagesystem.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.dto.ManualPlanDTO;
import com.mallmanagesystem.dto.PaymentRegisterDTO;
import com.mallmanagesystem.entity.ContractPaymentPlan;
import com.mallmanagesystem.service.IContractPaymentPlanService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;
import javax.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * 应收应付计划管理控制器
 *
 * @author system
 * @version 1.0.0
 * @since 2026-02-16
 */
@Slf4j
@RestController
@RequestMapping("/merchant/payment-plan")
@RequiredArgsConstructor
@Validated
public class ContractPaymentPlanController {

    private final IContractPaymentPlanService paymentPlanService;

    /**
     * 根据合同ID获取计划列表
     */
    @GetMapping("/contract/{contractId}")
    @PreAuthorize("hasAuthority('merchant:paymentPlan:list')")
    public Result<List<ContractPaymentPlan>> getByContractId(@PathVariable @NotNull Long contractId) {
        try {
            List<ContractPaymentPlan> list = paymentPlanService.getByContractId(contractId);
            return Result.success(list);
        } catch (Exception e) {
            log.error("获取收付计划列表失败, contractId: {}", contractId, e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 根据状态获取计划列表
     */
    @GetMapping("/status/{status}")
    @PreAuthorize("hasAuthority('merchant:paymentPlan:list')")
    public Result<List<ContractPaymentPlan>> getByStatus(@PathVariable @NotNull String status) {
        try {
            List<ContractPaymentPlan> list = paymentPlanService.getByStatus(status);
            return Result.success(list);
        } catch (Exception e) {
            log.error("获取收付计划列表失败, status: {}", status, e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 获取逾期计划列表
     */
    @GetMapping("/overdue")
    @PreAuthorize("hasAuthority('merchant:paymentPlan:list')")
    public Result<List<ContractPaymentPlan>> getOverduePlans() {
        try {
            List<ContractPaymentPlan> list = paymentPlanService.getOverduePlans();
            return Result.success(list);
        } catch (Exception e) {
            log.error("获取逾期计划列表失败", e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 生成收付计划
     */
    @PostMapping("/generate/{contractId}")
    @PreAuthorize("hasAuthority('merchant:paymentPlan:generate')")
    public Result<Void> generatePaymentPlan(@PathVariable @NotNull Long contractId) {
        try {
            boolean result = paymentPlanService.generatePaymentPlan(contractId);
            if (result) {
                return Result.success();
            } else {
                return Result.error("生成收付计划失败");
            }
        } catch (Exception e) {
            log.error("生成收付计划失败, contractId: {}", contractId, e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 登记收款
     */
    @PutMapping("/pay/{id}")
    @PreAuthorize("hasAuthority('merchant:paymentPlan:pay')")
    public Result<Void> registerPayment(
            @PathVariable @NotNull Long id,
            @RequestParam @NotNull BigDecimal paidAmount,
            @RequestParam(required = false) BigDecimal lateFeeAmount) {
        try {
            boolean result = paymentPlanService.registerPayment(id, paidAmount, lateFeeAmount);
            if (result) {
                return Result.success();
            } else {
                return Result.error("登记收款失败");
            }
        } catch (Exception e) {
            log.error("登记收款失败, id: {}", id, e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 删除合同的收付计划
     */
    @DeleteMapping("/contract/{contractId}")
    @PreAuthorize("hasAuthority('merchant:paymentPlan:delete')")
    public Result<Void> deleteByContractId(@PathVariable @NotNull Long contractId) {
        try {
            boolean result = paymentPlanService.deleteByContractId(contractId);
            if (result) {
                return Result.success();
            } else {
                return Result.error("删除收付计划失败");
            }
        } catch (Exception e) {
            log.error("删除收付计划失败, contractId: {}", contractId, e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 更新逾期状态
     */
    @PostMapping("/update-overdue")
    @PreAuthorize("hasAuthority('merchant:paymentPlan:edit')")
    public Result<Integer> updateOverdueStatus() {
        try {
            int count = paymentPlanService.updateOverdueStatus();
            return Result.success(count);
        } catch (Exception e) {
            log.error("更新逾期状态失败", e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 计算滞纳金
     */
    @GetMapping("/late-fee/{id}")
    @PreAuthorize("hasAuthority('merchant:paymentPlan:query')")
    public Result<BigDecimal> calculateLateFee(@PathVariable @NotNull Long id) {
        try {
            ContractPaymentPlan plan = paymentPlanService.getById(id);
            if (plan == null) {
                return Result.error("计划不存在");
            }
            BigDecimal lateFee = paymentPlanService.calculateLateFee(plan);
            return Result.success(lateFee);
        } catch (Exception e) {
            log.error("计算滞纳金失败, id: {}", id, e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 获取计划汇总
     */
    @GetMapping("/summary/{contractId}")
    @PreAuthorize("hasAuthority('merchant:paymentPlan:query')")
    public Result<Map<String, Object>> getPlanSummary(@PathVariable @NotNull Long contractId) {
        try {
            Map<String, Object> summary = paymentPlanService.getPlanSummary(contractId);
            return Result.success(summary);
        } catch (Exception e) {
            log.error("获取计划汇总失败, contractId: {}", contractId, e);
            return Result.error(e.getMessage());
        }
    }

    // ========== 新增API ==========

    /**
     * 手动生成账单
     */
    @PostMapping("/generate-manual")
    @PreAuthorize("hasAuthority('merchant:paymentPlan:manual')")
    public Result<ContractPaymentPlan> generateManualPlan(@RequestBody @Valid ManualPlanDTO dto) {
        try {
            ContractPaymentPlan plan = paymentPlanService.generateManualPlan(dto);
            return Result.success(plan);
        } catch (Exception e) {
            log.error("手动生成账单失败", e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 登记收款（使用DTO）
     */
    @PostMapping("/register-payment")
    @PreAuthorize("hasAuthority('merchant:paymentPlan:pay')")
    public Result<Void> registerPaymentWithDTO(@RequestBody @Valid PaymentRegisterDTO dto) {
        try {
            boolean result = paymentPlanService.registerPayment(dto);
            if (result) {
                return Result.success();
            } else {
                return Result.error("登记收款失败");
            }
        } catch (Exception e) {
            log.error("登记收款失败", e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 全局账单分页查询
     */
    @GetMapping("/page")
    @PreAuthorize("hasAuthority('merchant:billing:list')")
    public Result<Page<ContractPaymentPlan>> getGlobalPlanPage(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "20") Integer size,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String contractNo,
            @RequestParam(required = false) String merchantName,
            @RequestParam(required = false) String dueDateStart,
            @RequestParam(required = false) String dueDateEnd) {
        try {
            Page<ContractPaymentPlan> pageParam = new Page<>(page, size);
            Page<ContractPaymentPlan> result = paymentPlanService.getGlobalPlanPage(
                    pageParam, status, contractNo, merchantName, dueDateStart, dueDateEnd);
            return Result.success(result);
        } catch (Exception e) {
            log.error("全局账单分页查询失败", e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 获取全局逾期汇总
     */
    @GetMapping("/overdue-summary")
    @PreAuthorize("hasAuthority('merchant:billing:list')")
    public Result<Map<String, Object>> getGlobalOverdueSummary() {
        try {
            Map<String, Object> summary = paymentPlanService.getGlobalOverdueSummary();
            return Result.success(summary);
        } catch (Exception e) {
            log.error("获取全局逾期汇总失败", e);
            return Result.error(e.getMessage());
        }
    }
}
