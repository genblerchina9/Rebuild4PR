package com.mallmanagesystem.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mallmanagesystem.entity.ContractAmendment;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface ContractAmendmentMapper extends BaseMapper<ContractAmendment> {

    /**
     * 查询合同的变更记录列表
     */
    List<ContractAmendment> selectByContractId(@Param("contractId") Long contractId);

    /**
     * 查询合同的活跃变更申请（DRAFT或PENDING）
     */
    @Select("SELECT COUNT(*) FROM contract_amendment WHERE contract_id = #{contractId} AND status IN ('DRAFT', 'PENDING') AND deleted = 0")
    int countActiveAmendments(@Param("contractId") Long contractId);

    /**
     * 获取合同的变更序号
     */
    @Select("SELECT COUNT(*) FROM contract_amendment WHERE contract_id = #{contractId} AND deleted = 0")
    int countAmendments(@Param("contractId") Long contractId);
}
