package com.mallmanagesystem.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mallmanagesystem.entity.ContractTermination;
import com.mallmanagesystem.vo.ContractTerminationVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

/**
 * 合同退场Mapper
 */
@Mapper
public interface ContractTerminationMapper extends BaseMapper<ContractTermination> {

    /**
     * 分页查询退场列表（含关联信息）
     */
    List<ContractTerminationVO> selectTerminationPage(
            @Param("keyword") String keyword,
            @Param("status") String status,
            @Param("contractId") Long contractId,
            @Param("merchantId") Long merchantId,
            @Param("offset") long offset,
            @Param("size") int size);

    /**
     * 分页查询总数
     */
    long selectTerminationCount(
            @Param("keyword") String keyword,
            @Param("status") String status,
            @Param("contractId") Long contractId,
            @Param("merchantId") Long merchantId);

    /**
     * 退场详情（含合同关联信息）
     */
    ContractTerminationVO selectTerminationDetail(@Param("id") Long id);

    /**
     * 根据合同ID查询退场记录
     */
    List<ContractTerminationVO> selectByContractId(@Param("contractId") Long contractId);

    /**
     * 查询今日退场编号最大序号
     */
    String selectMaxTerminationNoByDate(@Param("datePrefix") String datePrefix);

    /**
     * 按状态统计退场记录数
     */
    List<Map<String, Object>> selectCountByStatus();
}
