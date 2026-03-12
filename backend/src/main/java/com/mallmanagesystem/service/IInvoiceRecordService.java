package com.mallmanagesystem.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.entity.BillInvoiceRecord;

/**
 * 发票记录服务
 *
 * @author system
 * @version 1.0.0
 * @since 2026-03-12
 */
public interface IInvoiceRecordService {

    /**
     * 执行开票
     *
     * @param requestId   申请ID
     * @param invoiceType 发票类型
     * @param remark      备注
     * @return 开票结果
     */
    Result<BillInvoiceRecord> issueInvoice(Long requestId, String invoiceType, String remark);

    /**
     * 查询开票状态
     *
     * @param recordId 发票记录ID
     * @return 开票状态
     */
    Result<BillInvoiceRecord> queryInvoiceStatus(Long recordId);

    /**
     * 发票红冲
     *
     * @param recordId 发票记录ID
     * @param reason   红冲原因
     * @return 红冲结果
     */
    Result<Void> redFlushInvoice(Long recordId, String reason);

    /**
     * 补交付
     *
     * @param recordId    发票记录ID
     * @param deliverType 交付方式
     * @param buyerEmail  邮箱（可选）
     * @return 补交付结果
     */
    Result<Void> deliverInvoice(Long recordId, String deliverType, String buyerEmail);

    /**
     * 获取发票记录列表
     *
     * @param page 页码
     * @param size 每页大小
     * @return 发票记录列表
     */
    Result<Page<BillInvoiceRecord>> getInvoiceRecords(Integer page, Integer size);
}
