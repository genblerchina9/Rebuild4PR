package com.mallmanagesystem.self.controller;

import com.mallmanagesystem.annotation.Log;
import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.self.dto.SelfInputInvoiceDTO;
import com.mallmanagesystem.self.dto.SelfInputInvoiceQueryDTO;
import com.mallmanagesystem.self.service.ISelfInputInvoiceService;
import com.mallmanagesystem.self.vo.SelfInputInvoiceVO;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/self/input-invoice")
@RequiredArgsConstructor
public class SelfInputInvoiceController {

    private final ISelfInputInvoiceService selfInputInvoiceService;

    @PostMapping("/create")
    @PreAuthorize("hasAuthority('self:invoice:create')")
    @Log(module = "自营进项发票", function = "创建发票", description = "创建自营进项发票",
            businessType = Log.BusinessType.INSERT, operationType = "ADD")
    public Result<Long> create(@RequestBody SelfInputInvoiceDTO dto) {
        return selfInputInvoiceService.create(dto);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('self:invoice:list')")
    public Result<SelfInputInvoiceVO> detail(@PathVariable Long id) {
        return selfInputInvoiceService.detail(id);
    }

    @GetMapping("/page")
    @PreAuthorize("hasAuthority('self:invoice:list')")
    public Result<PageResult<SelfInputInvoiceVO>> page(SelfInputInvoiceQueryDTO dto) {
        return selfInputInvoiceService.page(dto);
    }

    @PostMapping("/{id}/verify")
    @PreAuthorize("hasAuthority('self:invoice:verify')")
    @Log(module = "自营进项发票", function = "核验发票", description = "核验自营进项发票",
            businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<SelfInputInvoiceVO> verify(@PathVariable Long id) {
        return selfInputInvoiceService.verify(id);
    }

    @PostMapping("/{id}/cancel")
    @PreAuthorize("hasAuthority('self:invoice:cancel')")
    @Log(module = "自营进项发票", function = "作废发票", description = "作废自营进项发票",
            businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Void> cancel(@PathVariable Long id) {
        return selfInputInvoiceService.cancel(id);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('self:invoice:delete')")
    @Log(module = "自营进项发票", function = "删除发票", description = "删除自营进项发票",
            businessType = Log.BusinessType.DELETE, operationType = "DELETE")
    public Result<Void> delete(@PathVariable Long id) {
        return selfInputInvoiceService.delete(id);
    }
}
