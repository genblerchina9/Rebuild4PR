package com.mallmanagesystem.controller;

import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.dto.JointReportQueryDTO;
import com.mallmanagesystem.service.IJointReportService;
import com.mallmanagesystem.vo.*;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/report/joint-analysis")
@RequiredArgsConstructor
public class JointReportController {

    private final IJointReportService jointReportService;

    @GetMapping("/r9-commission")
    @PreAuthorize("hasAuthority('report:r9')")
    public Result<PageResult<SalesCommissionVO>> r9Commission(JointReportQueryDTO dto) {
        return jointReportService.r9Commission(dto);
    }

    @GetMapping("/r10-guarantee")
    @PreAuthorize("hasAuthority('report:r10')")
    public Result<PageResult<GuaranteeTrackingVO>> r10Guarantee(JointReportQueryDTO dto) {
        return jointReportService.r10Guarantee(dto);
    }

    @GetMapping("/r11-settlement")
    @PreAuthorize("hasAuthority('report:r11')")
    public Result<PageResult<SettlementProgressVO>> r11Settlement(JointReportQueryDTO dto) {
        return jointReportService.r11Settlement(dto);
    }

    @GetMapping("/r12-dashboard")
    @PreAuthorize("hasAuthority('report:r12')")
    public Result<PartnerDashboardVO> r12Dashboard(JointReportQueryDTO dto) {
        return jointReportService.r12Dashboard(dto);
    }
}
