package com.mallmanagesystem.joint.controller;

import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.joint.dto.*;
import com.mallmanagesystem.joint.entity.BusinessSettlement;
import com.mallmanagesystem.joint.service.IBusinessSettlementService;
import com.mallmanagesystem.joint.service.ISettlementApprovalService;
import com.mallmanagesystem.annotation.Log;
import com.mallmanagesystem.workflow.dto.ProcessProgressDTO;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;
import java.math.BigDecimal;
import java.util.List;

/**
 * 联营结算控制器
 *
 * @author system
 * @since 2026-03-28
 */
@RestController
@RequestMapping("/joint-settlement")
@RequiredArgsConstructor
public class BusinessSettlementController {

    private final IBusinessSettlementService businessSettlementService;
    private final ISettlementApprovalService settlementApprovalService;
    @GetMapping("/page")
    @PreAuthorize("hasAuthority('joint:settlement:list')")
    public Result<PageResult<JointSettlementListVO>> getPage(
            @Valid JointSettlementQueryDTO query) {
        PageResult<JointSettlementListVO> result = businessSettlementService.getSettlementPage(query);
        return Result.success(result);
    }
    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('joint:settlement:query')")
    public Result<JointSettlementDetailVO> getDetail(
            @PathVariable Long id) {
        JointSettlementDetailVO detail = businessSettlementService.getSettlementDetail(id);
        return Result.success(detail);
    }
    @PostMapping("/generate")
    @PreAuthorize("hasAuthority('joint:settlement:generate')")
    @Log(module = "联营结算", function = "生成结算单", description = "生成月度结算单", businessType = Log.BusinessType.INSERT, operationType = "ADD")
    public Result<Void> generate(@RequestParam String yearMonth,
                                  @RequestParam(required = false) List<Long> contractIds) {
        businessSettlementService.generateMonthlySettlement(yearMonth, contractIds);
        return Result.success();
    }
    @PostMapping("/generate-single")
    @PreAuthorize("hasAuthority('joint:settlement:generate')")
    @Log(module = "联营结算", function = "生成结算单", description = "手动生成单个合同结算单")
    public Result<Long> generateSingle(
            @RequestParam Long contractId,
            @RequestParam String yearMonth) {
        Long id = businessSettlementService.generateSettlement(contractId, yearMonth);
        return Result.success(id);
    }
    @PostMapping("/{id}/confirm")
    @PreAuthorize("hasAuthority('joint:settlement:confirm')")
    @Log(module = "联营结算", function = "确认结算单", description = "确认结算单")
    public Result<Void> confirm(@PathVariable Long id) {
        businessSettlementService.confirmSettlement(id);
        return Result.success();
    }
    @PostMapping("/{id}/settle")
    @PreAuthorize("hasAuthority('joint:settlement:settle')")
    @Log(module = "联营结算", function = "执行清算", description = "执行结算清算")
    public Result<Void> settle(
            @PathVariable Long id,
            @RequestBody JointSettlementSettleDTO dto) {
        businessSettlementService.executeSettlement(id, dto.getAdjustmentAmount(), dto.getRemark());
        return Result.success();
    }
    @PostMapping("/{id}/pay")
    @PreAuthorize("hasAuthority('joint:settlement:pay')")
    @Log(module = "联营结算", function = "标记已支付", description = "标记结算单已支付")
    public Result<Void> pay(
            @PathVariable Long id,
            @RequestBody JointSettlementPayDTO dto) {
        businessSettlementService.markAsPaid(id, dto.getPaymentVoucher());
        return Result.success();
    }
    @PostMapping("/sales/input")
    @PreAuthorize("hasAuthority('joint:sales:input')")
    @Log(module = "联营结算", function = "录入销售数据", description = "录入销售数据")
    public Result<Void> inputSales(@Valid @RequestBody JointSalesDataInputDTO dto) {
        businessSettlementService.inputSalesData(dto);
        return Result.success();
    }
    @PostMapping("/sales/batch-input")
    @PreAuthorize("hasAuthority('joint:sales:input')")
    @Log(module = "联营结算", function = "批量录入销售数据", description = "批量录入销售数据")
    public Result<Void> batchInputSales(@Valid @RequestBody List<JointSalesDataInputDTO> dtoList) {
        businessSettlementService.batchInputSalesData(dtoList);
        return Result.success();
    }
    @GetMapping("/pending/{contractId}")
    @PreAuthorize("hasAuthority('joint:settlement:query')")
    public Result<List<BusinessSettlement>> getPendingSettlements(
            @PathVariable Long contractId) {
        List<BusinessSettlement> settlements = businessSettlementService.getPendingSettlements(contractId);
        return Result.success(settlements);
    }

    @PutMapping("/fee/{feeId}/collection-method")
    @PreAuthorize("hasAuthority('joint:settlement:settle')")
    @Log(module = "联营结算", function = "修改收款方式", description = "修改费用收款方式", businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Void> updateFeeCollectionMethod(@PathVariable Long feeId,
                                                    @RequestParam String collectionMethod) {
        businessSettlementService.updateFeeCollectionMethod(feeId, collectionMethod);
        return Result.success();
    }

    /**
     * 将手动费用导入联营结算单
     */
    @PostMapping("/link-fees")
    @PreAuthorize("hasAuthority('merchant:monthlyFee:manual')")
    @Log(module = "联营结算", function = "导入费用", description = "将手动费用导入联营结算单", businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Void> linkFeesToSettlement(@RequestBody java.util.Map<String, Object> body) {
        try {
            @SuppressWarnings("unchecked")
            java.util.List<?> rawIds = (java.util.List<?>) body.get("feeIds");
            java.util.List<Long> feeIds = rawIds.stream()
                    .map(id -> Long.valueOf(id.toString()))
                    .collect(java.util.stream.Collectors.toList());
            Long settlementId = Long.valueOf(body.get("settlementId").toString());
            businessSettlementService.linkFeesToSettlement(feeIds, settlementId);
            return Result.success();
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    // ==================== 审批相关端点 ====================

    @PostMapping("/{id}/submit-approval")
    @PreAuthorize("hasAuthority('joint:settlement:confirm')")
    @Log(module = "联营结算", function = "提交审批", description = "提交联营结算审批", businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<BusinessSettlement> submitApproval(@PathVariable Long id) {
        try {
            BusinessSettlement result = settlementApprovalService.submitSettlementApproval(id);
            return Result.success(result);
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    @GetMapping("/{id}/approval-progress")
    @PreAuthorize("hasAuthority('joint:settlement:query')")
    public Result<ProcessProgressDTO> getApprovalProgress(@PathVariable Long id) {
        try {
            ProcessProgressDTO progress = settlementApprovalService.getApprovalProgress(id);
            return Result.success(progress);
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    @GetMapping("/{id}/can-submit-approval")
    @PreAuthorize("hasAuthority('joint:settlement:query')")
    public Result<Boolean> canSubmitApproval(@PathVariable Long id) {
        return Result.success(settlementApprovalService.canSubmitApproval(id));
    }

    @GetMapping("/{id}/is-in-approval")
    @PreAuthorize("hasAuthority('joint:settlement:query')")
    public Result<Boolean> isInApproval(@PathVariable Long id) {
        return Result.success(settlementApprovalService.isInApproval(id));
    }
}
