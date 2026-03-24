package com.mallmanagesystem.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mallmanagesystem.entity.MerchantDepositRecord;
import org.apache.ibatis.annotations.Mapper;

/**
 * 保证金操作记录 Mapper
 */
@Mapper
public interface MerchantDepositRecordMapper extends BaseMapper<MerchantDepositRecord> {
}
