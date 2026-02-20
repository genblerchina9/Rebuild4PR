package com.mallmanagesystem.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mallmanagesystem.entity.BasePaymentMethod;
import org.apache.ibatis.annotations.Mapper;

/**
 * 付款方式Mapper接口
 *
 * @author system
 * @version 1.0.0
 * @since 2026-02-16
 */
@Mapper
public interface BasePaymentMethodMapper extends BaseMapper<BasePaymentMethod> {
}
