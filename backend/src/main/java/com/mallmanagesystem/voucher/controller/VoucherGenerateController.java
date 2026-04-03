package com.mallmanagesystem.voucher.controller;

import com.mallmanagesystem.annotation.Log;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.voucher.core.model.VoucherData;
import com.mallmanagesystem.voucher.core.service.IVoucherGenerateService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import javax.validation.constraints.NotNull;
import java.util.Map;

/**
 * 凭证生成控制器
 *
 * @author system
 * @since 2026-04-01
 */
@Slf4j
@RestController
@RequestMapping("/finance/voucher-generate")
@RequiredArgsConstructor
@Validated
public class VoucherGenerateController {

    private final IVoucherGenerateService voucherGenerateService;

    /**
     * 预演凭证（不保存、不上传）
     */
    @PostMapping("/preview")
    @PreAuthorize("hasAuthority('finance:voucherGenerate:query')")
    public Result<VoucherData> preview(@RequestBody Map<String, Object> params) {
        try {
            Long voucherDefId = Long.valueOf(params.get("voucherDefId").toString());
            VoucherData voucherData = voucherGenerateService.previewVoucher(voucherDefId, params);
            return Result.success(voucherData);
        } catch (Exception e) {
            log.error("预演凭证失败", e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 生成凭证（可同时上传至ERP）
     */
    @PostMapping("/generate")
    @PreAuthorize("hasAuthority('finance:voucherGenerate:add')")
    @Log(module = "凭证生成", function = "生成凭证", description = "生成凭证",
         businessType = Log.BusinessType.INSERT, operationType = "ADD")
    public Result<VoucherData> generate(@RequestBody Map<String, Object> params) {
        try {
            Long voucherDefId = Long.valueOf(params.get("voucherDefId").toString());
            boolean upload = Boolean.TRUE.equals(params.get("upload"));
            VoucherData voucherData = voucherGenerateService.generateVoucher(voucherDefId, params, upload);
            return Result.success(voucherData);
        } catch (Exception e) {
            log.error("生成凭证失败", e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 上传凭证至ERP
     */
    @PostMapping("/upload/{recordId}")
    @PreAuthorize("hasAuthority('finance:voucherGenerate:upload')")
    @Log(module = "凭证生成", function = "上传ERP", description = "上传凭证至ERP",
         businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Void> upload(@PathVariable @NotNull Long recordId) {
        try {
            voucherGenerateService.uploadToErp(recordId);
            return Result.success();
        } catch (Exception e) {
            log.error("上传凭证至ERP失败, recordId: {}", recordId, e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 分组上传凭证至ERP
     */
    @PostMapping("/upload-grouped/{recordId}")
    @PreAuthorize("hasAuthority('finance:voucherGenerate:upload')")
    @Log(module = "凭证生成", function = "分组上传ERP", description = "分组上传凭证至ERP",
         businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Void> uploadGrouped(@PathVariable @NotNull Long recordId) {
        try {
            voucherGenerateService.batchUploadGrouped(recordId);
            return Result.success();
        } catch (Exception e) {
            log.error("分组上传凭证至ERP失败, recordId: {}", recordId, e);
            return Result.error(e.getMessage());
        }
    }
}
