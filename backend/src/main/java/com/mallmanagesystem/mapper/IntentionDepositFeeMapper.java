package com.mallmanagesystem.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mallmanagesystem.entity.IntentionDepositFee;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 意向金费用明细Mapper接口
 *
 * @author system
 * @version 1.0.0
 * @since 2026-02-23
 */
@Mapper
public interface IntentionDepositFeeMapper extends BaseMapper<IntentionDepositFee> {

    /**
     * 根据意向ID获取费用明细列表
     *
     * @param intentionId 意向ID
     * @return 费用明细列表
     */
    List<IntentionDepositFee> selectByIntentionId(@Param("intentionId") Long intentionId);

    /**
     * 根据意向ID删除费用明细
     *
     * @param intentionId 意向ID
     * @return 删除数量
     */
    int deleteByIntentionId(@Param("intentionId") Long intentionId);
}
