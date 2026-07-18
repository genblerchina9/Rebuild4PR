package com.mallmanagesystem.self.controller;

import com.mallmanagesystem.annotation.Log;
import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.self.dto.SelfWarehouseDTO;
import com.mallmanagesystem.self.dto.SelfWarehouseQueryDTO;
import com.mallmanagesystem.self.service.ISelfWarehouseService;
import com.mallmanagesystem.self.vo.SelfWarehouseVO;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;
import java.util.List;

/**
 * 自营仓库管理 Controller
 *
 * @author system
 * @since 2026-05-04
 */
@RestController
@RequestMapping("/self/warehouse")
@RequiredArgsConstructor
public class SelfWarehouseController {

    private final ISelfWarehouseService warehouseService;

    @PostMapping("/create")
    @PreAuthorize("hasAuthority('self:warehouse:create')")
    @Log(module = "仓库管理", function = "创建仓库", description = "创建自营仓库",
            businessType = Log.BusinessType.INSERT, operationType = "ADD")
    public Result<Long> create(@Valid @RequestBody SelfWarehouseDTO dto) {
        return warehouseService.create(dto);
    }

    @PutMapping("/update")
    @PreAuthorize("hasAuthority('self:warehouse:edit')")
    @Log(module = "仓库管理", function = "修改仓库", description = "修改自营仓库",
            businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Void> update(@Valid @RequestBody SelfWarehouseDTO dto) {
        return warehouseService.update(dto);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('self:warehouse:delete')")
    @Log(module = "仓库管理", function = "删除仓库", description = "删除自营仓库",
            businessType = Log.BusinessType.DELETE, operationType = "DELETE")
    public Result<Void> delete(@PathVariable Long id) {
        return warehouseService.delete(id);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('self:warehouse:list')")
    public Result<SelfWarehouseVO> detail(@PathVariable Long id) {
        return warehouseService.detail(id);
    }

    @GetMapping("/page")
    @PreAuthorize("hasAuthority('self:warehouse:list')")
    public Result<PageResult<SelfWarehouseVO>> page(SelfWarehouseQueryDTO dto) {
        return warehouseService.page(dto);
    }

    @GetMapping("/list")
    @PreAuthorize("hasAuthority('self:warehouse:list')")
    public Result<List<SelfWarehouseVO>> listAll() {
        return warehouseService.listAll();
    }

    @GetMapping("/list-by-dept")
    @PreAuthorize("hasAuthority('self:warehouse:list')")
    public Result<List<SelfWarehouseVO>> listByDept(@RequestParam Long deptId) {
        return warehouseService.listByDept(deptId);
    }

    @PutMapping("/{id}/status")
    @PreAuthorize("hasAuthority('self:warehouse:edit')")
    @Log(module = "仓库管理", function = "更新状态", description = "更新仓库状态",
            businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Void> updateStatus(@PathVariable Long id, @RequestParam Integer status) {
        return warehouseService.updateStatus(id, status);
    }
}
