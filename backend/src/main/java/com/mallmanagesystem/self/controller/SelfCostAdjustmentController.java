package com.mallmanagesystem.self.controller;

import com.mallmanagesystem.annotation.Log;
import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.self.dto.SelfCostAdjustmentDTO;
import com.mallmanagesystem.self.dto.SelfCostAdjustmentQueryDTO;
import com.mallmanagesystem.self.service.ISelfCostAdjustmentService;
import com.mallmanagesystem.self.vo.SelfCostAdjustmentVO;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/self/cost-adjustment")
@RequiredArgsConstructor
public class SelfCostAdjustmentController {

    private final ISelfCostAdjustmentService costAdjustmentService;

    @PostMapping("/create")
    @PreAuthorize("hasAuthority('self:cost:adjustment:edit')")
    @Log(module = "成本调整", function = "创建调整", description = "创建暂估成本调整单",
            businessType = Log.BusinessType.INSERT, operationType = "ADD")
    public Result<Long> create(@Validated @RequestBody SelfCostAdjustmentDTO dto) {
        return costAdjustmentService.create(dto);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('self:cost:adjustment')")
    public Result<SelfCostAdjustmentVO> detail(@PathVariable Long id) {
        return costAdjustmentService.detail(id);
    }

    @GetMapping("/page")
    @PreAuthorize("hasAuthority('self:cost:adjustment')")
    public Result<PageResult<SelfCostAdjustmentVO>> page(SelfCostAdjustmentQueryDTO dto) {
        return costAdjustmentService.page(dto);
    }

    @PostMapping("/{id}/confirm")
    @PreAuthorize("hasAuthority('self:cost:adjustment:edit')")
    @Log(module = "成本调整", function = "确认调整", description = "确认暂估成本调整",
            businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Void> confirm(@PathVariable Long id) {
        return costAdjustmentService.confirm(id);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('self:cost:adjustment:edit')")
    @Log(module = "成本调整", function = "删除调整", description = "删除暂估成本调整单",
            businessType = Log.BusinessType.DELETE, operationType = "DELETE")
    public Result<Void> delete(@PathVariable Long id) {
        return costAdjustmentService.delete(id);
    }
}
