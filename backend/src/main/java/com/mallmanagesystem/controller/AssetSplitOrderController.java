package com.mallmanagesystem.controller;

import com.mallmanagesystem.annotation.Log;
import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.dto.AssetSplitOrderDTO;
import com.mallmanagesystem.entity.AssetSplitOrder;
import com.mallmanagesystem.service.IAssetSplitOrderService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@Slf4j
@RestController
@RequestMapping("/asset/split-order")
@RequiredArgsConstructor
@Validated
public class AssetSplitOrderController {

    private final IAssetSplitOrderService splitOrderService;

    @PostMapping("/create")
    @PreAuthorize("hasAuthority('asset:split:add')")
    @Log(module = "资产拆分", function = "创建拆分单", description = "创建资产拆分单",
         businessType = Log.BusinessType.INSERT, operationType = "ADD")
    public Result<AssetSplitOrder> create(@Validated @RequestBody AssetSplitOrderDTO dto) {
        return Result.success(splitOrderService.createOrder(dto));
    }

    @PutMapping("/update")
    @PreAuthorize("hasAuthority('asset:split:edit')")
    @Log(module = "资产拆分", function = "修改拆分单", description = "修改资产拆分单",
         businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<AssetSplitOrder> update(@Validated @RequestBody AssetSplitOrderDTO dto) {
        return Result.success(splitOrderService.updateOrder(dto));
    }

    @PostMapping("/{id}/submit")
    @PreAuthorize("hasAuthority('asset:split:edit')")
    @Log(module = "资产拆分", function = "提交审核", description = "提交拆分单审核",
         businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Void> submit(@PathVariable Long id) {
        splitOrderService.submitOrder(id);
        return Result.success();
    }

    @PostMapping("/{id}/approve")
    @PreAuthorize("hasAuthority('asset:split:approve')")
    @Log(module = "资产拆分", function = "审核通过", description = "审核通过资产拆分单",
         businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Void> approve(@PathVariable Long id, @RequestParam(required = false) String comment) {
        splitOrderService.approveOrder(id, comment);
        return Result.success();
    }

    @PostMapping("/{id}/reject")
    @PreAuthorize("hasAuthority('asset:split:approve')")
    @Log(module = "资产拆分", function = "审核驳回", description = "驳回资产拆分单",
         businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Void> reject(@PathVariable Long id, @RequestParam(required = false) String comment) {
        splitOrderService.rejectOrder(id, comment);
        return Result.success();
    }

    @PostMapping("/{id}/cancel")
    @PreAuthorize("hasAuthority('asset:split:edit')")
    @Log(module = "资产拆分", function = "取消拆分单", description = "取消资产拆分单",
         businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Void> cancel(@PathVariable Long id) {
        splitOrderService.cancelOrder(id);
        return Result.success();
    }

    @GetMapping("/page")
    @PreAuthorize("hasAuthority('asset:split:add')")
    public Result<PageResult<AssetSplitOrder>> page(
            @RequestParam(required = false) Long floorId,
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "20") int pageSize) {
        return Result.success(splitOrderService.pageOrders(floorId, status, pageNum, pageSize));
    }

    @GetMapping("/check-eligible")
    @PreAuthorize("hasAuthority('asset:split:add')")
    public Result<java.util.Map<String, Object>> checkEligible(
            @RequestParam String assetType,
            @RequestParam Long assetId) {
        return Result.success(splitOrderService.checkAssetEligible(assetType, assetId));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('asset:split:add')")
    public Result<AssetSplitOrder> detail(@PathVariable Long id) {
        return Result.success(splitOrderService.getDetail(id));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('asset:split:delete')")
    @Log(module = "资产拆分", function = "删除拆分单", description = "删除资产拆分单",
         businessType = Log.BusinessType.DELETE, operationType = "DELETE")
    public Result<Void> delete(@PathVariable Long id) {
        splitOrderService.deleteOrder(id);
        return Result.success();
    }
}
