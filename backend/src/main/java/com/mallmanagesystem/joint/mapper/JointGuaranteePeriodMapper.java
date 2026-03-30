package com.mallmanagesystem.joint.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mallmanagesystem.joint.entity.JointGuaranteePeriod;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 联营保底区段Mapper
 *
 * @author system
 * @since 2026-03-28
 */
@Mapper
public interface JointGuaranteePeriodMapper extends BaseMapper<JointGuaranteePeriod> {

    void insertPeriod(JointGuaranteePeriod period);

    List<JointGuaranteePeriod> selectByContractId(@Param("contractId") Long contractId);

    void updatePeriod(JointGuaranteePeriod period);

    void deleteByContractId(@Param("contractId") Long contractId);
}
