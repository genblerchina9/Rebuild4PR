package com.mallmanagesystem.self.controller;

import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.self.dto.SelfStockBatchQueryDTO;
import com.mallmanagesystem.self.dto.SelfStockRealtimeQueryDTO;
import com.mallmanagesystem.self.service.ISelfStockService;
import com.mallmanagesystem.self.vo.SelfStockBatchVO;
import com.mallmanagesystem.self.vo.SelfStockNegativeVO;
import com.mallmanagesystem.self.vo.SelfStockRealtimeVO;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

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
}
