package com.mallmanagesystem.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.mallmanagesystem.annotation.Log;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.entity.BillInvoiceRecord;
import com.mallmanagesystem.entity.BillInvoiceRequest;
import com.mallmanagesystem.service.IInvoiceRequestService;
import com.mallmanagesystem.service.IInvoiceRecordService;
import com.mallmanagesystem.util.SecurityUtils;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import java.util.List;
import java.util.Map;

/**
 * 开票控制器
 *
 * @author system
 * @version 1.0.0
 * @since 2026-03-12
 */
@RestController
@RequestMapping("/invoice")
public class InvoiceController {

    @Resource
    private IInvoiceRequestService invoiceRequestService;

    @Resource
    private IInvoiceRecordService invoiceRecordService;

    // ========== 开票申请接口 ==========

    /**
     * 创建开票申请（商户端）
     */
    @PostMapping("/request/create")
    @Log(module = "开票申请", function = "创建开票申请", description = "商户创建开票申请",
            businessType = Log.BusinessType.INSERT, operationType = "ADD")
    public Result<?> createRequest(@RequestBody Map<String, Object> params) {
        List<Long> billIds = (List<Long>) params.get("billIds");
        String deliverType = (String) params.get("deliverType");
        String remark = (String) params.get("remark");
        return invoiceRequestService.createRequest(billIds, deliverType, remark);
    }

    /**
     * 我的申请列表（商户端）
     */
    @GetMapping("/request/my")
    public Result<Page<BillInvoiceRequest>> getMyRequests(
            @RequestParam(defaultValue = "ALL") String status,
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer size) {
        Long merchantId = SecurityUtils.getCurrentUserId();
        return invoiceRequestService.getMyRequests(merchantId, status, page, size);
    }

    /**
     * 待开票申请列表（财务）
     */
    @GetMapping("/request/pending")
    @PreAuthorize("hasAuthority('invoice:manage')")
    public Result<Page<BillInvoiceRequest>> getPendingRequests(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer size) {
        return invoiceRequestService.getPendingRequests(page, size);
    }

    /**
     * 申请详情
     */
    @GetMapping("/request/{id}")
    public Result<?> getRequestDetail(@PathVariable Long id) {
        return invoiceRequestService.getRequestDetail(id);
    }

    // ========== 财务开票接口 ==========

    /**
     * 执行开票
     */
    @PostMapping("/issue")
    @PreAuthorize("hasAuthority('invoice:issue')")
    @Log(module = "发票管理", function = "开具发票", description = "财务开具数电票",
            businessType = Log.BusinessType.INSERT, operationType = "ADD")
    public Result<BillInvoiceRecord> issueInvoice(@RequestBody Map<String, Object> params) {
        Long requestId = Long.valueOf(params.get("requestId").toString());
        String invoiceType = (String) params.get("invoiceType");
        String remark = (String) params.get("remark");
        return invoiceRecordService.issueInvoice(requestId, invoiceType, remark);
    }

    /**
     * 查询开票状态
     */
    @GetMapping("/record/{id}/status")
    public Result<?> queryInvoiceStatus(@PathVariable Long id) {
        return invoiceRecordService.queryInvoiceStatus(id);
    }

    /**
     * 发票红冲
     */
    @PostMapping("/red-flush")
    @PreAuthorize("hasAuthority('invoice:redflush')")
    @Log(module = "发票管理", function = "发票红冲", description = "红冲发票",
            businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Void> redFlushInvoice(@RequestBody Map<String, Object> params) {
        Long recordId = Long.valueOf(params.get("recordId").toString());
        String reason = (String) params.get("reason");
        return invoiceRecordService.redFlushInvoice(recordId, reason);
    }

    /**
     * 补交付
     */
    @PostMapping("/deliver")
    @PreAuthorize("hasAuthority('invoice:manage')")
    public Result<Void> deliverInvoice(@RequestBody Map<String, Object> params) {
        Long recordId = Long.valueOf(params.get("recordId").toString());
        String deliverType = (String) params.get("deliverType");
        String buyerEmail = (String) params.get("buyerEmail");
        return invoiceRecordService.deliverInvoice(recordId, deliverType, buyerEmail);
    }

    /**
     * 发票记录列表
     */
    @GetMapping("/record/list")
    @PreAuthorize("hasAuthority('invoice:manage')")
    public Result<Page<BillInvoiceRecord>> getInvoiceRecords(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer size) {
        return invoiceRecordService.getInvoiceRecords(page, size);
    }
}
