package com.mallmanagesystem.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mallmanagesystem.entity.RenovationFee;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 装修费用记录Mapper
 *
 * @author system
 * @since 2026-02-27
 */
@Mapper
public interface RenovationFeeMapper extends BaseMapper<RenovationFee> {

    /**
     * 根据开业筹备ID查询费用列表
     */
    List<RenovationFee> selectByRenovationId(@Param("renovationId") Long renovationId);
}
