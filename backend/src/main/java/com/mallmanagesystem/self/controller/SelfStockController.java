package com.mallmanagesystem.self.controller;

import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.self.dto.SelfStockBatchQueryDTO;
import com.mallmanagesystem.self.dto.SelfStockRealtimeQueryDTO;
import com.mallmanagesystem.self.service.ISelfStockService;
import com.mallmanagesystem.self.vo.SelfStockBatchVO;
import com.mallmanagesystem.self.vo.SelfStockNegativeVO;
import com.mallmanagesystem.self.vo.SelfStockRealtimeVO;
import com.mallmanagesystem.self.vo.ReturnBatchVO;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 自营库存查询 Controller
 *
 * @author system
 * @since 2026-05-04
 */
@RestController
@RequestMapping("/self/stock")
@RequiredArgsConstructor
public class SelfStockController {

    private final ISelfStockService stockService;

    @GetMapping("/realtime/page")
    @PreAuthorize("hasAuthority('self:stock:realtime')")
    public Result<PageResult<SelfStockRealtimeVO>> realtimePage(SelfStockRealtimeQueryDTO dto) {
        return stockService.queryStockPage(dto);
    }

    @GetMapping("/batch/page")
    @PreAuthorize("hasAuthority('self:stock:batch')")
    public Result<PageResult<SelfStockBatchVO>> batchPage(SelfStockBatchQueryDTO dto) {
        return stockService.queryBatchPage(dto);
    }

    @GetMapping("/negative")
    @PreAuthorize("hasAuthority('self:stock:negative')")
    public Result<List<SelfStockNegativeVO>> negativeStock(@RequestParam(required = false) Long orgId) {
        return stockService.queryNegativeStock(orgId);
    }

    @GetMapping("/realtime/{warehouseId}/{skuId}")
    @PreAuthorize("hasAuthority('self:stock:realtime')")
    public Result<SelfStockRealtimeVO> stockDetail(@PathVariable Long warehouseId, @PathVariable Long skuId) {
        return stockService.queryStockDetail(warehouseId, skuId);
    }

    /**
     * 根据合同+SKU查询可用于退货的批次列表
     *
     * @param contractId 合同ID
     * @param skuIds     SKU ID列表，逗号分隔（可选）
     * @return 可用批次列表
     */
    @GetMapping("/available-for-return")
    @PreAuthorize("hasAuthority('self:purchase:return:add')")
    public Result<List<ReturnBatchVO>> getAvailableBatchesForReturn(
            @RequestParam Long contractId,
            @RequestParam(required = false) String skuIds) {
        List<Long> skuIdList = null;
        if (skuIds != null && !skuIds.trim().isEmpty()) {
            skuIdList = Arrays.stream(skuIds.split(","))
                    .map(String::trim)
                    .filter(s -> !s.isEmpty())
                    .map(Long::parseLong)
                    .collect(Collectors.toList());
            if (skuIdList.isEmpty()) {
                skuIdList = null;
            }
        }
        return Result.success(stockService.getAvailableBatchesForReturn(contractId, skuIdList));
    }
}
