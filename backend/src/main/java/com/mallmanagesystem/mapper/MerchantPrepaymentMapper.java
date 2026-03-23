package com.mallmanagesystem.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mallmanagesystem.entity.MerchantPrepayment;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.math.BigDecimal;
import java.util.List;

/**
 * 商户预收款Mapper接口
 *
 * @author system
 * @version 1.0.0
 * @since 2026-03-23
 */
@Mapper
public interface MerchantPrepaymentMapper extends BaseMapper<MerchantPrepayment> {

    /**
     * 查询商户可用预收款列表（按收款日期升序，优先冲抵最早的）
     *
     * @param merchantId 商户ID
     * @return 可用预收款列表
     */
    List<MerchantPrepayment> selectAvailableByMerchantId(@Param("merchantId") Long merchantId);

    /**
     * 查询商户预收款可用余额合计
     *
     * @param merchantId 商户ID
     * @return 可用余额总计
     */
    BigDecimal selectBalanceByMerchantId(@Param("merchantId") Long merchantId);

    /**
     * 冲抵预收款余额
     *
     * @param id     预收款ID
     * @param amount 冲抵金额
     * @return 影响行数
     */
    int deductBalance(@Param("id") Long id, @Param("amount") BigDecimal amount);
}
