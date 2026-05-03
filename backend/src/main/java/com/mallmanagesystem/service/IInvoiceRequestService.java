package com.mallmanagesystem.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.entity.BillInvoiceRequest;

import java.util.Map;

/**
 * 开票申请服务
 *
 * @author system
 * @version 1.0.0
 * @since 2026-03-12
 */
public interface IInvoiceRequestService {

    /**
     * 创建开票申请
     *
     * @param billIds       账单ID列表
     * @param deliverType   交付方式（1=微信，2=邮件）
     * @param buyerEmail    收票邮箱（deliverType=2时使用，覆盖商户默认邮箱）
     * @param remark        备注
     * @param invoiceInfoId 开票信息ID（可选，从merchant_invoice_info获取）
     * @return 申请结果
     */
    Result<BillInvoiceRequest> createRequest(java.util.List<Long> billIds, String deliverType, String buyerEmail, String remark, Long invoiceInfoId, String invoiceType);

    /**
     * 获取我的申请列表
     *
     * @param merchantId 商户ID
     * @param status     状态筛选
     * @param page       页码
     * @param size       每页大小
     * @param startDate  开始日期
     * @param endDate    结束日期
     * @return 申请列表
     */
    Result<Page<BillInvoiceRequest>> getMyRequests(Long merchantId, String status, Integer page, Integer size, String startDate, String endDate);

    /**
     * 获取待开票申请列表（财务）
     *
     * @param page 页码
     * @param size 每页大小
     * @return 申请列表
     */
    Result<Page<BillInvoiceRequest>> getPendingRequests(Integer page, Integer size);

    /**
     * 获取申请详情（包含商户开票信息）
     *
     * @param requestId 申请ID
     * @return 申请详情和商户开票信息
     */
    Result<Map<String, Object>> getRequestDetail(Long requestId);

    /**
     * 获取开票处理汇总数据
     *
     * @return 汇总数据（pendingCount, pendingAmount, todayIssued）
     */
    Result<java.util.Map<String, Object>> getProcessSummary();

    /**
     * 获取开票申请统计（商户端）
     *
     * @param merchantId 商户ID（null时查全部）
     * @return 统计数据（pendingCount, processingCount, doneCount, monthlyAmount）
     */
    Result<Map<String, Object>> getRequestStatistics(Long merchantId);
}
