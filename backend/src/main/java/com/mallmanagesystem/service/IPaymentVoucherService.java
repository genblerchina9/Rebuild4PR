package com.mallmanagesystem.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.mallmanagesystem.dto.PaymentVoucherSubmitDTO;
import com.mallmanagesystem.entity.PaymentVoucher;

import java.util.List;

/**
 * 付款凭证Service接口
 *
 * @author system
 * @version 1.0.0
 * @since 2026-03-16
 */
public interface IPaymentVoucherService extends IService<PaymentVoucher> {

    /**
     * 商户提交付款凭证
     *
     * @param dto 提交DTO
     * @return 凭证实体
     */
    PaymentVoucher submitVoucher(PaymentVoucherSubmitDTO dto);

    /**
     * 标记凭证为已处理（登记收款时调用）
     *
     * @param voucherId     凭证ID
     * @param processRemark 处理意见
     * @return 是否成功
     */
    boolean markAsProcessed(Long voucherId, String processRemark);

    /**
     * 驳回凭证
     *
     * @param voucherId     凭证ID
     * @param processRemark 驳回原因
     * @return 是否成功
     */
    boolean rejectVoucher(Long voucherId, String processRemark);

    /**
     * 根据账单ID查询凭证列表
     *
     * @param planId 账单ID
     * @return 凭证列表
     */
    List<PaymentVoucher> getVouchersByPlanId(Long planId);

    /**
     * 分页查询待处理凭证
     *
     * @param page         分页参数
     * @param merchantName 商户名称
     * @param billNo       账单编号
     * @return 分页结果
     */
    Page<PaymentVoucher> getPendingVoucherPage(Page<PaymentVoucher> page, String merchantName, String billNo);
}
