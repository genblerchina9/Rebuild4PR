package com.mallmanagesystem.joint.controller;

import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.joint.dto.*;
import com.mallmanagesystem.joint.entity.*;
import com.mallmanagesystem.joint.service.IJointContractService;
import com.mallmanagesystem.annotation.Log;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;
import java.util.List;

/**
 * 联营合同控制器
 *
 * @author system
 * @since 2026-03-28
 */
@RestController
@RequestMapping("/joint-contract")
@RequiredArgsConstructor
public class JointContractController {

    private final IJointContractService jointContractService;
    @GetMapping("/page")
    @PreAuthorize("hasAuthority('joint:contract:list')")
    public Result<PageResult<JointContractListVO>> getPage(
            @Valid JointContractQueryDTO query) {
        PageResult<JointContractListVO> result = jointContractService.getContractPage(query);
        return Result.success(result);
    }
    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('joint:contract:query')")
    public Result<JointContractDetailVO> getDetail(
            @PathVariable Long id) {
        JointContractDetailVO detail = jointContractService.getContractDetail(id);
        return Result.success(detail);
    }
    @PostMapping("/create")
    @PreAuthorize("hasAuthority('joint:contract:add')")
    @Log(module = "联营合同", function = "创建合同", description = "创建联营合同", businessType = Log.BusinessType.INSERT, operationType = "ADD")
    public Result<Long> create(@Valid @RequestBody JointContractDetailVO dto) {
        Long id = jointContractService.createContract(dto);
        return Result.success(id);
    }
    @PutMapping("/update")
    @PreAuthorize("hasAuthority('joint:contract:edit')")
    @Log(module = "联营合同", function = "更新合同", description = "更新联营合同")
    public Result<Void> update(@Valid @RequestBody JointContractDetailVO dto) {
        jointContractService.updateContract(dto);
        return Result.success();
    }
    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('joint:contract:delete')")
    @Log(module = "联营合同", function = "删除合同", description = "删除联营合同", businessType = Log.BusinessType.DELETE, operationType = "DELETE")
    public Result<Void> delete(@PathVariable Long id) {
        jointContractService.deleteContract(id);
        return Result.success();
    }
    @PostMapping("/{id}/submit")
    @PreAuthorize("hasAuthority('joint:contract:submit')")
    @Log(module = "联营合同", function = "提交审批", description = "提交联营合同审批")
    public Result<Void> submit(@PathVariable Long id) {
        jointContractService.submitForApproval(id);
        return Result.success();
    }
    @PostMapping("/{id}/withdraw")
    @PreAuthorize("hasAuthority('joint:contract:submit')")
    @Log(module = "联营合同", function = "撤回审批", description = "撤回联营合同审批")
    public Result<Void> withdraw(@PathVariable Long id) {
        jointContractService.withdrawApproval(id);
        return Result.success();
    }
    // ========== 保底区段操作 ==========
    @GetMapping("/{id}/periods")
    @PreAuthorize("hasAuthority('joint:contract:query')")
    public Result<List<JointGuaranteePeriod>> getPeriods(
            @PathVariable Long id) {
        List<JointGuaranteePeriod> periods = jointContractService.getGuaranteePeriods(id);
        return Result.success(periods);
    }
    @PostMapping("/{id}/periods")
    @PreAuthorize("hasAuthority('joint:contract:edit')")
    @Log(module = "联营合同", function = "保存保底区段", description = "保存保底区段设置")
    public Result<Void> savePeriods(
            @PathVariable Long id,
            @Valid @RequestBody List<JointGuaranteePeriodDTO> periods) {
        jointContractService.saveGuaranteePeriods(id, periods);
        return Result.success();
    }
    @PostMapping("/{id}/generate-monthly")
    @PreAuthorize("hasAuthority('joint:contract:edit')")
    @Log(module = "联营合同", function = "生成月度分解", description = "生成月度分解数据")
    public Result<Void> generateMonthly(@PathVariable Long id) {
        jointContractService.generateMonthlyBreakdown(id);
        return Result.success();
    }
    @GetMapping("/{id}/monthly")
    @PreAuthorize("hasAuthority('joint:contract:query')")
    public Result<List<JointGuaranteeMonthly>> getMonthly(
            @PathVariable Long id) {
        List<JointGuaranteeMonthly> monthlyList = jointContractService.getMonthlyBreakdown(id);
        return Result.success(monthlyList);
    }
    // ========== 扣率设置操作 ==========
    @GetMapping("/{id}/rates")
    @PreAuthorize("hasAuthority('joint:contract:query')")
    public Result<List<JointCommissionRate>> getRates(
            @PathVariable Long id) {
        List<JointCommissionRate> rates = jointContractService.getCommissionRates(id);
        return Result.success(rates);
    }
    @PostMapping("/{id}/rates")
    @PreAuthorize("hasAuthority('joint:contract:edit')")
    @Log(module = "联营合同", function = "保存扣率设置", description = "保存扣率设置")
    public Result<Void> saveRates(
            @PathVariable Long id,
            @Valid @RequestBody List<JointCommissionRateDTO> rates) {
        jointContractService.saveCommissionRates(id, rates);
        return Result.success();
    }
    // ========== 费用管理操作 ==========
    @GetMapping("/{id}/payment-fees")
    @PreAuthorize("hasAuthority('joint:contract:query')")
    public Result<List<JointPaymentFee>> getPaymentFees(
            @PathVariable Long id) {
        List<JointPaymentFee> fees = jointContractService.getPaymentFees(id);
        return Result.success(fees);
    }
    @PostMapping("/{id}/payment-fees")
    @PreAuthorize("hasAuthority('joint:contract:edit')")
    @Log(module = "联营合同", function = "保存支付手续费", description = "保存支付手续费设置")
    public Result<Void> savePaymentFees(
            @PathVariable Long id,
            @Valid @RequestBody List<JointPaymentFeeDTO> fees) {
        jointContractService.savePaymentFees(id, fees);
        return Result.success();
    }
    // ========== 续签/变更/终止 ==========
    @PostMapping("/{id}/renew")
    @PreAuthorize("hasAuthority('joint:contract:renew')")
    @Log(module = "联营合同", function = "续签合同", description = "续签联营合同")
    public Result<Long> renew(
            @PathVariable Long id,
            @Valid @RequestBody JointContractDetailVO dto) {
        Long newId = jointContractService.renewContract(id, dto);
        return Result.success(newId);
    }
    @PostMapping("/{id}/change")
    @PreAuthorize("hasAuthority('joint:contract:change')")
    @Log(module = "联营合同", function = "变更合同", description = "变更联营合同")
    public Result<Long> change(
            @PathVariable Long id,
            @Valid @RequestBody JointContractDetailVO dto) {
        Long newId = jointContractService.changeContract(id, dto);
        return Result.success(newId);
    }
    @PostMapping("/{id}/terminate")
    @PreAuthorize("hasAuthority('joint:contract:terminate')")
    @Log(module = "联营合同", function = "终止合同", description = "终止联营合同")
    public Result<Void> terminate(
            @PathVariable Long id,
            @RequestBody String reason) {
        jointContractService.terminateContract(id, reason);
        return Result.success();
    }
}
