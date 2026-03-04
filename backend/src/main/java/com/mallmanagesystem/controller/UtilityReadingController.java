package com.mallmanagesystem.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.mallmanagesystem.annotation.Log;
import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.entity.UtilityMeterReading;
import com.mallmanagesystem.service.IUtilityReadingService;
import com.mallmanagesystem.vo.UtilityReadingVO;
import com.mallmanagesystem.vo.UtilityStatisticsVO;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/operation/utility-reading")
@RequiredArgsConstructor
public class UtilityReadingController {

    private final IUtilityReadingService readingService;

    @GetMapping("/page")
    @PreAuthorize("hasAuthority('utility:reading:list')")
    public Result<PageResult<UtilityReadingVO>> getPage(
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "20") Integer pageSize,
            @RequestParam(required = false) String meterType,
            @RequestParam(required = false) String readingMonth,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String meterUsage,
            @RequestParam(required = false) String keyword) {
        Page<UtilityReadingVO> page = new Page<>(pageNum, pageSize);
        Page<UtilityReadingVO> result = readingService.selectPage(page, meterType, readingMonth, status, meterUsage, keyword);
        return Result.success(PageResult.of(result));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('utility:reading:query')")
    public Result<UtilityMeterReading> getById(@PathVariable Long id) {
        return Result.success(readingService.getById(id));
    }

    @PostMapping("/submit")
    @PreAuthorize("hasAuthority('utility:reading:add')")
    @Log(module = "水电煤管理", function = "录入抄表", description = "提交抄表数据",
         businessType = Log.BusinessType.INSERT, operationType = "ADD")
    public Result<UtilityMeterReading> submit(@RequestBody UtilityMeterReading reading) {
        return Result.success(readingService.submitReading(reading));
    }

    @PostMapping("/batch-submit")
    @PreAuthorize("hasAuthority('utility:reading:add')")
    @Log(module = "水电煤管理", function = "批量录入抄表", description = "批量提交抄表数据",
         businessType = Log.BusinessType.INSERT, operationType = "ADD")
    public Result<List<UtilityMeterReading>> batchSubmit(@RequestBody List<UtilityMeterReading> readings) {
        return Result.success(readingService.batchSubmit(readings));
    }

    @PutMapping("/{id}/confirm")
    @PreAuthorize("hasAuthority('utility:reading:confirm')")
    @Log(module = "水电煤管理", function = "确认抄表", description = "确认抄表数据",
         businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Void> confirm(@PathVariable Long id) {
        readingService.confirmReading(id);
        return Result.success(null);
    }

    @PostMapping("/batch-confirm")
    @PreAuthorize("hasAuthority('utility:reading:confirm')")
    @Log(module = "水电煤管理", function = "批量确认抄表", description = "批量确认抄表数据",
         businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Void> batchConfirm(@RequestBody List<Long> ids) {
        readingService.batchConfirm(ids);
        return Result.success(null);
    }

    @PostMapping("/{id}/generate-fee")
    @PreAuthorize("hasAuthority('utility:reading:generate')")
    @Log(module = "水电煤管理", function = "生成费用", description = "从抄表记录生成费用",
         businessType = Log.BusinessType.INSERT, operationType = "ADD")
    public Result<Void> generateFee(@PathVariable Long id) {
        readingService.generateFee(id);
        return Result.success(null);
    }

    @PostMapping("/batch-generate-fee")
    @PreAuthorize("hasAuthority('utility:reading:generate')")
    @Log(module = "水电煤管理", function = "批量生成费用", description = "批量从抄表记录生成费用",
         businessType = Log.BusinessType.INSERT, operationType = "ADD")
    public Result<Void> batchGenerateFee(@RequestBody List<Long> ids) {
        readingService.batchGenerateFee(ids);
        return Result.success(null);
    }

    @PostMapping("/{id}/calculate-share")
    @PreAuthorize("hasAuthority('utility:reading:generate')")
    @Log(module = "水电煤管理", function = "计算公摊", description = "公区仪表公摊计算",
         businessType = Log.BusinessType.INSERT, operationType = "ADD")
    public Result<Integer> calculateShare(@PathVariable Long id) {
        int count = readingService.calculateShare(id);
        return Result.success(count);
    }

    @PostMapping("/import")
    @PreAuthorize("hasAuthority('utility:reading:import')")
    @Log(module = "水电煤管理", function = "导入抄表", description = "Excel导入抄表数据",
         businessType = Log.BusinessType.IMPORT, operationType = "IMPORT")
    public Result<Map<String, Object>> importReadings(@RequestBody List<Map<String, String>> dataRows) {
        return Result.success(readingService.importReadings(dataRows));
    }

    @PutMapping("/{id}/abnormal-reason")
    @PreAuthorize("hasAuthority('utility:reading:confirm')")
    @Log(module = "水电煤管理", function = "填写异常原因", description = "填写抄表异常原因",
         businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Void> updateAbnormalReason(@PathVariable Long id, @RequestBody Map<String, String> body) {
        UtilityMeterReading reading = readingService.getById(id);
        if (reading == null) {
            return Result.error("记录不存在");
        }
        reading.setAbnormalReason(body.get("abnormalReason"));
        readingService.updateById(reading);
        return Result.success(null);
    }

    @GetMapping("/statistics")
    @PreAuthorize("hasAuthority('utility:reading:list')")
    public Result<UtilityStatisticsVO> statistics(
            @RequestParam(required = false) String readingMonth,
            @RequestParam(required = false) String meterType) {
        return Result.success(readingService.getStatistics(readingMonth, meterType));
    }
}
