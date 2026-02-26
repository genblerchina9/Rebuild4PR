package com.mallmanagesystem.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mallmanagesystem.entity.IntentionDepositRecord;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.math.BigDecimal;
import java.util.List;

/**
 * 意向金收款记录Mapper接口
 *
 * @author system
 * @version 1.0.0
 * @since 2026-02-23
 */
@Mapper
public interface IntentionDepositRecordMapper extends BaseMapper<IntentionDepositRecord> {

    /**
     * 根据意向ID获取收款记录列表
     *
     * @param intentionId 意向ID
     * @return 收款记录列表
     */
    List<IntentionDepositRecord> selectByIntentionId(@Param("intentionId") Long intentionId);

    /**
     * 根据意向ID计算已收金额
     *
     * @param intentionId 意向ID
     * @return 已收金额
     */
    BigDecimal sumReceivedAmountByIntentionId(@Param("intentionId") Long intentionId);

    /**
     * 根据意向ID计算可抵扣金额
     *
     * @param intentionId 意向ID
     * @return 可抵扣金额
     */
    BigDecimal sumDeductibleAmountByIntentionId(@Param("intentionId") Long intentionId);

    /**
     * 检查收款单号是否存在
     *
     * @param recordNo   收款单号
     * @param excludeId  排除的ID
     * @return 存在数量
     */
    int checkRecordNoExists(@Param("recordNo") String recordNo, @Param("excludeId") Long excludeId);
}
