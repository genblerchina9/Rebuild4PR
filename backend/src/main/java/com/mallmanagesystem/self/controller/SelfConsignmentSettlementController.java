package com.mallmanagesystem.self.controller;

import com.mallmanagesystem.annotation.Log;
import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.self.dto.SelfConsignmentSettlementDTO;
import com.mallmanagesystem.self.dto.SelfConsignmentSettlementQueryDTO;
import com.mallmanagesystem.self.service.ISelfConsignmentSettlementService;
import com.mallmanagesystem.self.vo.SelfConsignmentSettlementVO;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/self/consignment-settlement")
@RequiredArgsConstructor
public class SelfConsignmentSettlementController {

    private final ISelfConsignmentSettlementService consignmentSettlementService;

    @PostMapping("/create")
    @PreAuthorize("hasAuthority('self:settlement:create')")
    @Log(module = "代销月结", function = "创建结算单", description = "创建代销月结算单",
            businessType = Log.BusinessType.INSERT, operationType = "ADD")
    public Result<Long> create(@RequestBody SelfConsignmentSettlementDTO dto) {
        return consignmentSettlementService.create(dto);
    }

    @PostMapping("/{id}/confirm")
    @PreAuthorize("hasAuthority('self:settlement:confirm')")
    @Log(module = "代销月结", function = "确认结算", description = "确认代销月结算单",
            businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Void> confirm(@PathVariable Long id) {
        return consignmentSettlementService.confirm(id);
    }

    @GetMapping("/page")
    @PreAuthorize("hasAuthority('self:settlement:list')")
    public Result<PageResult<SelfConsignmentSettlementVO>> page(SelfConsignmentSettlementQueryDTO dto) {
        return consignmentSettlementService.page(dto);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('self:settlement:list')")
    public Result<SelfConsignmentSettlementVO> detail(@PathVariable Long id) {
        return consignmentSettlementService.detail(id);
    }
}
