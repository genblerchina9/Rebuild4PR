package com.mallmanagesystem.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.entity.BillInvoiceRequest;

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
     * @param billIds     账单ID列表
     * @param deliverType 交付方式
     * @param remark      备注
     * @return 申请结果
     */
    Result<BillInvoiceRequest> createRequest(java.util.List<Long> billIds, String deliverType, String remark);

    /**
     * 获取我的申请列表
     *
     * @param merchantId 商户ID
     * @param status     状态筛选
     * @param page       页码
     * @param size       每页大小
     * @return 申请列表
     */
    Result<Page<BillInvoiceRequest>> getMyRequests(Long merchantId, String status, Integer page, Integer size);

    /**
     * 获取待开票申请列表（财务）
     *
     * @param page 页码
     * @param size 每页大小
     * @return 申请列表
     */
    Result<Page<BillInvoiceRequest>> getPendingRequests(Integer page, Integer size);

    /**
     * 获取申请详情
     *
     * @param requestId 申请ID
     * @return 申请详情
     */
    Result<BillInvoiceRequest> getRequestDetail(Long requestId);
}
