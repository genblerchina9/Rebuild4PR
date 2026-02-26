package com.mallmanagesystem.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mallmanagesystem.entity.ContractMonthlyFee;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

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
}
