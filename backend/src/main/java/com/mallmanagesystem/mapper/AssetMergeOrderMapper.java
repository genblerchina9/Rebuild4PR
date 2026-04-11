package com.mallmanagesystem.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mallmanagesystem.entity.AssetMergeOrder;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDate;
import java.util.List;

@Mapper
public interface AssetMergeOrderMapper extends BaseMapper<AssetMergeOrder> {

    List<AssetMergeOrder> selectEffectiveOrders(@Param("today") LocalDate today);

    Integer selectMaxSeqByDate(@Param("prefix") String prefix);
}
