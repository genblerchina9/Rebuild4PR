package com.mallmanagesystem.self.controller;

import com.mallmanagesystem.annotation.Log;
import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.self.service.ISelfReversalService;
import com.mallmanagesystem.self.vo.SelfInboundVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

/**
 * 采购入库冲红管理 Controller
 *
 * @author system
 * @since 2026-05-13
 */
@Slf4j
@RestController
@RequestMapping("/self/reversal")
@RequiredArgsConstructor
public class SelfReversalController {

    private final ISelfReversalService reversalService;

    /**
     * 分页查询可冲红的入库单
     */
    @GetMapping("/pageable")
    @PreAuthorize("hasAuthority('self:reversal:list')")
    public Result<PageResult<SelfInboundVO>> pageable(
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "20") Integer pageSize,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Long supplierId,
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate) {
        Map<String, Object> params = new HashMap<>();
        params.put("pageNum", pageNum);
        params.put("pageSize", pageSize);
        params.put("keyword", keyword);
        params.put("supplierId", supplierId);
        params.put("startDate", startDate);
        params.put("endDate", endDate);
        return reversalService.pageReversible(params);
    }

    /**
     * 分页查询冲红单列表
     */
    @GetMapping("/reversals")
    @PreAuthorize("hasAuthority('self:reversal:list')")
    public Result<PageResult<SelfInboundVO>> reversals(
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "20") Integer pageSize,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String status) {
        Map<String, Object> params = new HashMap<>();
        params.put("pageNum", pageNum);
        params.put("pageSize", pageSize);
        params.put("keyword", keyword);
        params.put("status", status);
        return reversalService.pageReversals(params);
    }

    /**
     * 获取原始入库单详情（含批次校验信息）
     */
    @GetMapping("/{id}/detail")
    @PreAuthorize("hasAuthority('self:reversal:list')")
    public Result<SelfInboundVO> detail(@PathVariable Long id) {
        return reversalService.getOriginalDetail(id);
    }

    /**
     * 创建冲红单
     */
    @PostMapping("/create")
    @PreAuthorize("hasAuthority('self:reversal:create')")
    @Log(module = "采购冲红", function = "创建冲红", description = "创建采购入库冲红单",
            businessType = Log.BusinessType.INSERT, operationType = "ADD")
    public Result<Long> create(@RequestParam Long originalInboundId,
                               @RequestParam(required = false) String reason) {
        return reversalService.createReversal(originalInboundId, reason);
    }

    /**
     * 确认冲红（执行库存扣减、批次取消）
     */
    @PostMapping("/{id}/confirm")
    @PreAuthorize("hasAuthority('self:reversal:confirm')")
    @Log(module = "采购冲红", function = "确认冲红", description = "确认执行采购入库冲红",
            businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Void> confirm(@PathVariable Long id) {
        return reversalService.confirmReversal(id);
    }

    /**
     * 取消冲红单
     */
    @PostMapping("/{id}/cancel")
    @PreAuthorize("hasAuthority('self:reversal:create')")
    @Log(module = "采购冲红", function = "取消冲红", description = "取消采购入库冲红单",
            businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Void> cancel(@PathVariable Long id) {
        return reversalService.cancelReversal(id);
    }
}
