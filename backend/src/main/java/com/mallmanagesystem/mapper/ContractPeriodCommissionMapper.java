package com.mallmanagesystem.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mallmanagesystem.entity.ContractPeriodCommission;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 合同分段阶梯扣率Mapper接口
 *
 * @author system
 * @version 1.0.0
 * @since 2026-02-16
 */
@Mapper
public interface ContractPeriodCommissionMapper extends BaseMapper<ContractPeriodCommission> {

    /**
     * 物理删除分段的所有阶梯扣率（绕过逻辑删除）
     * @param periodId 分段ID
     * @return 删除数量
     */
    @Delete("DELETE FROM contract_period_commission WHERE period_id = #{periodId}")
    int physicalDeleteByPeriodId(@Param("periodId") Long periodId);
}
