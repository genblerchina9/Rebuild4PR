package com.mallmanagesystem.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.entity.BillInvoiceRecord;

import java.util.Map;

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
     * 查询开票状态（包含商户开票信息）
     *
     * @param recordId 发票记录ID
     * @return 开票状态和商户开票信息
     */
    Result<Map<String, Object>> queryInvoiceStatus(Long recordId);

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

    /**
     * 获取发票记录汇总数据
     *
     * @return 汇总数据（本月开票金额、总数量、专票数量、普票数量）
     */
    Result<Map<String, Object>> getRecordSummary();

    /**
     * 获取发票记录详情（只查本地数据库，不调用开票平台）
     *
     * @param id 发票记录ID
     * @return 详情数据
     */
    Result<Map<String, Object>> getRecordDetail(Long id);

    /**
     * 获取发票管理汇总数据（合并待开票、开票中、已完成、本月金额、专票数、普票数）
     *
     * @return 汇总数据
     */
    Result<Map<String, Object>> getAllSummary();

    /**
     * 获取发票管理列表（合并待开票申请和已开票记录）
     *
     * @param page         页码
     * @param size         每页大小
     * @param status       状态筛选
     * @param merchantName 商户名称
     * @param invoiceNo    发票号码
     * @param invoiceType  发票类型
     * @param startDate    开始日期 (格式: yyyy-MM-dd)
     * @param endDate      结束日期 (格式: yyyy-MM-dd)
     * @return 合并列表
     */
    Result<Page<Map<String, Object>>> getAllList(Integer page, Integer size, String status,
                                                   String merchantName, String invoiceNo, String invoiceType,
                                                   String startDate, String endDate);

}
