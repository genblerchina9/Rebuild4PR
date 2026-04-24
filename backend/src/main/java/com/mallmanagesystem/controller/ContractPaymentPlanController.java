package com.mallmanagesystem.controller;

import com.mallmanagesystem.annotation.Log;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.dto.BatchPaymentRegisterDTO;
import com.mallmanagesystem.dto.BillAdjustDTO;
import com.mallmanagesystem.dto.ManualPlanDTO;
import com.mallmanagesystem.dto.PaymentRegisterDTO;
import com.mallmanagesystem.entity.ContractPaymentPlan;
import com.mallmanagesystem.entity.SysUser;
import com.mallmanagesystem.mapper.SysUserMapper;
import com.mallmanagesystem.security.LoginUser;
import com.mallmanagesystem.service.IBillApprovalService;
import com.mallmanagesystem.service.IContractPaymentPlanService;
import com.mallmanagesystem.service.IMerchantPrepaymentService;
import com.mallmanagesystem.util.SecurityUtils;
import com.mallmanagesystem.workflow.dto.ProcessProgressDTO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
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
    private final IBillApprovalService billApprovalService;
    private final IMerchantPrepaymentService prepaymentService;
    private final SysUserMapper sysUserMapper;
    private final HttpServletRequest httpRequest;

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
    @Log(module = "收付计划", function = "生成收付计划", description = "生成收付计划", businessType = Log.BusinessType.INSERT, operationType = "ADD")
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
    @Log(module = "收付计划", function = "登记收款", description = "登记收款", businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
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
    @Log(module = "收付计划", function = "删除收付计划", description = "删除收付计划", businessType = Log.BusinessType.DELETE, operationType = "DELETE")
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
     * 根据ID查询账单
     */
    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('merchant:paymentPlan:query')")
    public Result<ContractPaymentPlan> getById(@PathVariable @NotNull Long id) {
        ContractPaymentPlan plan = paymentPlanService.getById(id);
        if (plan == null) {
            return Result.error("账单不存在");
        }
        return Result.success(plan);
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
    @Log(module = "收付计划", function = "手动生成账单", description = "手动生成账单", businessType = Log.BusinessType.INSERT, operationType = "ADD")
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
    @Log(module = "收付计划", function = "登记收款", description = "登记收款(DTO)", businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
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
            @RequestParam(required = false) Long merchantId,
            @RequestParam(required = false) String dueDateStart,
            @RequestParam(required = false) String dueDateEnd,
            @RequestParam(required = false) String invoiceStatusFilter,
            @RequestParam(required = false) Boolean billable) {
        try {
            // 商户数据隔离：检查是否商户身份（优先用请求头身份，兼容双身份用户）
            Long effectiveMerchantId = merchantId;
            Long currentUserId = SecurityUtils.getCurrentUserId();
            if (currentUserId != null) {
                SysUser currentUser = sysUserMapper.selectUserById(currentUserId);

                // 优先从 X-Active-Identity 请求头判断当前身份
                String activeIdentity = httpRequest.getHeader("X-Active-Identity");
                boolean isMerchantMode = "merchant".equalsIgnoreCase(activeIdentity)
                        || "MERCHANT".equalsIgnoreCase(activeIdentity);
                // 兜底：请求头无身份标识时，从数据库 userType 判断
                if (!isMerchantMode && currentUser != null) {
                    isMerchantMode = "MERCHANT".equals(currentUser.getUserType());
                }

                log.info("账单查询 - userId: {}, userType: {}, activeIdentity: {}, isMerchantMode: {}, merchantId: {}, dbMerchantId: {}",
                        currentUserId, currentUser != null ? currentUser.getUserType() : null,
                        activeIdentity, isMerchantMode, merchantId,
                        currentUser != null ? currentUser.getMerchantId() : null);

                if (isMerchantMode && currentUser != null && currentUser.getMerchantId() != null) {
                    effectiveMerchantId = currentUser.getMerchantId();
                }
            }

            Page<ContractPaymentPlan> pageParam = new Page<>(page, size);
            Page<ContractPaymentPlan> result = paymentPlanService.getGlobalPlanPage(
                    pageParam, status, contractNo, merchantName, effectiveMerchantId, dueDateStart, dueDateEnd, invoiceStatusFilter, billable);
            return Result.success(result);
        } catch (Exception e) {
            log.error("全局账单分页查询失败", e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 从计划记录生成正式账单
     */
    @PostMapping("/generate-from-plan/{planId}")
    @PreAuthorize("hasAuthority('merchant:paymentPlan:manual')")
    @Log(module = "收付计划", function = "生成正式账单", description = "从计划记录生成正式账单", businessType = Log.BusinessType.INSERT, operationType = "ADD")
    public Result<ContractPaymentPlan> generateBillFromPlan(@PathVariable @NotNull Long planId) {
        try {
            ContractPaymentPlan plan = paymentPlanService.generateBillFromPlan(planId);
            return Result.success(plan);
        } catch (Exception e) {
            log.error("从计划记录生成账单失败, planId: {}", planId, e);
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

    /**
     * 调整账单金额
     */
    @PutMapping("/adjust/{id}")
    @PreAuthorize("hasAuthority('merchant:paymentPlan:edit')")
    @Log(module = "收付计划", function = "调整账单金额", description = "调整账单金额", businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<ContractPaymentPlan> adjustBillAmount(
            @PathVariable @NotNull Long id,
            @RequestBody @Valid BillAdjustDTO dto) {
        try {
            ContractPaymentPlan plan = paymentPlanService.adjustBillAmount(id, dto);
            return Result.success(plan);
        } catch (Exception e) {
            log.error("调整账单金额失败, id: {}", id, e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 重新生成账单（重新汇总关联费用）
     */
    @PostMapping("/regenerate/{id}")
    @PreAuthorize("hasAuthority('merchant:paymentPlan:edit')")
    @Log(module = "收付计划", function = "重新生成账单", description = "重新生成账单", businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<ContractPaymentPlan> regenerateBill(@PathVariable @NotNull Long id) {
        try {
            ContractPaymentPlan plan = paymentPlanService.regenerateBill(id);
            return Result.success(plan);
        } catch (Exception e) {
            log.error("重新生成账单失败, id: {}", id, e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 确认账单（PENDING → CONFIRMED）
     */
    @PutMapping("/confirm/{id}")
    @PreAuthorize("hasAuthority('merchant:paymentPlan:edit')")
    @Log(module = "收付计划", function = "确认账单", description = "确认账单", businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<ContractPaymentPlan> confirmBill(@PathVariable @NotNull Long id) {
        try {
            ContractPaymentPlan plan = paymentPlanService.confirmBill(id);
            return Result.success(plan);
        } catch (Exception e) {
            log.error("确认账单失败, id: {}", id, e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 手动批量生成账单
     */
    @PostMapping("/batch-generate-bill")
    @PreAuthorize("hasAuthority('merchant:paymentPlan:generate')")
    @Log(module = "收付计划", function = "手动批量生成账单", description = "手动批量生成账单",
         businessType = Log.BusinessType.INSERT, operationType = "ADD")
    public Result<List<ContractPaymentPlan>> batchGenerateBill(@RequestBody List<Long> planIds) {
        try {
            List<ContractPaymentPlan> plans = paymentPlanService.batchGenerateOrRegenerateBill(planIds);
            return Result.success(plans);
        } catch (Exception e) {
            log.error("手动批量生成账单失败", e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 获取已锁定的分段ID列表（用于合同变更时判断哪些分段不可修改）
     * 锁定条件：已产生账单的分段
     */
    @GetMapping("/locked-periods/{contractId}")
    @PreAuthorize("hasAuthority('merchant:contract:query')")
    public Result<List<Long>> getLockedPeriodIds(@PathVariable @NotNull Long contractId) {
        try {
            List<Long> lockedPeriodIds = paymentPlanService.getLockedPeriodIds(contractId);
            return Result.success(lockedPeriodIds);
        } catch (Exception e) {
            log.error("获取锁定分段失败, contractId: {}", contractId, e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 向已有账单添加临时费用
     */
    @PostMapping("/{billId}/add-fee")
    @PreAuthorize("hasAuthority('merchant:paymentPlan:edit')")
    @Log(module = "收付计划", function = "添加费用到账单", description = "向已有账单添加临时费用", businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<ContractPaymentPlan> addFeeToBill(
            @PathVariable @NotNull Long billId,
            @RequestBody Map<String, Object> body) {
        try {
            Long feeItemId = Long.valueOf(body.get("feeItemId").toString());
            String feeItemName = (String) body.get("feeItemName");
            BigDecimal amount = new BigDecimal(body.get("amount").toString());
            String yearMonth = (String) body.get("yearMonth");
            String remark = body.get("remark") != null ? body.get("remark").toString() : null;

            ContractPaymentPlan plan = paymentPlanService.addFeeToBill(billId, feeItemId, feeItemName, amount, yearMonth, remark);
            return Result.success(plan);
        } catch (Exception e) {
            log.error("向账单添加费用失败, billId: {}", billId, e);
            return Result.error(e.getMessage());
        }
    }

    // ========== 审批流程接口 ==========

    /**
     * 提交账单审批
     * <p>
     * 将账单提交到两级审批流程（营运经理 → 财务经理）
     * </p>
     */
    @PostMapping("/submit-approval/{id}")
    @PreAuthorize("hasAuthority('merchant:paymentPlan:edit')")
    @Log(module = "收付计划", function = "提交账单审批", description = "提交账单审批", businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<ContractPaymentPlan> submitBillApproval(@PathVariable @NotNull Long id) {
        try {
            ContractPaymentPlan plan = billApprovalService.submitBillApproval(id);
            return Result.success(plan);
        } catch (Exception e) {
            log.error("提交账单审批失败, id: {}", id, e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 获取账单审批进度
     */
    @GetMapping("/approval-progress/{id}")
    @PreAuthorize("hasAuthority('merchant:paymentPlan:query')")
    public Result<ProcessProgressDTO> getApprovalProgress(@PathVariable @NotNull Long id) {
        try {
            ProcessProgressDTO progress = billApprovalService.getApprovalProgress(id);
            return Result.success(progress);
        } catch (Exception e) {
            log.error("获取审批进度失败, id: {}", id, e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 检查账单是否可以提交审批
     */
    @GetMapping("/can-submit-approval/{id}")
    @PreAuthorize("hasAuthority('merchant:paymentPlan:query')")
    public Result<Boolean> canSubmitApproval(@PathVariable @NotNull Long id) {
        try {
            boolean canSubmit = billApprovalService.canSubmitApproval(id);
            return Result.success(canSubmit);
        } catch (Exception e) {
            log.error("检查审批状态失败, id: {}", id, e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 检查账单是否正在审批中
     */
    @GetMapping("/is-in-approval/{id}")
    @PreAuthorize("hasAuthority('merchant:paymentPlan:query')")
    public Result<Boolean> isInApproval(@PathVariable @NotNull Long id) {
        try {
            boolean inApproval = billApprovalService.isInApproval(id);
            return Result.success(inApproval);
        } catch (Exception e) {
            log.error("检查审批状态失败, id: {}", id, e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 批量收款登记
     */
    @PostMapping("/batch-register")
    @PreAuthorize("hasAuthority('merchant:paymentPlan:pay')")
    @Log(module = "收付计划", function = "批量收款登记", description = "批量收款登记",
         businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Void> batchRegisterPayment(@RequestBody @Valid BatchPaymentRegisterDTO dto) {
        try {
            boolean result = paymentPlanService.batchRegisterPayment(dto);
            if (result) {
                return Result.success();
            }
            return Result.error("批量收款登记失败");
        } catch (Exception e) {
            log.error("批量收款登记失败, merchantId: {}", dto.getMerchantId(), e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 按商户ID查询待收账单
     */
    @GetMapping("/pending-by-merchant/{merchantId}")
    @PreAuthorize("hasAuthority('merchant:paymentPlan:list')")
    public Result<List<ContractPaymentPlan>> getPendingByMerchant(@PathVariable Long merchantId) {
        try {
            List<ContractPaymentPlan> list = paymentPlanService.getPendingByMerchantId(merchantId);
            return Result.success(list);
        } catch (Exception e) {
            log.error("查询商户待收账单失败, merchantId: {}", merchantId, e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 查询商户预收款余额
     */
    @GetMapping("/prepayment-balance/{merchantId}")
    @PreAuthorize("hasAuthority('merchant:paymentPlan:list')")
    public Result<BigDecimal> getPrepaymentBalance(@PathVariable Long merchantId) {
        try {
            BigDecimal balance = prepaymentService.getBalanceByMerchantId(merchantId);
            return Result.success(balance);
        } catch (Exception e) {
            log.error("查询预收款余额失败, merchantId: {}", merchantId, e);
            return Result.error(e.getMessage());
        }
    }
}
