package com.mallmanagesystem.self.controller;

import com.mallmanagesystem.annotation.Log;
import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.self.dto.SelfPurchaseReturnDTO;
import com.mallmanagesystem.self.dto.SelfPurchaseReturnQueryDTO;
import com.mallmanagesystem.self.service.ISelfPurchaseReturnService;
import com.mallmanagesystem.self.vo.SelfPurchaseReturnVO;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;

/**
 * 自营采购退货管理 Controller
 *
 * @author system
 * @since 2026-05-04
 */
@RestController
@RequestMapping("/self/purchase-return")
@RequiredArgsConstructor
public class SelfPurchaseReturnController {

    private final ISelfPurchaseReturnService returnService;

    @PostMapping("/create")
    @PreAuthorize("hasAuthority('self:purchase:return:create')")
    @Log(module = "采购退货", function = "创建退货单", description = "创建自营采购退货单",
            businessType = Log.BusinessType.INSERT, operationType = "ADD")
    public Result<Long> create(@Valid @RequestBody SelfPurchaseReturnDTO dto) {
        return returnService.create(dto);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('self:purchase:return')")
    public Result<SelfPurchaseReturnVO> detail(@PathVariable Long id) {
        return returnService.detail(id);
    }

    @GetMapping("/page")
    @PreAuthorize("hasAuthority('self:purchase:return')")
    public Result<PageResult<SelfPurchaseReturnVO>> page(SelfPurchaseReturnQueryDTO dto) {
        return returnService.page(dto);
    }

    @PostMapping("/{id}/confirm")
    @PreAuthorize("hasAuthority('self:purchase:return:create')")
    @Log(module = "采购退货", function = "确认退货", description = "确认自营采购退货",
            businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Void> confirm(@PathVariable Long id) {
        return returnService.confirm(id);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('self:purchase:return:delete')")
    @Log(module = "采购退货", function = "删除退货单", description = "删除自营采购退货单",
            businessType = Log.BusinessType.DELETE, operationType = "DELETE")
    public Result<Void> delete(@PathVariable Long id) {
        return returnService.delete(id);
    }
}
