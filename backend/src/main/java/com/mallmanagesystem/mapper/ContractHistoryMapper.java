package com.mallmanagesystem.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mallmanagesystem.entity.ContractHistory;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface ContractHistoryMapper extends BaseMapper<ContractHistory> {

    /**
     * 查询合同的历史版本列表（按版本号正序）
     */
    @Select("SELECT * FROM contract_history WHERE contract_id = #{contractId} ORDER BY version ASC, create_time ASC")
    List<ContractHistory> selectByContractId(@Param("contractId") Long contractId);

    /**
     * 获取合同当前最大版本号
     */
    @Select("SELECT IFNULL(MAX(version), 0) FROM contract_history WHERE contract_id = #{contractId}")
    int getMaxVersion(@Param("contractId") Long contractId);
}
