package com.mallmanagesystem.self.controller;

import com.mallmanagesystem.annotation.Log;
import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.self.dto.SelfInventoryLossDTO;
import com.mallmanagesystem.self.dto.SelfInventoryLossQueryDTO;
import com.mallmanagesystem.self.service.ISelfInventoryLossService;
import com.mallmanagesystem.self.vo.SelfInventoryLossVO;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;

/**
 * 自营库存损溢管理 Controller
 *
 * @author system
 * @since 2026-05-04
 */
@RestController
@RequestMapping("/self/loss")
@RequiredArgsConstructor
public class SelfInventoryLossController {

    private final ISelfInventoryLossService lossService;

    @PostMapping("/create")
    @PreAuthorize("hasAuthority('self:loss:list')")
    @Log(module = "损溢管理", function = "创建损溢", description = "创建库存损溢单",
            businessType = Log.BusinessType.INSERT, operationType = "ADD")
    public Result<Long> create(@Valid @RequestBody SelfInventoryLossDTO dto) {
        return lossService.create(dto);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('self:loss:list')")
    public Result<SelfInventoryLossVO> detail(@PathVariable Long id) {
        return lossService.detail(id);
    }

    @GetMapping("/page")
    @PreAuthorize("hasAuthority('self:loss:list')")
    public Result<PageResult<SelfInventoryLossVO>> page(SelfInventoryLossQueryDTO dto) {
        return lossService.page(dto);
    }

    @PostMapping("/{id}/confirm")
    @PreAuthorize("hasAuthority('self:loss:confirm')")
    @Log(module = "损溢管理", function = "确认损溢", description = "确认库存损溢单",
            businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Void> confirm(@PathVariable Long id) {
        return lossService.confirm(id);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('self:loss:list')")
    @Log(module = "损溢管理", function = "删除损溢", description = "删除库存损溢单",
            businessType = Log.BusinessType.DELETE, operationType = "DELETE")
    public Result<Void> delete(@PathVariable Long id) {
        return lossService.delete(id);
    }
}
