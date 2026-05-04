package com.mallmanagesystem.self.controller;

import com.mallmanagesystem.annotation.Log;
import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.self.dto.SelfStocktakingDTO;
import com.mallmanagesystem.self.dto.SelfStocktakingItemDTO;
import com.mallmanagesystem.self.dto.SelfStocktakingQueryDTO;
import com.mallmanagesystem.self.service.ISelfStocktakingService;
import com.mallmanagesystem.self.vo.SelfStocktakingVO;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;
import java.util.List;

/**
 * 自营库存盘点管理 Controller
 *
 * @author system
 * @since 2026-05-04
 */
@RestController
@RequestMapping("/self/stocktaking")
@RequiredArgsConstructor
public class SelfStocktakingController {

    private final ISelfStocktakingService stocktakingService;

    @PostMapping("/create")
    @PreAuthorize("hasAuthority('self:stocktake:create')")
    @Log(module = "库存盘点", function = "创建盘点单", description = "创建库存盘点单",
            businessType = Log.BusinessType.INSERT, operationType = "ADD")
    public Result<Long> create(@Valid @RequestBody SelfStocktakingDTO dto) {
        return stocktakingService.create(dto);
    }

    @PutMapping("/update")
    @PreAuthorize("hasAuthority('self:stocktake:list')")
    @Log(module = "库存盘点", function = "修改盘点单", description = "修改库存盘点单",
            businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Void> update(@Valid @RequestBody SelfStocktakingDTO dto) {
        return stocktakingService.update(dto);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('self:stocktake:delete')")
    @Log(module = "库存盘点", function = "删除盘点单", description = "删除库存盘点单",
            businessType = Log.BusinessType.DELETE, operationType = "DELETE")
    public Result<Void> delete(@PathVariable Long id) {
        return stocktakingService.delete(id);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('self:stocktake:list')")
    public Result<SelfStocktakingVO> detail(@PathVariable Long id) {
        return stocktakingService.detail(id);
    }

    @GetMapping("/page")
    @PreAuthorize("hasAuthority('self:stocktake:list')")
    public Result<PageResult<SelfStocktakingVO>> page(SelfStocktakingQueryDTO dto) {
        return stocktakingService.page(dto);
    }

    @PutMapping("/{id}/record-actual")
    @PreAuthorize("hasAuthority('self:stocktake:create')")
    @Log(module = "库存盘点", function = "录入实盘", description = "录入盘点实盘数量",
            businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Void> recordActual(@PathVariable Long id, @RequestBody List<SelfStocktakingItemDTO> items) {
        return stocktakingService.recordActual(id, items);
    }

    @PostMapping("/{id}/submit")
    @PreAuthorize("hasAuthority('self:stocktake:create')")
    @Log(module = "库存盘点", function = "提交盘点", description = "提交盘点单审批",
            businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Void> submit(@PathVariable Long id) {
        return stocktakingService.submit(id);
    }

    @PostMapping("/{id}/cancel")
    @PreAuthorize("hasAuthority('self:stocktake:list')")
    @Log(module = "库存盘点", function = "取消盘点", description = "取消库存盘点单",
            businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Void> cancel(@PathVariable Long id) {
        return stocktakingService.cancel(id);
    }
}
