package com.mallmanagesystem.controller;

import com.mallmanagesystem.annotation.Log;
import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.dto.AssetMergeOrderDTO;
import com.mallmanagesystem.entity.AssetMergeOrder;
import com.mallmanagesystem.service.IAssetMergeOrderService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@Slf4j
@RestController
@RequestMapping("/asset/merge-order")
@RequiredArgsConstructor
@Validated
public class AssetMergeOrderController {

    private final IAssetMergeOrderService mergeOrderService;

    @PostMapping("/create")
    @PreAuthorize("hasAuthority('asset:merge:add')")
    @Log(module = "资产合并", function = "创建合并单", description = "创建资产合并单",
         businessType = Log.BusinessType.INSERT, operationType = "ADD")
    public Result<AssetMergeOrder> create(@Validated @RequestBody AssetMergeOrderDTO dto) {
        return Result.success(mergeOrderService.createOrder(dto));
    }

    @PutMapping("/update")
    @PreAuthorize("hasAuthority('asset:merge:edit')")
    @Log(module = "资产合并", function = "修改合并单", description = "修改资产合并单",
         businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<AssetMergeOrder> update(@Validated @RequestBody AssetMergeOrderDTO dto) {
        return Result.success(mergeOrderService.updateOrder(dto));
    }

    @PostMapping("/{id}/submit")
    @PreAuthorize("hasAuthority('asset:merge:edit')")
    @Log(module = "资产合并", function = "提交审核", description = "提交合并单审核",
         businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Void> submit(@PathVariable Long id) {
        mergeOrderService.submitOrder(id);
        return Result.success();
    }

    @PostMapping("/{id}/approve")
    @PreAuthorize("hasAuthority('asset:merge:approve')")
    @Log(module = "资产合并", function = "审核通过", description = "审核通过资产合并单",
         businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Void> approve(@PathVariable Long id, @RequestParam(required = false) String comment) {
        mergeOrderService.approveOrder(id, comment);
        return Result.success();
    }

    @PostMapping("/{id}/reject")
    @PreAuthorize("hasAuthority('asset:merge:approve')")
    @Log(module = "资产合并", function = "审核驳回", description = "驳回资产合并单",
         businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Void> reject(@PathVariable Long id, @RequestParam(required = false) String comment) {
        mergeOrderService.rejectOrder(id, comment);
        return Result.success();
    }

    @PostMapping("/{id}/cancel")
    @PreAuthorize("hasAuthority('asset:merge:edit')")
    @Log(module = "资产合并", function = "取消合并单", description = "取消资产合并单",
         businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Void> cancel(@PathVariable Long id) {
        mergeOrderService.cancelOrder(id);
        return Result.success();
    }

    @GetMapping("/page")
    @PreAuthorize("hasAuthority('asset:merge:add')")
    public Result<PageResult<AssetMergeOrder>> page(
            @RequestParam(required = false) Long floorId,
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "20") int pageSize) {
        return Result.success(mergeOrderService.pageOrders(floorId, status, pageNum, pageSize));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('asset:merge:add')")
    public Result<AssetMergeOrder> detail(@PathVariable Long id) {
        return Result.success(mergeOrderService.getDetail(id));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('asset:merge:delete')")
    @Log(module = "资产合并", function = "删除合并单", description = "删除资产合并单",
         businessType = Log.BusinessType.DELETE, operationType = "DELETE")
    public Result<Void> delete(@PathVariable Long id) {
        mergeOrderService.deleteOrder(id);
        return Result.success();
    }
}
