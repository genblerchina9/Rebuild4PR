package com.mallmanagesystem.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mallmanagesystem.entity.MerchantDeposit;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * 保证金 Mapper
 */
@Mapper
public interface MerchantDepositMapper extends BaseMapper<MerchantDeposit> {

    /**
     * 统计各状态保证金金额
     */
    @Select("SELECT status, COUNT(*) as count, SUM(total_amount) as totalAmount, " +
            "SUM(deducted_amount) as deductedAmount, SUM(refunded_amount) as refundedAmount " +
            "FROM merchant_deposit WHERE deleted = 0 " +
            "GROUP BY status")
    List<Map<String, Object>> selectStatusSummary();

    /**
     * 查询商户保证金总余额
     */
    @Select("SELECT SUM(balance) FROM merchant_deposit WHERE merchant_id = #{merchantId} AND deleted = 0 AND status IN ('COLLECTED', 'DEDUCTING')")
    BigDecimal selectMerchantTotalBalance(@Param("merchantId") Long merchantId);

    /**
     * 查询商户某类型的保证金余额
     */
    @Select("SELECT SUM(balance) FROM merchant_deposit WHERE merchant_id = #{merchantId} AND deposit_type = #{depositType} AND deleted = 0 AND status IN ('COLLECTED', 'DEDUCTING')")
    BigDecimal selectMerchantTypeBalance(@Param("merchantId") Long merchantId, @Param("depositType") String depositType);

    /**
     * 查询指定前缀的最大序号
     */
    @Select("SELECT MAX(CAST(SUBSTRING(deposit_no, LENGTH(#{prefix}) + 1) AS UNSIGNED)) FROM merchant_deposit WHERE deposit_no LIKE CONCAT(#{prefix}, '%')")
    Long selectMaxSeqByPrefix(@Param("prefix") String prefix);

    /**
     * 根据费用项目ID查询保证金列表
     */
    @Select("SELECT * FROM merchant_deposit WHERE fee_item_id = #{feeItemId} AND deleted = 0")
    List<MerchantDeposit> selectByFeeItemId(@Param("feeItemId") Long feeItemId);
}
