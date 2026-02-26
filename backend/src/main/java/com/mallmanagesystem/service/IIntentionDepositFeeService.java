package com.mallmanagesystem.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.dto.IntentionDepositFeeDTO;
import com.mallmanagesystem.entity.BaseFeeItem;
import com.mallmanagesystem.entity.IntentionDepositFee;

import java.math.BigDecimal;
import java.util.List;

/**
 * 意向金费用配置Service接口
 *
 * @author system
 * @version 1.0.0
 * @since 2026-02-23
 */
public interface IIntentionDepositFeeService extends IService<IntentionDepositFee> {

    /**
     * 获取意向费用清单（从fee_item配置获取可用的费用项）
     *
     * @param intentionId 意向ID
     * @return 费用清单
     */
    List<BaseFeeItem> getFeeItemList(Long intentionId);

    /**
     * 获取意向已配置的费用列表
     *
     * @param intentionId 意向ID
     * @return 费用配置列表
     */
    List<IntentionDepositFee> getConfiguredFees(Long intentionId);

    /**
     * 保存意向费用配置
     *
     * @param intentionId 意向ID
     * @param feeList     费用配置列表
     * @return 是否成功
     */
    boolean saveFees(Long intentionId, List<IntentionDepositFeeDTO> feeList);

    /**
     * 删除意向费用配置
     *
     * @param intentionId 意向ID
     * @return 是否成功
     */
    boolean deleteFees(Long intentionId);

    /**
     * 计算意向金总额
     *
     * @param intentionId 意向ID
     * @return 意向金总额
     */
    BigDecimal calculateTotalAmount(Long intentionId);

    /**
     * 更新意向金总额到意向表
     *
     * @param intentionId 意向ID
     * @return 是否成功
     */
    boolean updateIntentionTotalAmount(Long intentionId);
}
