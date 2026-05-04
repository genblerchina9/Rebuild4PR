package com.mallmanagesystem.self.controller;

import com.mallmanagesystem.annotation.Log;
import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.self.dto.SelfSalesOrderDTO;
import com.mallmanagesystem.self.dto.SelfSalesOrderQueryDTO;
import com.mallmanagesystem.self.dto.SelfSalesReturnDTO;
import com.mallmanagesystem.self.service.ISelfSalesService;
import com.mallmanagesystem.self.vo.SelfSalesOrderVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

/**
 * 自营销售控制器
 */
@Slf4j
@RestController
@RequestMapping("/self/sales")
@RequiredArgsConstructor
public class SelfSalesController {

    private final ISelfSalesService salesService;

    /**
     * 创建自营销售单
     */
    @PostMapping("/create")
    @PreAuthorize("hasAuthority('self:sales:create')")
    @Log(module = "自营销售", function = "创建销售单", description = "创建自营销售单",
            businessType = Log.BusinessType.INSERT, operationType = "ADD")
    public Result<Long> create(@RequestBody SelfSalesOrderDTO dto) {
        log.info("Creating self-operated sales order");
        return salesService.create(dto);
    }

    /**
     * 修改自营销售单
     */
    @PutMapping("/update")
    @PreAuthorize("hasAuthority('self:sales:edit')")
    @Log(module = "自营销售", function = "修改销售单", description = "修改自营销售单",
            businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Void> update(@RequestBody SelfSalesOrderDTO dto) {
        log.info("Updating self-operated sales order: id={}", dto.getId());
        return salesService.update(dto);
    }

    /**
     * 删除自营销售单
     */
    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('self:sales:delete')")
    @Log(module = "自营销售", function = "删除销售单", description = "删除自营销售单",
            businessType = Log.BusinessType.DELETE, operationType = "DELETE")
    public Result<Void> delete(@PathVariable Long id) {
        log.info("Deleting self-operated sales order: id={}", id);
        return salesService.delete(id);
    }

    /**
     * 确认销售单（出库）
     */
    @PostMapping("/{id}/confirm")
    @PreAuthorize("hasAuthority('self:sales:confirm')")
    @Log(module = "自营销售", function = "确认销售单", description = "确认自营销售单并出库",
            businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Void> confirm(@PathVariable Long id) {
        log.info("Confirming self-operated sales order: id={}", id);
        return salesService.confirm(id);
    }

    /**
     * 取消销售单
     */
    @PostMapping("/{id}/cancel")
    @PreAuthorize("hasAuthority('self:sales:cancel')")
    @Log(module = "自营销售", function = "取消销售单", description = "取消自营销售单",
            businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Void> cancel(@PathVariable Long id) {
        log.info("Cancelling self-operated sales order: id={}", id);
        return salesService.cancel(id);
    }

    /**
     * 查询销售单详情
     */
    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('self:sales:list')")
    public Result<SelfSalesOrderVO> detail(@PathVariable Long id) {
        log.info("Fetching self-operated sales order detail: id={}", id);
        return salesService.detail(id);
    }

    /**
     * 分页查询销售单
     */
    @GetMapping("/page")
    @PreAuthorize("hasAuthority('self:sales:list')")
    public Result<PageResult<SelfSalesOrderVO>> page(SelfSalesOrderQueryDTO dto) {
        log.info("Querying self-operated sales orders");
        return salesService.page(dto);
    }

    /**
     * 创建销售退货单
     */
    @PostMapping("/return")
    @PreAuthorize("hasAuthority('self:sales:create')")
    @Log(module = "自营销售", function = "销售退货", description = "创建自营销售退货",
            businessType = Log.BusinessType.INSERT, operationType = "ADD")
    public Result<Long> createReturn(@RequestBody SelfSalesReturnDTO dto) {
        log.info("Creating sales return: originalRecordId={}", dto.getOriginalRecordId());
        return salesService.createReturn(dto);
    }
}
