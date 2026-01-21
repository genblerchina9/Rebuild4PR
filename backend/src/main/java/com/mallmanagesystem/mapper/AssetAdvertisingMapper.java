package com.mallmanagesystem.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mallmanagesystem.entity.AssetAdvertising;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 广告位Mapper接口
 *
 * @author system
 * @version 1.0.0
 * @since 2025-01-21
 */
@Mapper
public interface AssetAdvertisingMapper extends BaseMapper<AssetAdvertising> {

    /**
     * 根据楼层ID获取广告位列表
     *
     * @param floorId 楼层ID
     * @return 广告位列表
     */
    List<AssetAdvertising> selectByFloorId(@Param("floorId") Long floorId);

    /**
     * 根据建筑物ID获取广告位列表
     *
     * @param buildingId 建筑物ID
     * @return 广告位列表
     */
    List<AssetAdvertising> selectByBuildingId(@Param("buildingId") Long buildingId);

    /**
     * 检查广告位编码是否存在
     *
     * @param advertisingCode 广告位编码
     * @param excludeId 排除的ID
     * @return 存在数量
     */
    int checkCodeExists(@Param("advertisingCode") String advertisingCode, @Param("excludeId") Long excludeId);
}
