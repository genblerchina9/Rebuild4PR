package com.mallmanagesystem.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mallmanagesystem.entity.PaymentVoucher;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 付款凭证Mapper
 *
 * @author system
 * @version 1.0.0
 * @since 2026-03-16
 */
@Mapper
public interface PaymentVoucherMapper extends BaseMapper<PaymentVoucher> {

    /**
     * 根据账单ID查询凭证列表
     *
     * @param planId 账单ID
     * @return 凭证列表
     */
    List<PaymentVoucher> selectByPlanId(@Param("planId") Long planId);

    /**
     * 根据账单编号查询凭证列表
     *
     * @param billNo 账单编号
     * @return 凭证列表
     */
    List<PaymentVoucher> selectByBillNo(@Param("billNo") String billNo);

    /**
     * 查询待处理凭证列表（分页）
     *
     * @param merchantName 商户名称（模糊查询）
     * @param billNo       账单编号（模糊查询）
     * @param offset       偏移量
     * @param size         每页大小
     * @return 凭证列表
     */
    List<PaymentVoucher> selectPendingPage(
            @Param("merchantName") String merchantName,
            @Param("billNo") String billNo,
            @Param("offset") Integer offset,
            @Param("size") Integer size
    );

    /**
     * 查询待处理凭证总数
     *
     * @param merchantName 商户名称（模糊查询）
     * @param billNo       账单编号（模糊查询）
     * @return 总数
     */
    Long selectPendingCount(
            @Param("merchantName") String merchantName,
            @Param("billNo") String billNo
    );
}
