package com.mallmanagesystem.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.mallmanagesystem.annotation.Log;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.entity.BillInvoiceRecord;
import com.mallmanagesystem.entity.BillInvoiceRequest;
import com.mallmanagesystem.entity.MerchantContract;
import com.mallmanagesystem.entity.MerchantInfo;
import com.mallmanagesystem.mapper.MerchantContractMapper;
import com.mallmanagesystem.mapper.MerchantInfoMapper;
import com.mallmanagesystem.service.IInvoiceRequestService;
import com.mallmanagesystem.service.IInvoiceRecordService;
import com.mallmanagesystem.util.SecurityUtils;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import java.util.HashMap;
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

    @Resource
    private MerchantContractMapper merchantContractMapper;

    @Resource
    private MerchantInfoMapper merchantInfoMapper;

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
        String buyerEmail = (String) params.get("buyerEmail");
        String remark = (String) params.get("remark");
        String invoiceType = (String) params.get("invoiceType");
        Long invoiceInfoId = params.get("invoiceInfoId") != null ? Long.valueOf(params.get("invoiceInfoId").toString()) : null;
        return invoiceRequestService.createRequest(billIds, deliverType, buyerEmail, remark, invoiceInfoId, invoiceType);
    }

    /**
     * 我的申请列表（按商户ID查询，managerId=0时查全部）
     */
    @GetMapping("/request/my")
    public Result<Page<BillInvoiceRequest>> getMyRequests(
            @RequestParam(defaultValue = "ALL") String status,
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer size,
            @RequestParam(required = false) Long merchantId,
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate) {
        return invoiceRequestService.getMyRequests(merchantId, status, page, size, startDate, endDate);
    }

    /**
     * 开票申请统计（待开票、开票中、已完成数量及本月金额）
     */
    @GetMapping("/request/statistics")
    public Result<Map<String, Object>> getRequestStatistics(
            @RequestParam(required = false) Long merchantId) {
        return invoiceRequestService.getRequestStatistics(merchantId);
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
     * 开票处理汇总数据（待开票数量、待开票金额、今日已开票）
     */
    @GetMapping("/process/summary")
    @PreAuthorize("hasAuthority('invoice:manage')")
    public Result<Map<String, Object>> getProcessSummary() {
        return invoiceRequestService.getProcessSummary();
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

    /**
     * 发票记录汇总数据（本月开票金额、总数量、专票数量、普票数量）
     */
    @GetMapping("/record/summary")
    @PreAuthorize("hasAuthority('invoice:manage')")
    public Result<Map<String, Object>> getRecordSummary() {
        return invoiceRecordService.getRecordSummary();
    }

    /**
     * 发票记录详情（只查本地数据库，不刷新状态）
     */
    @GetMapping("/record/{id}")
    @PreAuthorize("hasAuthority('invoice:manage')")
    public Result<Map<String, Object>> getRecordDetail(@PathVariable Long id) {
        return invoiceRecordService.getRecordDetail(id);
    }

    /**
     * 刷新发票状态（从开票平台同步最新状态）
     */
    @PostMapping("/record/{id}/refresh")
    @PreAuthorize("hasAuthority('invoice:manage')")
    public Result<Map<String, Object>> refreshInvoiceStatus(@PathVariable Long id) {
        return invoiceRecordService.queryInvoiceStatus(id);
    }

    /**
     * 获取商户发票信息（按合同ID）
     * 用于开票申请页面自动填充抬头信息
     */
    @GetMapping("/merchant-info")
    public Result<Map<String, Object>> getMerchantInvoiceInfo(@RequestParam Long contractId) {
        MerchantContract contract = merchantContractMapper.selectById(contractId);
        if (contract == null || contract.getMerchantId() == null) {
            return Result.error("合同不存在");
        }
        MerchantInfo merchant = merchantInfoMapper.selectById(contract.getMerchantId());
        if (merchant == null) {
            return Result.error("商户不存在");
        }
        Map<String, Object> info = new HashMap<String, Object>();
        // titleType: 1=单位/企业，2=个人；未配置时默认单位
        Integer titleType = merchant.getInvoiceTitleType();
        info.put("titleType", titleType != null ? titleType : 1);
        // 发票抬头未配置时用商户名
        String titleName = (merchant.getInvoiceTitleName() != null && !merchant.getInvoiceTitleName().isEmpty())
                ? merchant.getInvoiceTitleName() : merchant.getMerchantName();
        info.put("buyerName", titleName);
        info.put("buyerTaxNo", merchant.getInvoiceTaxNo());
        info.put("buyerPhone", merchant.getInvoicePhone());
        info.put("buyerEmail", merchant.getInvoiceEmail());
        return Result.success(info);
    }

    // ========== 合并发票管理接口（单表格模式） ==========

    /**
     * 获取发票管理汇总数据
     * 合并待开票、开票中、已完成、本月金额、专票数、普票数
     */
    @GetMapping("/all/summary")
    @PreAuthorize("hasAuthority('invoice:manage')")
    public Result<Map<String, Object>> getAllSummary() {
        return invoiceRecordService.getAllSummary();
    }

    /**
     * 获取发票管理列表（合并待开票申请和已开票记录）
     * 支持按状态、商户名称、发票号、发票类型、日期段筛选
     */
    @GetMapping("/all/list")
    @PreAuthorize("hasAuthority('invoice:manage')")
    public Result<Page<Map<String, Object>>> getAllList(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer size,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String merchantName,
            @RequestParam(required = false) String invoiceNo,
            @RequestParam(required = false) String invoiceType,
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate) {
        return invoiceRecordService.getAllList(page, size, status, merchantName, invoiceNo, invoiceType, startDate, endDate);
    }
}
