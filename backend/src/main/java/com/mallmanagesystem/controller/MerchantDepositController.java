package com.mallmanagesystem.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.mallmanagesystem.annotation.Log;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.dto.*;
import com.mallmanagesystem.entity.BaseFeeItem;
import com.mallmanagesystem.entity.MerchantDeposit;
import com.mallmanagesystem.service.IMerchantDepositService;
import com.mallmanagesystem.vo.*;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 保证金管理 Controller
 */
@RestController
@RequestMapping("/payment/deposit")
@RequiredArgsConstructor
public class MerchantDepositController {

    private final IMerchantDepositService depositService;

    /**
     * 分页查询
     */
    @GetMapping("/page")
    @PreAuthorize("hasAuthority('payment:deposit:list')")
    public Result<Page<DepositVO>> getPage(
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize,
            @RequestParam(required = false) Long merchantId,
            @RequestParam(required = false) String depositType,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String sourceType,
            @RequestParam(required = false) String dateStart,
            @RequestParam(required = false) String dateEnd) {
        Page<MerchantDeposit> page = new Page<>(pageNum, pageSize);
        return Result.success(depositService.getPage(page, merchantId, depositType, status, sourceType, dateStart, dateEnd));
    }

    /**
     * 获取详情
     */
    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('payment:deposit:list')")
    public Result<DepositVO> getDetail(@PathVariable Long id) {
        return Result.success(depositService.getDetail(id));
    }

    /**
     * 新增保证金
     */
    @PostMapping
    @PreAuthorize("hasAuthority('payment:deposit:add')")
    @Log(module = "保证金管理", function = "新增保证金", description = "新增保证金记录",
         businessType = Log.BusinessType.INSERT, operationType = "ADD")
    public Result<MerchantDeposit> create(@RequestBody DepositCreateDTO dto) {
        return Result.success(depositService.create(dto));
    }

