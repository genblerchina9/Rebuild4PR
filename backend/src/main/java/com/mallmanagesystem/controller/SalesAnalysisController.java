package com.mallmanagesystem.controller;

import com.mallmanagesystem.annotation.Log;
import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.dto.SalesReportQueryDTO;
import com.mallmanagesystem.service.ISalesAnalysisService;
import com.mallmanagesystem.vo.*;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/report/sales-analysis")
@RequiredArgsConstructor
public class SalesAnalysisController {

    private final ISalesAnalysisService salesAnalysisService;

    @GetMapping("/r1-daily")
    @PreAuthorize("hasAuthority('report:r1')")
    public Result<PageResult<SalesDailyReportVO>> r1Daily(SalesReportQueryDTO dto) {
        return salesAnalysisService.r1Daily(dto);
    }

    @GetMapping("/r2-monthly")
    @PreAuthorize("hasAuthority('report:r2')")
    public Result<PageResult<SalesDailyReportVO>> r2Monthly(SalesReportQueryDTO dto) {
        return salesAnalysisService.r2Monthly(dto);
    }

    @GetMapping("/r3-detail")
    @PreAuthorize("hasAuthority('report:r3')")
    public Result<PageResult<Map<String, Object>>> r3Detail(SalesReportQueryDTO dto) {
        return salesAnalysisService.r3Detail(dto);
    }

    @GetMapping("/r4-ranking")
    @PreAuthorize("hasAuthority('report:r4')")
    public Result<PageResult<SalesRankingVO>> r4Ranking(SalesReportQueryDTO dto) {
        return salesAnalysisService.r4Ranking(dto);
    }

    @GetMapping("/r5-structure")
    @PreAuthorize("hasAuthority('report:r5')")
    public Result<PageResult<SalesStructureVO>> r5Structure(SalesReportQueryDTO dto) {
        return salesAnalysisService.r5Structure(dto);
    }

    @GetMapping("/r6-customer")
    @PreAuthorize("hasAuthority('report:r6')")
    public Result<PageResult<SalesCustomerVO>> r6Customer(SalesReportQueryDTO dto) {
        return salesAnalysisService.r6Customer(dto);
    }

    @GetMapping("/r7-return")
    @PreAuthorize("hasAuthority('report:r7')")
    public Result<PageResult<SalesReturnVO>> r7Return(SalesReportQueryDTO dto) {
        return salesAnalysisService.r7Return(dto);
    }

    @GetMapping("/r8-trend")
    @PreAuthorize("hasAuthority('report:r8')")
    public Result<PageResult<SalesTrendVO>> r8Trend(SalesReportQueryDTO dto) {
        return salesAnalysisService.r8Trend(dto);
    }

    @GetMapping("/tax-mode")
    public Result<String> getTaxMode() {
        return salesAnalysisService.getTaxMode();
    }

    @PutMapping("/tax-mode")
    @Log(module = "销售报表", function = "口径切换", description = "设置含税/去税口径",
         businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Void> setTaxMode(@RequestParam String taxMode) {
        return salesAnalysisService.setTaxMode(taxMode);
    }
}
