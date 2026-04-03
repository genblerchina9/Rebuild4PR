package com.mallmanagesystem.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mallmanagesystem.entity.SysCodeSequence;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

/**
 * 编码序列号 Mapper
 */
@Mapper
public interface SysCodeSequenceMapper extends BaseMapper<SysCodeSequence> {

    /**
     * 原子自增序列值，返回影响行数
     */
    @Update("UPDATE sys_code_sequence SET current_val = current_val + 1, update_time = NOW() " +
            "WHERE rule_id = #{ruleId} AND sequence_key = #{sequenceKey}")
    int incrementAndGet(@Param("ruleId") Long ruleId, @Param("sequenceKey") String sequenceKey);
}
