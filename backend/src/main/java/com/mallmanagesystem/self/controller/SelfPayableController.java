package com.mallmanagesystem.self.controller;

import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.self.dto.SelfPayableQueryDTO;
import com.mallmanagesystem.self.service.ISelfPayableService;
import com.mallmanagesystem.self.vo.SelfPayableSummaryVO;
import com.mallmanagesystem.self.vo.SelfPayableVO;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/self/payable")
@RequiredArgsConstructor
public class SelfPayableController {

    private final ISelfPayableService selfPayableService;

    @GetMapping("/page")
    @PreAuthorize("hasAuthority('self:payable:list')")
    public Result<PageResult<SelfPayableVO>> page(SelfPayableQueryDTO dto) {
        return selfPayableService.page(dto);
    }

    @GetMapping("/summary")
    @PreAuthorize("hasAuthority('self:payable:list')")
    public Result<SelfPayableSummaryVO> summary() {
        return selfPayableService.summary();
    }

    @GetMapping("/aging")
    @PreAuthorize("hasAuthority('self:payable:list')")
    public Result<PageResult<SelfPayableVO>> aging() {
        return selfPayableService.aging();
    }

    @GetMapping("/overdue")
    @PreAuthorize("hasAuthority('self:payable:list')")
    public Result<PageResult<SelfPayableVO>> overdue() {
        return selfPayableService.overdue();
    }
}
