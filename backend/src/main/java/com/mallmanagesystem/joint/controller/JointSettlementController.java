package com.mallmanagesystem.joint.controller;

import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.joint.dto.*;
import com.mallmanagesystem.joint.entity.JointSettlement;
import com.mallmanagesystem.joint.service.IJointSettlementService;
import com.mallmanagesystem.annotation.Log;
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
public class JointSettlementController {

    private final IJointSettlementService jointSettlementService;
    @GetMapping("/page")
    @PreAuthorize("hasAuthority('joint:settlement:list')")
    public Result<PageResult<JointSettlementListVO>> getPage(
            @Valid JointSettlementQueryDTO query) {
        PageResult<JointSettlementListVO> result = jointSettlementService.getSettlementPage(query);
        return Result.success(result);
    }
    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('joint:settlement:query')")
    public Result<JointSettlementDetailVO> getDetail(
            @PathVariable Long id) {
        JointSettlementDetailVO detail = jointSettlementService.getSettlementDetail(id);
        return Result.success(detail);
    }
    @PostMapping("/generate")
    @PreAuthorize("hasAuthority('joint:settlement:generate')")
    @Log(module = "联营结算", function = "生成结算单", description = "生成月度结算单", businessType = Log.BusinessType.INSERT, operationType = "ADD")
    public Result<Void> generate(@RequestParam String yearMonth) {
        jointSettlementService.generateMonthlySettlement(yearMonth);
        return Result.success();
    }
    @PostMapping("/generate-single")
    @PreAuthorize("hasAuthority('joint:settlement:generate')")
    @Log(module = "联营结算", function = "生成结算单", description = "手动生成单个合同结算单")
    public Result<Long> generateSingle(
            @RequestParam Long contractId,
            @RequestParam String yearMonth) {
        Long id = jointSettlementService.generateSettlement(contractId, yearMonth);
        return Result.success(id);
    }
    @PostMapping("/{id}/confirm")
    @PreAuthorize("hasAuthority('joint:settlement:confirm')")
    @Log(module = "联营结算", function = "确认结算单", description = "确认结算单")
    public Result<Void> confirm(@PathVariable Long id) {
        jointSettlementService.confirmSettlement(id);
        return Result.success();
    }
    @PostMapping("/{id}/settle")
    @PreAuthorize("hasAuthority('joint:settlement:settle')")
    @Log(module = "联营结算", function = "执行清算", description = "执行结算清算")
    public Result<Void> settle(
            @PathVariable Long id,
            @RequestBody JointSettlementSettleDTO dto) {
        jointSettlementService.executeSettlement(id, dto.getAdjustmentAmount(), dto.getRemark());
        return Result.success();
    }
    @PostMapping("/{id}/pay")
    @PreAuthorize("hasAuthority('joint:settlement:pay')")
    @Log(module = "联营结算", function = "标记已支付", description = "标记结算单已支付")
    public Result<Void> pay(
            @PathVariable Long id,
            @RequestBody JointSettlementPayDTO dto) {
        jointSettlementService.markAsPaid(id, dto.getPaymentVoucher());
        return Result.success();
    }
    @PostMapping("/sales/input")
    @PreAuthorize("hasAuthority('joint:sales:input')")
    @Log(module = "联营结算", function = "录入销售数据", description = "录入销售数据")
    public Result<Void> inputSales(@Valid @RequestBody JointSalesDataInputDTO dto) {
        jointSettlementService.inputSalesData(dto);
        return Result.success();
    }
    @PostMapping("/sales/batch-input")
    @PreAuthorize("hasAuthority('joint:sales:input')")
    @Log(module = "联营结算", function = "批量录入销售数据", description = "批量录入销售数据")
    public Result<Void> batchInputSales(@Valid @RequestBody List<JointSalesDataInputDTO> dtoList) {
        jointSettlementService.batchInputSalesData(dtoList);
        return Result.success();
    }
    @GetMapping("/pending/{contractId}")
    @PreAuthorize("hasAuthority('joint:settlement:query')")
    public Result<List<JointSettlement>> getPendingSettlements(
            @PathVariable Long contractId) {
        List<JointSettlement> settlements = jointSettlementService.getPendingSettlements(contractId);
        return Result.success(settlements);
    }
}
