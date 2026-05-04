package com.mallmanagesystem.self.controller;

import com.mallmanagesystem.annotation.Log;
import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.self.dto.SelfPurchaseOrderDTO;
import com.mallmanagesystem.self.dto.SelfPurchaseOrderQueryDTO;
import com.mallmanagesystem.self.service.ISelfPurchaseOrderService;
import com.mallmanagesystem.self.vo.SelfPurchaseOrderVO;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;

/**
 * 自营采购订单管理 Controller
 *
 * @author system
 * @since 2026-05-04
 */
@RestController
@RequestMapping("/self/purchase-order")
@RequiredArgsConstructor
public class SelfPurchaseOrderController {

    private final ISelfPurchaseOrderService purchaseOrderService;

    @PostMapping("/create")
    @PreAuthorize("hasAuthority('self:purchase:order:create')")
    @Log(module = "采购订单", function = "创建采购订单", description = "创建自营采购订单",
            businessType = Log.BusinessType.INSERT, operationType = "ADD")
    public Result<Long> create(@Valid @RequestBody SelfPurchaseOrderDTO dto) {
        return purchaseOrderService.create(dto);
    }

    @PutMapping("/update")
    @PreAuthorize("hasAuthority('self:purchase:order:edit')")
    @Log(module = "采购订单", function = "修改采购订单", description = "修改自营采购订单",
            businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Void> update(@Valid @RequestBody SelfPurchaseOrderDTO dto) {
        return purchaseOrderService.update(dto);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('self:purchase:order:delete')")
    @Log(module = "采购订单", function = "删除采购订单", description = "删除自营采购订单",
            businessType = Log.BusinessType.DELETE, operationType = "DELETE")
    public Result<Void> delete(@PathVariable Long id) {
        return purchaseOrderService.delete(id);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('self:purchase:order')")
    public Result<SelfPurchaseOrderVO> detail(@PathVariable Long id) {
        return purchaseOrderService.detail(id);
    }

    @GetMapping("/page")
    @PreAuthorize("hasAuthority('self:purchase:order')")
    public Result<PageResult<SelfPurchaseOrderVO>> page(SelfPurchaseOrderQueryDTO dto) {
        return purchaseOrderService.page(dto);
    }

    @PostMapping("/{id}/submit")
    @PreAuthorize("hasAuthority('self:purchase:order:edit')")
    @Log(module = "采购订单", function = "提交审批", description = "提交采购订单审批",
            businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Void> submit(@PathVariable Long id) {
        return purchaseOrderService.submit(id);
    }
}
