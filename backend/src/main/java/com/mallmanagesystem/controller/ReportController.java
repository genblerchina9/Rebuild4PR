package com.mallmanagesystem.controller;

import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.service.IReportService;
import com.mallmanagesystem.vo.report.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

/**
 * 报表中心Controller
 */
@Slf4j
@RestController
@RequestMapping("/report")
@RequiredArgsConstructor
public class ReportController {

    private final IReportService reportService;

    /**
     * 铺位台账总览
     */
    @GetMapping("/asset/shop-ledger")
    @PreAuthorize("hasAuthority('report:asset:ledger')")
    public Result<Map<String, Object>> getShopLedger(
            @RequestParam(required = false) Long buildingId,
            @RequestParam(required = false) Long floorId,
            @RequestParam(required = false) String businessType,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String progressStatus,
            @RequestParam(required = false) String keyword) {
        try {
            Map<String, Object> params = new HashMap<>();
            if (buildingId != null) params.put("buildingId", buildingId);
            if (floorId != null) params.put("floorId", floorId);
            if (businessType != null && !businessType.isEmpty()) params.put("businessType", businessType);
            if (status != null && !status.isEmpty()) params.put("status", status);
            if (progressStatus != null && !progressStatus.isEmpty()) params.put("progressStatus", progressStatus);
            if (keyword != null && !keyword.isEmpty()) params.put("keyword", keyword);
            return Result.success(reportService.getShopLedger(params));
        } catch (Exception e) {
            log.error("查询铺位台账失败", e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 出租率分析
     */
    @GetMapping("/asset/lease-rate")
    @PreAuthorize("hasAuthority('report:asset:leaseRate')")
    public Result<Map<String, Object>> getLeaseRateAnalysis() {
        try {
            return Result.success(reportService.getLeaseRateAnalysis());
        } catch (Exception e) {
            log.error("查询出租率分析失败", e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 合同到期预警
     */
    @GetMapping("/asset/contract-expiry")
    @PreAuthorize("hasAuthority('report:asset:expiry')")
    public Result<Map<String, Object>> getContractExpiry(
            @RequestParam(required = false) Integer withinDays,
            @RequestParam(required = false) Long buildingId,
            @RequestParam(required = false) String businessType) {
        try {
            Map<String, Object> params = new HashMap<>();
            if (withinDays != null) params.put("withinDays", withinDays);
            if (buildingId != null) params.put("buildingId", buildingId);
            if (businessType != null && !businessType.isEmpty()) params.put("businessType", businessType);
            return Result.success(reportService.getContractExpiry(params));
        } catch (Exception e) {
            log.error("查询合同到期预警失败", e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 招商进度总览
     */
    @GetMapping("/leasing/progress")
    @PreAuthorize("hasAuthority('report:leasing:progress')")
    public Result<LeasingProgressVO> getLeasingProgress() {
        try {
            return Result.success(reportService.getLeasingProgress());
        } catch (Exception e) {
            log.error("查询招商进度总览失败", e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 租金收入月报
     */
    @GetMapping("/finance/revenue-monthly")
    @PreAuthorize("hasAuthority('report:finance:revenue')")
    public Result<RevenueMonthlyVO> getRevenueMonthly(
            @RequestParam(required = false) String startMonth,
            @RequestParam(required = false) String endMonth) {
        try {
            return Result.success(reportService.getRevenueMonthly(startMonth, endMonth));
        } catch (Exception e) {
            log.error("查询租金收入月报失败", e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 收缴率与欠租预警
     */
    @GetMapping("/finance/collection-alert")
    @PreAuthorize("hasAuthority('report:finance:collection')")
    public Result<CollectionAlertVO> getCollectionAlert() {
        try {
            return Result.success(reportService.getCollectionAlert());
        } catch (Exception e) {
            log.error("查询收缴预警失败", e);
            return Result.error(e.getMessage());
        }
    }
}
