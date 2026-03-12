package com.mallmanagesystem.controller;

import com.mallmanagesystem.annotation.Log;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.service.IBillConfirmService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import java.util.List;
import java.util.Map;

/**
 * 账单确认控制器
 *
 * @author system
 * @version 1.0.0
 * @since 2026-03-12
 */
@RestController
@RequestMapping("/bill/confirm")
public class BillConfirmController {

    @Resource
    private IBillConfirmService billConfirmService;

    /**
     * 商户确认账单
     */
    @PostMapping
    @PreAuthorize("hasAuthority('bill:confirm:confirm')")
    @Log(module = "账单管理", function = "商户确认账单", description = "商户确认账单",
            businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Map<String, Object>> confirmBills(@RequestBody Map<String, List<Long>> params) {
        List<Long> billIds = params.get("billIds");
        return billConfirmService.confirmBills(billIds);
    }
}
