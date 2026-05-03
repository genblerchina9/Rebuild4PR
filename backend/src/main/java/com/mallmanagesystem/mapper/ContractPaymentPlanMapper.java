package com.mallmanagesystem.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mallmanagesystem.entity.ContractPaymentPlan;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 应收应付计划Mapper接口
 *
 * @author system
 * @version 1.0.0
 * @since 2026-02-16
 */
@Mapper
public interface ContractPaymentPlanMapper extends BaseMapper<ContractPaymentPlan> {

    List<ContractPaymentPlan> selectPlanRecordsPage(
            @Param("merchantId") Long merchantId,
            @Param("status") String status, @Param("contractNo") String contractNo,
            @Param("merchantName") String merchantName,
            @Param("dueDateStart") String dueDateStart, @Param("dueDateEnd") String dueDateEnd,
            @Param("dataScopeSql") String dataScopeSql,
            @Param("offset") int offset, @Param("size") int size);

    long selectPlanRecordsCount(
            @Param("merchantId") Long merchantId,
            @Param("status") String status, @Param("contractNo") String contractNo,
            @Param("merchantName") String merchantName,
            @Param("dueDateStart") String dueDateStart, @Param("dueDateEnd") String dueDateEnd,
            @Param("dataScopeSql") String dataScopeSql);

    // 账单分页查询（通过JOIN merchant_contract过滤merchantId）
    List<ContractPaymentPlan> selectBillsPage(
            @Param("merchantId") Long merchantId,
            @Param("status") String status, @Param("contractNo") String contractNo,
            @Param("merchantName") String merchantName,
            @Param("dueDateStart") String dueDateStart, @Param("dueDateEnd") String dueDateEnd,
            @Param("invoiceStatusFilter") String invoiceStatusFilter,
            @Param("billable") Boolean billable,
            @Param("dataScopeSql") String dataScopeSql,
            @Param("offset") int offset, @Param("size") int size);

    long selectBillsCount(
            @Param("merchantId") Long merchantId,
            @Param("status") String status, @Param("contractNo") String contractNo,
            @Param("merchantName") String merchantName,
            @Param("dueDateStart") String dueDateStart, @Param("dueDateEnd") String dueDateEnd,
            @Param("invoiceStatusFilter") String invoiceStatusFilter,
            @Param("billable") Boolean billable,
            @Param("dataScopeSql") String dataScopeSql);

    /**
     * 查询商户待收账单（状态为CONFIRMED/PARTIAL/OVERDUE），按到期日升序
     *
     * @param merchantId 商户ID
     * @return 待收账单列表
     */
    List<ContractPaymentPlan> selectPendingByMerchantId(@Param("merchantId") Long merchantId);
}
