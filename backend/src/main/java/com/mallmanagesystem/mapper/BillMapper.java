package com.mallmanagesystem.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.mallmanagesystem.entity.Bill;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDate;
import java.util.Map;

/**
 * 合同月度费用分解Mapper接口
 *
 * @author system
 * @version 1.0.0
 * @since 2026-02-16
 */
@Mapper
public interface BillMapper extends BaseMapper<Bill> {

    /**
     * 物理删除合同的所有月度费用（分解表数据可重新生成，无需保留历史）
     */
    int physicalDeleteByContractId(@Param("contractId") Long contractId);

    /**
     * 物理删除合同在指定日期及之后的月度费用（用于合同变更重算）
     */
    @Delete("DELETE FROM bill WHERE contract_id = #{contractId} AND month_start_date >= #{startDate} AND deleted = 0")
    int physicalDeleteAfterDate(@Param("contractId") Long contractId, @Param("startDate") LocalDate startDate);

    /**
     * 手动费用分页查询（JOIN 合同表获取合同编号和商户名称）
     */
    Page<Map<String, Object>> selectManualFeePage(Page<Map<String, Object>> page,
                                                   @Param("contractNo") String contractNo,
                                                   @Param("merchantName") String merchantName,
                                                   @Param("yearMonth") String yearMonth,
                                                   @Param("feeSource") String feeSource,
                                                   @Param("status") String status,
                                                   @Param("dataScopeSql") String dataScopeSql);
}
