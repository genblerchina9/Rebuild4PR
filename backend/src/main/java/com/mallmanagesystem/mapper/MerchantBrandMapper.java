package com.mallmanagesystem.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mallmanagesystem.entity.MerchantBrand;
import org.apache.ibatis.annotations.Mapper;

/**
 * 品牌数据访问层
 *
 * @author system
 * @version 1.0.0
 * @since 2025-01-11
 */
@Mapper
public interface MerchantBrandMapper extends BaseMapper<MerchantBrand> {
}
