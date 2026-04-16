package com.mallmanagesystem.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mallmanagesystem.entity.AssetSplitOrder;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDate;
import java.util.List;

@Mapper
public interface AssetSplitOrderMapper extends BaseMapper<AssetSplitOrder> {

    List<AssetSplitOrder> selectEffectiveOrders(@Param("today") LocalDate today);

    int countPendingByAsset(@Param("assetType") String assetType, @Param("assetId") Long assetId);

    List<AssetSplitOrder> selectPendingByAsset(@Param("assetType") String assetType, @Param("assetId") Long assetId);

    Integer selectMaxSeqByDate(@Param("prefix") String prefix);
}
