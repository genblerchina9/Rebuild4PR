package com.mallmanagesystem.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.mallmanagesystem.annotation.Log;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.entity.SysPayInstrument;
import com.mallmanagesystem.service.ISysPayInstrumentService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;
import javax.validation.constraints.NotNull;
import java.util.List;

/**
 * 支付工具管理控制器
 */
@Slf4j
@RestController
@RequestMapping("/base/pay-instrument")
@RequiredArgsConstructor
@Validated
public class SysPayInstrumentController {

    private final ISysPayInstrumentService payInstrumentService;

    /**
     * 获取所有启用的支付工具列表（下拉选项用）
     */
    @GetMapping("/list")
    public Result<List<SysPayInstrument>> getActiveList() {
        List<SysPayInstrument> list = payInstrumentService.getActiveList();
        return Result.success(list);
    }

    /**
     * 获取支付工具分页列表
     */
    @GetMapping("/page")
    @PreAuthorize("hasAuthority('base:payInstrument:list')")
    public Result<List<SysPayInstrument>> getPage(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Integer status) {
        LambdaQueryWrapper<SysPayInstrument> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(SysPayInstrument::getDeleted, 0);
        if (status != null) {
            queryWrapper.eq(SysPayInstrument::getStatus, status);
        }
        if (keyword != null && !keyword.isEmpty()) {
            queryWrapper.and(w -> w
                    .like(SysPayInstrument::getInstrumentName, keyword)
                    .or()
                    .like(SysPayInstrument::getInstrumentCode, keyword));
        }
        queryWrapper.orderByAsc(SysPayInstrument::getSortOrder);
        List<SysPayInstrument> list = payInstrumentService.list(queryWrapper);
        return Result.success(list);
    }

    /**
     * 根据ID获取详情
     */
    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('base:payInstrument:list')")
    public Result<SysPayInstrument> getById(@PathVariable @NotNull Long id) {
        SysPayInstrument instrument = payInstrumentService.getById(id);
        if (instrument == null || instrument.getDeleted() == 1) {
            return Result.error("支付工具不存在");
        }
        return Result.success(instrument);
    }

    /**
     * 创建支付工具
     */
    @PostMapping("/create")
    @PreAuthorize("hasAuthority('base:payInstrument:add')")
    @Log(module = "支付工具", function = "新增支付工具", description = "新增支付工具",
            businessType = Log.BusinessType.INSERT, operationType = "ADD")
    public Result<Void> create(@Valid @RequestBody SysPayInstrument instrument) {
        payInstrumentService.createInstrument(instrument);
        return Result.success();
    }

    /**
     * 更新支付工具
     */
    @PutMapping("/update")
    @PreAuthorize("hasAuthority('base:payInstrument:edit')")
    @Log(module = "支付工具", function = "修改支付工具", description = "修改支付工具",
            businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Void> update(@Valid @RequestBody SysPayInstrument instrument) {
        payInstrumentService.updateInstrument(instrument);
        return Result.success();
    }

    /**
     * 删除支付工具
     */
    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('base:payInstrument:delete')")
    @Log(module = "支付工具", function = "删除支付工具", description = "删除支付工具",
            businessType = Log.BusinessType.DELETE, operationType = "DELETE")
    public Result<Void> delete(@PathVariable @NotNull Long id) {
        payInstrumentService.deleteInstrument(id);
        return Result.success();
    }

    /**
     * 更新支付工具状态
     */
    @PutMapping("/{id}/status/{status}")
    @PreAuthorize("hasAuthority('base:payInstrument:edit')")
    @Log(module = "支付工具", function = "更新支付工具状态", description = "更新支付工具状态",
            businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Void> updateStatus(
            @PathVariable @NotNull Long id,
            @PathVariable @NotNull Integer status) {
        payInstrumentService.updateStatus(id, status);
        return Result.success();
    }
}
