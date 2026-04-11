package com.mallmanagesystem.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mallmanagesystem.entity.AssetLineage;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface AssetLineageMapper extends BaseMapper<AssetLineage> {

    List<AssetLineage> selectParents(@Param("assetType") String assetType, @Param("childAssetId") Long childAssetId);

    List<AssetLineage> selectChildren(@Param("assetType") String assetType, @Param("parentAssetId") Long parentAssetId);
}
