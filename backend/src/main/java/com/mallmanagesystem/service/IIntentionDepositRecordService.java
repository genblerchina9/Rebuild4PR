package com.mallmanagesystem.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.entity.IntentionDepositRecord;

import java.math.BigDecimal;
import java.util.List;

/**
 * 意向金收款记录Service接口
 *
 * @author system
 * @version 1.0.0
 * @since 2026-02-23
 */
public interface IIntentionDepositRecordService extends IService<IntentionDepositRecord> {

    /**
     * 分页查询收款记录
     *
     * @param page        页码
     * @param size        每页大小
     * @param intentionId 意向ID
     * @param recordNo    收款单号
     * @param status      收款状态
     * @return 分页结果
     */
    PageResult<IntentionDepositRecord> getRecordPage(Integer page, Integer size, Long intentionId, String recordNo, String status);

    /**
     * 根据意向ID获取收款记录列表
     *
     * @param intentionId 意向ID
     * @return 收款记录列表
     */
    List<IntentionDepositRecord> getRecordsByIntentionId(Long intentionId);

    /**
     * 录入收款
     *
     * @param record 收款记录
     * @return 是否成功
     */
    boolean receivePayment(IntentionDepositRecord record);

    /**
     * 获取可抵扣意向金金额
     *
     * @param intentionId 意向ID
     * @return 可抵扣金额
     */
    BigDecimal getAvailableDeduct(Long intentionId);

    /**
     * 发起抵扣
     *
     * @param id              收款记录ID
     * @param deductAmount    抵扣金额
     * @param contractId      关联合同ID
     * @return 是否成功
     */
    boolean deductDeposit(Long id, BigDecimal deductAmount, Long contractId);

    /**
     * 申请退款
     *
     * @param id         收款记录ID
     * @param refundReason 退款原因
     * @return 是否成功
     */
    boolean applyRefund(Long id, String refundReason);

    /**
     * 批准退款
     *
     * @param id 收款记录ID
     * @return 是否成功
     */
    boolean approveRefund(Long id);

    /**
     * 完成退款
     *
     * @param id     收款记录ID
     * @param voucher 退款凭证
     * @return 是否成功
     */
    boolean completeRefund(Long id, String voucher);

    /**
     * 检查收款单号是否存在
     *
     * @param recordNo   收款单号
     * @param excludeId  排除的ID
     * @return 是否存在
     */
    boolean checkRecordNoExists(String recordNo, Long excludeId);

    /**
     * 更新意向已缴金额
     *
     * @param intentionId 意向ID
     * @return 是否成功
     */
    boolean updateIntentionPaidAmount(Long intentionId);
}
