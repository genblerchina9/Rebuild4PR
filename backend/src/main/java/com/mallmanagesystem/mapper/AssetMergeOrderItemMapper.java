package com.mallmanagesystem.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mallmanagesystem.entity.AssetMergeOrderItem;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

@Mapper
public interface AssetMergeOrderItemMapper extends BaseMapper<AssetMergeOrderItem> {

    int countPendingByAssetId(@Param("assetId") Long assetId);

    List<Map<String, Object>> selectPendingOrderNosByAssetId(@Param("assetId") Long assetId);
}
