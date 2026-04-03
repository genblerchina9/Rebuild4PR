package com.mallmanagesystem.voucher.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.mallmanagesystem.annotation.Log;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.voucher.core.entity.VcVoucherRecord;
import com.mallmanagesystem.voucher.core.entity.VcVoucherUploadDetail;
import com.mallmanagesystem.voucher.core.service.IVoucherRecordService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import javax.validation.constraints.NotNull;
import java.util.List;
import java.util.Map;

/**
 * 凭证结转记录管理控制器
 *
 * @author system
 * @since 2026-04-01
 */
@Slf4j
@RestController
@RequestMapping("/finance/voucher-record")
@RequiredArgsConstructor
@Validated
public class VoucherRecordController {

    private final IVoucherRecordService voucherRecordService;

    /**
     * 分页查询结转记录
     */
    @GetMapping("/page")
    @PreAuthorize("hasAuthority('finance:voucherRecord:list')")
    public Result<IPage<VcVoucherRecord>> getPage(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "20") Integer size,
            @RequestParam(required = false) Long voucherId,
            @RequestParam(required = false) String erpType,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String voucherDateStart,
            @RequestParam(required = false) String voucherDateEnd) {
        try {
            Page<VcVoucherRecord> pageParam = new Page<>(page, size);
            IPage<VcVoucherRecord> result = voucherRecordService.getPage(
                    pageParam, voucherId, status, voucherDateStart, voucherDateEnd, erpType);
            return Result.success(result);
        } catch (Exception e) {
            log.error("分页查询结转记录失败", e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 获取结转记录详情（解析XML）
     */
    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('finance:voucherRecord:query')")
    public Result<Map<String, Object>> getDetail(@PathVariable @NotNull Long id) {
        try {
            Map<String, Object> detail = voucherRecordService.getRecordDetail(id);
            if (detail == null) {
                return Result.error("结转记录不存在");
            }
            return Result.success(detail);
        } catch (Exception e) {
            log.error("获取结转记录详情失败, id: {}", id, e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 重新上传凭证至ERP
     */
    @PostMapping("/reupload/{id}")
    @PreAuthorize("hasAuthority('finance:voucherRecord:upload')")
    @Log(module = "结转记录", function = "重新上传", description = "重新上传凭证至ERP",
         businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Void> reupload(@PathVariable @NotNull Long id) {
        try {
            voucherRecordService.reupload(id);
            return Result.success();
        } catch (Exception e) {
            log.error("重新上传凭证失败, id: {}", id, e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 获取分组上传详情
     */
    @GetMapping("/group-details/{recordId}")
    @PreAuthorize("hasAuthority('finance:voucherRecord:query')")
    public Result<List<VcVoucherUploadDetail>> getGroupDetails(@PathVariable @NotNull Long recordId) {
        try {
            List<VcVoucherUploadDetail> details = voucherRecordService.getGroupDetails(recordId);
            return Result.success(details);
        } catch (Exception e) {
            log.error("获取分组上传详情失败, recordId: {}", recordId, e);
            return Result.error(e.getMessage());
        }
    }
}
