package com.mallmanagesystem.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mallmanagesystem.entity.ContractPeriod;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 合同分段Mapper接口
 *
 * @author system
 * @version 1.0.0
 * @since 2026-02-16
 */
@Mapper
public interface ContractPeriodMapper extends BaseMapper<ContractPeriod> {

    /**
     * 物理删除合同的所有分段（绕过逻辑删除）
     * @param contractId 合同ID
     * @return 删除数量
     */
    @Delete("DELETE FROM contract_period WHERE contract_id = #{contractId}")
    int physicalDeleteByContractId(@Param("contractId") Long contractId);
}
