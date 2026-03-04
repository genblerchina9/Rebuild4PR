package com.mallmanagesystem.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mallmanagesystem.entity.OrderLog;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 工单处理记录Mapper
 *
 * @author system
 * @since 2026-03-03
 */
@Mapper
public interface OrderLogMapper extends BaseMapper<OrderLog> {

    /**
     * 查询指定工单的所有处理记录(按时间升序)
     */
    List<OrderLog> selectByOrderId(@Param("orderId") Long orderId);
}
