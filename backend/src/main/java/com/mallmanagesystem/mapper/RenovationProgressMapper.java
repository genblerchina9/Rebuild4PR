package com.mallmanagesystem.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mallmanagesystem.entity.RenovationProgress;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 施工进度/整改记录Mapper
 *
 * @author system
 * @since 2026-02-27
 */
@Mapper
public interface RenovationProgressMapper extends BaseMapper<RenovationProgress> {

    /**
     * 根据开业筹备ID查询进度记录列表（按时间倒序）
     */
    List<RenovationProgress> selectByRenovationId(@Param("renovationId") Long renovationId);
}
