package com.mallmanagesystem.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.mallmanagesystem.annotation.Log;
import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.entity.UtilityMeter;
import com.mallmanagesystem.service.IUtilityMeterService;
import com.mallmanagesystem.vo.UtilityMeterVO;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/api/operation/utility-meter")
@RequiredArgsConstructor
public class UtilityMeterController {

    private final IUtilityMeterService meterService;

    @GetMapping("/page")
    @PreAuthorize("hasAuthority('utility:meter:list')")
    public Result<PageResult<UtilityMeterVO>> getPage(
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "20") Integer pageSize,
            @RequestParam(required = false) String meterType,
            @RequestParam(required = false) String meterUsage,
            @RequestParam(required = false) Long buildingId,
            @RequestParam(required = false) Long floorId,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String keyword) {
        Page<UtilityMeterVO> page = new Page<>(pageNum, pageSize);
        Page<UtilityMeterVO> result = meterService.selectPage(page, meterType, meterUsage, buildingId, floorId, status, keyword);
        return Result.success(PageResult.of(result));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('utility:meter:query')")
    public Result<UtilityMeter> getById(@PathVariable Long id) {
        return Result.success(meterService.getById(id));
    }

    @PostMapping("/create")
    @PreAuthorize("hasAuthority('utility:meter:add')")
    @Log(module = "水电煤管理", function = "新增仪表", description = "新增仪表台账",
         businessType = Log.BusinessType.INSERT, operationType = "ADD")
    public Result<UtilityMeter> create(@RequestBody UtilityMeter meter) {
        return Result.success(meterService.createMeter(meter));
    }

    @PutMapping("/update")
    @PreAuthorize("hasAuthority('utility:meter:edit')")
    @Log(module = "水电煤管理", function = "修改仪表", description = "修改仪表台账",
         businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<UtilityMeter> update(@RequestBody UtilityMeter meter) {
        return Result.success(meterService.updateMeter(meter));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('utility:meter:remove')")
    @Log(module = "水电煤管理", function = "删除仪表", description = "删除仪表台账",
         businessType = Log.BusinessType.DELETE, operationType = "DELETE")
    public Result<Void> delete(@PathVariable Long id) {
        meterService.deleteMeter(id);
        return Result.success(null);
    }

    @PutMapping("/{id}/bindContract")
    @PreAuthorize("hasAuthority('utility:meter:edit')")
    @Log(module = "水电煤管理", function = "绑定合同", description = "仪表绑定合同",
         businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Void> bindContract(@PathVariable Long id, @RequestParam Long contractId) {
        meterService.bindContract(id, contractId);
        return Result.success(null);
    }

    @PostMapping("/replace")
    @PreAuthorize("hasAuthority('utility:meter:edit')")
    @Log(module = "水电煤管理", function = "换表", description = "仪表换表操作",
         businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<UtilityMeter> replaceMeter(
            @RequestParam Long oldMeterId,
            @RequestParam BigDecimal finalReading,
            @RequestBody UtilityMeter newMeter) {
        return Result.success(meterService.replaceMeter(oldMeterId, newMeter, finalReading));
    }

    @GetMapping("/by-shop/{shopId}")
    @PreAuthorize("hasAuthority('utility:meter:list')")
    public Result<List<UtilityMeter>> getByShop(@PathVariable Long shopId) {
        return Result.success(meterService.getByShopId(shopId));
    }
}
