package com.mallmanagesystem.self.controller;

import com.mallmanagesystem.annotation.Log;
import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.self.dto.SelfTransferDTO;
import com.mallmanagesystem.self.dto.SelfTransferQueryDTO;
import com.mallmanagesystem.self.service.ISelfTransferService;
import com.mallmanagesystem.self.vo.SelfTransferVO;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;

/**
 * 自营库存调拨管理 Controller
 *
 * @author system
 * @since 2026-05-04
 */
@RestController
@RequestMapping("/self/transfer")
@RequiredArgsConstructor
public class SelfTransferController {

    private final ISelfTransferService transferService;

    @PostMapping("/create")
    @PreAuthorize("hasAuthority('self:transfer:create')")
    @Log(module = "库存调拨", function = "创建调拨单", description = "创建自营库存调拨单",
            businessType = Log.BusinessType.INSERT, operationType = "ADD")
    public Result<Long> create(@Valid @RequestBody SelfTransferDTO dto) {
        return transferService.create(dto);
    }

    @PutMapping("/update")
    @PreAuthorize("hasAuthority('self:transfer:list')")
    @Log(module = "库存调拨", function = "修改调拨单", description = "修改自营库存调拨单",
            businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Void> update(@Valid @RequestBody SelfTransferDTO dto) {
        return transferService.update(dto);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('self:transfer:delete')")
    @Log(module = "库存调拨", function = "删除调拨单", description = "删除自营库存调拨单",
            businessType = Log.BusinessType.DELETE, operationType = "DELETE")
    public Result<Void> delete(@PathVariable Long id) {
        return transferService.delete(id);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('self:transfer:list')")
    public Result<SelfTransferVO> detail(@PathVariable Long id) {
        return transferService.detail(id);
    }

    @GetMapping("/page")
    @PreAuthorize("hasAuthority('self:transfer:list')")
    public Result<PageResult<SelfTransferVO>> page(SelfTransferQueryDTO dto) {
        return transferService.page(dto);
    }

    @PostMapping("/{id}/confirm")
    @PreAuthorize("hasAuthority('self:transfer:create')")
    @Log(module = "库存调拨", function = "确认调拨", description = "确认自营库存调拨",
            businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Void> confirm(@PathVariable Long id) {
        return transferService.confirm(id);
    }

    @PostMapping("/{id}/ship")
    @PreAuthorize("hasAuthority('self:transfer:create')")
    @Log(module = "库存调拨", function = "发运调拨", description = "发运自营库存调拨",
            businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Void> ship(@PathVariable Long id) {
        return transferService.ship(id);
    }

    @PostMapping("/{id}/receive")
    @PreAuthorize("hasAuthority('self:transfer:create')")
    @Log(module = "库存调拨", function = "接收调拨", description = "接收自营库存调拨",
            businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Void> receive(@PathVariable Long id) {
        return transferService.receive(id);
    }

    @PostMapping("/{id}/cancel")
    @PreAuthorize("hasAuthority('self:transfer:create')")
    @Log(module = "库存调拨", function = "取消调拨", description = "取消自营库存调拨",
            businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Void> cancel(@PathVariable Long id) {
        return transferService.cancel(id);
    }
}
