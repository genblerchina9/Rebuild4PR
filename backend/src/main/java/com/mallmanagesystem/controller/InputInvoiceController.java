package com.mallmanagesystem.controller;

import com.mallmanagesystem.annotation.Log;
import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.dto.InputInvoiceCreateDTO;
import com.mallmanagesystem.dto.InputInvoiceDiscrepancyDTO;
import com.mallmanagesystem.dto.InputInvoiceQueryDTO;
import com.mallmanagesystem.service.IInputInvoiceService;
import com.mallmanagesystem.vo.InputInvoiceVO;
import com.mallmanagesystem.vo.InvoiceVerifyResultVO;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/joint/input-invoice")
@RequiredArgsConstructor
public class InputInvoiceController {

    private final IInputInvoiceService inputInvoiceService;

    @PostMapping("/create")
    @PreAuthorize("hasAuthority('joint:invoice:verify:create')")
    @Log(module = "进项发票核验", function = "发票录入", description = "录入进项发票",
         businessType = Log.BusinessType.INSERT, operationType = "ADD")
    public Result<Long> create(@RequestBody InputInvoiceCreateDTO dto) {
        return inputInvoiceService.create(dto);
    }

    @GetMapping("/page")
    @PreAuthorize("hasAuthority('joint:invoice:verify:list')")
    public Result<PageResult<InputInvoiceVO>> page(InputInvoiceQueryDTO dto) {
        return inputInvoiceService.page(dto);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('joint:invoice:verify:list')")
    public Result<InputInvoiceVO> detail(@PathVariable Long id) {
        return inputInvoiceService.detail(id);
    }

    @PostMapping("/{id}/verify")
    @PreAuthorize("hasAuthority('joint:invoice:verify:check')")
    @Log(module = "进项发票核验", function = "发票核验", description = "核验进项发票",
         businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<InvoiceVerifyResultVO> verify(@PathVariable Long id) {
        return inputInvoiceService.verify(id);
    }

    @PostMapping("/{id}/discrepancy")
    @PreAuthorize("hasAuthority('joint:invoice:verify:discrepancy')")
    @Log(module = "进项发票核验", function = "差异处理", description = "处理发票差异",
         businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Void> handleDiscrepancy(@PathVariable Long id,
                                          @RequestBody InputInvoiceDiscrepancyDTO dto) {
        return inputInvoiceService.handleDiscrepancy(id, dto);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('joint:invoice:verify:create')")
    @Log(module = "进项发票核验", function = "删除发票", description = "删除进项发票",
         businessType = Log.BusinessType.DELETE, operationType = "DELETE")
    public Result<Void> delete(@PathVariable Long id) {
        return inputInvoiceService.delete(id);
    }

    @GetMapping("/available-bills")
    @PreAuthorize("hasAuthority('joint:invoice:verify:check')")
    public Result<List<InputInvoiceVO>> getAvailableBills(@RequestParam Long partnerId) {
        return inputInvoiceService.getAvailableBills(partnerId);
    }
}