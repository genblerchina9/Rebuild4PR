package com.mallmanagesystem.self.controller;

import com.mallmanagesystem.annotation.Log;
import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.self.dto.SelfInboundDTO;
import com.mallmanagesystem.self.dto.SelfInboundQueryDTO;
import com.mallmanagesystem.self.service.ISelfInboundService;
import com.mallmanagesystem.self.vo.SelfInboundVO;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;

/**
 * 自营采购入库管理 Controller
 *
 * @author system
 * @since 2026-05-04
 */
@RestController
@RequestMapping("/self/inbound")
@RequiredArgsConstructor
public class SelfInboundController {

    private final ISelfInboundService inboundService;

    @PostMapping("/create")
    @PreAuthorize("hasAuthority('self:inbound:create')")
    @Log(module = "采购入库", function = "创建入库单", description = "创建自营采购入库单",
            businessType = Log.BusinessType.INSERT, operationType = "ADD")
    public Result<Long> create(@Valid @RequestBody SelfInboundDTO dto) {
        return inboundService.create(dto);
    }

    @PutMapping("/update")
    @PreAuthorize("hasAuthority('self:inbound:edit')")
    @Log(module = "采购入库", function = "修改入库单", description = "修改自营采购入库单",
            businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Void> update(@Valid @RequestBody SelfInboundDTO dto) {
        return inboundService.update(dto);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('self:inbound:delete')")
    @Log(module = "采购入库", function = "删除入库单", description = "删除自营采购入库单",
            businessType = Log.BusinessType.DELETE, operationType = "DELETE")
    public Result<Void> delete(@PathVariable Long id) {
        return inboundService.delete(id);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('self:inbound:list')")
    public Result<SelfInboundVO> detail(@PathVariable Long id) {
        return inboundService.detail(id);
    }

    @GetMapping("/page")
    @PreAuthorize("hasAuthority('self:inbound:list')")
    public Result<PageResult<SelfInboundVO>> page(SelfInboundQueryDTO dto) {
        return inboundService.page(dto);
    }

    @PostMapping("/{id}/confirm")
    @PreAuthorize("hasAuthority('self:inbound:edit')")
    @Log(module = "采购入库", function = "确认入库", description = "确认自营采购入库",
            businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Void> confirm(@PathVariable Long id) {
        return inboundService.confirm(id);
    }

    @PostMapping("/{id}/cancel")
    @PreAuthorize("hasAuthority('self:inbound:edit')")
    @Log(module = "采购入库", function = "取消入库", description = "取消自营采购入库",
            businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Void> cancel(@PathVariable Long id) {
        return inboundService.cancel(id);
    }
}
