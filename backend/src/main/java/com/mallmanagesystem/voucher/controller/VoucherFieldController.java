package com.mallmanagesystem.voucher.controller;

import com.mallmanagesystem.annotation.Log;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.voucher.core.entity.VcFieldDef;
import com.mallmanagesystem.voucher.core.service.IVoucherFieldService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import javax.validation.constraints.NotNull;
import java.util.List;

/**
 * 凭证字段定义管理控制器
 *
 * @author system
 * @since 2026-04-02
 */
@Slf4j
@RestController
@RequestMapping("/finance/voucher-field")
@RequiredArgsConstructor
@Validated
public class VoucherFieldController {

    private final IVoucherFieldService voucherFieldService;

    /**
     * 查询字段定义列表
     */
    @GetMapping("/list")
    @PreAuthorize("hasAuthority('finance:voucherDef:list')")
    public Result<List<VcFieldDef>> list(
            @RequestParam(required = false) String erpType,
            @RequestParam(required = false) Integer type) {
        try {
            List<VcFieldDef> list = voucherFieldService.getByErpTypeAndType(erpType, type);
            return Result.success(list);
        } catch (Exception e) {
            log.error("查询字段定义列表失败", e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 获取字段定义详情
     */
    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('finance:voucherDef:query')")
    public Result<VcFieldDef> getById(@PathVariable @NotNull Long id) {
        try {
            VcFieldDef field = voucherFieldService.getById(id);
            return Result.success(field);
        } catch (Exception e) {
            log.error("获取字段定义详情失败, id: {}", id, e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 创建字段定义
     */
    @PostMapping("/create")
    @PreAuthorize("hasAuthority('finance:voucherDef:add')")
    @Log(module = "凭证字段", function = "创建字段定义", description = "创建凭证字段定义",
         businessType = Log.BusinessType.INSERT, operationType = "ADD")
    public Result<Void> create(@RequestBody VcFieldDef fieldDef) {
        try {
            voucherFieldService.save(fieldDef);
            return Result.success();
        } catch (Exception e) {
            log.error("创建字段定义失败", e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 修改字段定义
     */
    @PutMapping("/update")
    @PreAuthorize("hasAuthority('finance:voucherDef:edit')")
    @Log(module = "凭证字段", function = "修改字段定义", description = "修改凭证字段定义",
         businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Void> update(@RequestBody VcFieldDef fieldDef) {
        try {
            voucherFieldService.updateById(fieldDef);
            return Result.success();
        } catch (Exception e) {
            log.error("修改字段定义失败, id: {}", fieldDef.getId(), e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 删除字段定义
     */
    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('finance:voucherDef:remove')")
    @Log(module = "凭证字段", function = "删除字段定义", description = "删除凭证字段定义",
         businessType = Log.BusinessType.DELETE, operationType = "DELETE")
    public Result<Void> delete(@PathVariable @NotNull Long id) {
        try {
            voucherFieldService.removeById(id);
            return Result.success();
        } catch (Exception e) {
            log.error("删除字段定义失败, id: {}", id, e);
            return Result.error(e.getMessage());
        }
    }
}
