package com.mallmanagesystem.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.mallmanagesystem.entity.ContractMonthlyFee;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Map;

/**
 * 合同月度费用分解Mapper接口
 *
 * @author system
 * @version 1.0.0
 * @since 2026-02-16
 */
@Mapper
public interface ContractMonthlyFeeMapper extends BaseMapper<ContractMonthlyFee> {

    /**
     * 物理删除合同的所有月度费用（分解表数据可重新生成，无需保留历史）
     */
    int physicalDeleteByContractId(@Param("contractId") Long contractId);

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
