package com.mallmanagesystem.self.report.controller;

import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.self.report.*;
import com.mallmanagesystem.self.report.dto.*;
import com.mallmanagesystem.self.report.vo.*;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/self/report")
@RequiredArgsConstructor
public class SelfReportController {

    private final R13RealtimeInventoryService r13Service;
    private final R14BatchAgeService r14Service;
    private final R15TurnoverService r15Service;
    private final R16GrossProfitService r16Service;
    private final R17PSIReportService r17Service;
    private final R18PayableSummaryService r18Service;
    private final R19SupplierReconciliationService r19Service;

    @GetMapping("/r13")
    @PreAuthorize("hasAuthority('self:report:r13')")
    public Result<PageResult<R13RealtimeInventoryVO>> r13(R13QueryDTO dto) {
        return Result.success(r13Service.query(dto));
    }

    @GetMapping("/r14")
    @PreAuthorize("hasAuthority('self:report:r14')")
    public Result<PageResult<R14BatchAgeVO>> r14(R14QueryDTO dto) {
        return Result.success(r14Service.query(dto));
    }

    @GetMapping("/r15")
    @PreAuthorize("hasAuthority('self:report:r15')")
    public Result<PageResult<R15TurnoverVO>> r15(R15QueryDTO dto) {
        return Result.success(r15Service.query(dto));
    }

    @GetMapping("/r16")
    @PreAuthorize("hasAuthority('self:report:r16')")
    public Result<PageResult<R16GrossProfitVO>> r16(R16QueryDTO dto) {
        return Result.success(r16Service.query(dto));
    }

    @GetMapping("/r17")
    @PreAuthorize("hasAuthority('self:report:r17')")
    public Result<PageResult<R17PSIVO>> r17(R17QueryDTO dto) {
        return Result.success(r17Service.query(dto));
    }

    @GetMapping("/r18")
    @PreAuthorize("hasAuthority('self:report:r18')")
    public Result<PageResult<R18PayableSummaryVO>> r18(R18QueryDTO dto) {
        return Result.success(r18Service.query(dto));
    }

    @GetMapping("/r19")
    @PreAuthorize("hasAuthority('self:report:r19')")
    public Result<PageResult<R19SupplierReconciliationVO>> r19(R19QueryDTO dto) {
        return Result.success(r19Service.query(dto));
    }
}