    /**
     * 更新保证金（仅待收状态可编辑）
     */
    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('payment:deposit:edit')")
    @Log(module = "保证金管理", function = "编辑保证金", description = "编辑保证金记录",
         businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<MerchantDeposit> update(@PathVariable Long id, @RequestBody DepositCreateDTO dto) {
        return Result.success(depositService.update(id, dto));
    }

    /**
     * 删除保证金（仅待收状态可删除）
     */
    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('payment:deposit:delete')")
    @Log(module = "保证金管理", function = "删除保证金", description = "删除保证金记录",
         businessType = Log.BusinessType.DELETE, operationType = "DELETE")
    public Result<Void> delete(@PathVariable Long id) {
        depositService.removeById(id);
        return Result.success();
    }

    /**
     * 收款确认
     */
    @PutMapping("/{id}/receive")
    @PreAuthorize("hasAuthority('payment:deposit:receive')")
    @Log(module = "保证金管理", function = "收款确认", description = "确认保证金收款",
         businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<MerchantDeposit> receive(@PathVariable Long id, @RequestBody DepositReceiveDTO dto) {
        dto.setDepositId(id);
        return Result.success(depositService.receive(dto));
    }

    /**
     * 发起扣款
     */
    @PostMapping("/{id}/deduct")
    @PreAuthorize("hasAuthority('payment:deposit:deduct')")
    @Log(module = "保证金管理", function = "发起扣款", description = "发起保证金扣款",
         businessType = Log.BusinessType.INSERT, operationType = "ADD")
    public Result<DepositRecordVO> deduct(@PathVariable Long id, @RequestBody DepositDeductDTO dto) {
        dto.setDepositId(id);
        return Result.success(depositService.deduct(dto));
    }

    /**
     * 发起退款
     */
    @PostMapping("/{id}/refund")
    @PreAuthorize("hasAuthority('payment:deposit:refund')")
    @Log(module = "保证金管理", function = "发起退款", description = "发起保证金退款",
         businessType = Log.BusinessType.INSERT, operationType = "ADD")
    public Result<DepositRecordVO> refund(@PathVariable Long id, @RequestBody DepositRefundDTO dto) {
        dto.setDepositId(id);
        return Result.success(depositService.refund(dto));
    }

    /**
     * 商户申请抵扣
     */
    @PostMapping("/{id}/offset-apply")
    @Log(module = "保证金管理", function = "申请抵扣", description = "商户申请保证金抵扣",
         businessType = Log.BusinessType.INSERT, operationType = "ADD")
    public Result<DepositRecordVO> offsetApply(@PathVariable Long id, @RequestBody DepositOffsetDTO dto) {
        dto.setDepositId(id);
        return Result.success(depositService.offsetApply(dto));
    }

    /**
     * 意向金转正
     */
    @PostMapping("/{id}/convert")
    @PreAuthorize("hasAuthority('payment:deposit:convert')")
    @Log(module = "保证金管理", function = "意向金转正", description = "意向金转正式保证金",
         businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<MerchantDeposit> convert(@PathVariable Long id, @RequestBody DepositConvertDTO dto) {
        dto.setDepositId(id);
        return Result.success(depositService.convert(dto));
    }

    /**
     * 审批通过
     */
    @PutMapping("/approve/{recordId}")
    @PreAuthorize("hasAuthority('payment:deposit:approve')")
    @Log(module = "保证金管理", function = "审批通过", description = "审批通过保证金操作",
         businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Void> approve(@PathVariable Long recordId, @RequestBody DepositApprovalDTO dto) {
        dto.setRecordId(recordId);
        depositService.approve(dto);
        return Result.success();
    }

    /**
     * 审批驳回
     */
    @PutMapping("/reject/{recordId}")
    @PreAuthorize("hasAuthority('payment:deposit:approve')")
    @Log(module = "保证金管理", function = "审批驳回", description = "审批驳回保证金操作",
         businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Void> reject(@PathVariable Long recordId, @RequestBody DepositApprovalDTO dto) {
        dto.setRecordId(recordId);
        depositService.reject(dto);
        return Result.success();
    }

    /**
     * 执行操作
     */
    @PutMapping("/execute/{recordId}")
    @PreAuthorize("hasAuthority('payment:deposit:execute')")
    @Log(module = "保证金管理", function = "执行操作", description = "财务执行保证金操作",
         businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Void> execute(@PathVariable Long recordId, @RequestBody DepositExecuteDTO dto) {
        dto.setRecordId(recordId);
        depositService.execute(dto);
        return Result.success();
    }

    /**
     * 取消操作
     */
    @PutMapping("/cancel/{recordId}")
    @PreAuthorize("hasAuthority('payment:deposit:approve')")
    @Log(module = "保证金管理", function = "取消操作", description = "取消保证金操作",
         businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Void> cancel(@PathVariable Long recordId, @RequestParam(required = false) String remark) {
        depositService.cancelRecord(recordId, remark);
        return Result.success();
    }

    /**
     * 获取操作记录
     */
    @GetMapping("/{id}/records")
    @PreAuthorize("hasAuthority('payment:deposit:list')")
    public Result<List<DepositRecordVO>> getRecords(@PathVariable Long id) {
        return Result.success(depositService.getRecords(id));
    }

    /**
     * 获取时间线
     */
    @GetMapping("/{id}/timeline")
    @PreAuthorize("hasAuthority('payment:deposit:list')")
    public Result<List<DepositRecordVO>> getTimeline(@PathVariable Long id) {
        return Result.success(depositService.getTimeline(id));
    }

    /**
     * 获取统计汇总
     */
    @GetMapping("/summary")
    @PreAuthorize("hasAuthority('payment:deposit:list')")
    public Result<DepositSummaryVO> getSummary() {
        return Result.success(depositService.getSummary());
    }

    /**
     * 校验商户欠费
     */
    @GetMapping("/check-arrears/{merchantId}")
    @PreAuthorize("hasAuthority('payment:deposit:list')")
    public Result<ArrearsCheckVO> checkArrears(@PathVariable Long merchantId) {
        return Result.success(depositService.checkArrears(merchantId));
    }

    /**
     * 根据合同查询保证金
     */
    @GetMapping("/contract/{contractId}")
    @PreAuthorize("hasAuthority('payment:deposit:list')")
    public Result<List<MerchantDeposit>> getByContractId(@PathVariable Long contractId) {
        return Result.success(depositService.getByContractId(contractId));
    }

    /**
     * 根据意向查询意向金
     */
    @GetMapping("/intention/{intentionId}")
    @PreAuthorize("hasAuthority('payment:deposit:list')")
    public Result<MerchantDeposit> getByIntentionId(@PathVariable Long intentionId) {
        return Result.success(depositService.getByIntentionId(intentionId));
    }

    /**
     * 获取保证金类型列表（费用项目 DEPOSIT 类别）
     */
    @GetMapping("/types/deposit")
    @PreAuthorize("hasAuthority('payment:deposit:list')")
    public Result<List<BaseFeeItem>> getDepositTypes() {
        return Result.success(depositService.getDepositTypes());
    }

    /**
     * 获取意向金类型列表（费用项目 INTENTION 类别）
     */
    @GetMapping("/types/intention")
    @PreAuthorize("hasAuthority('payment:deposit:list')")
    public Result<List<BaseFeeItem>> getIntentionTypes() {
        return Result.success(depositService.getIntentionTypes());
    }
}
