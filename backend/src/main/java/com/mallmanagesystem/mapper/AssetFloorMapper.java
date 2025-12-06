package com.mallmanagesystem.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mallmanagesystem.entity.AssetFloor;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 楼层Mapper接口
 *
 * @author system
 * @version 1.0.0
 * @since 2025-10-28
 */
@Mapper
public interface AssetFloorMapper extends BaseMapper<AssetFloor> {

    /**
     * 根据建筑物ID获取楼层列表
     *
     * @param buildingId 建筑物ID
     * @return 楼层列表
     */
    List<AssetFloor> selectFloorsByBuildingId(@Param("buildingId") Long buildingId);

    /**
     * 根据建筑物ID获取楼层数量
     *
     * @param buildingId 建筑物ID
     * @return 楼层数量
     */
    int countFloorsByBuildingId(@Param("buildingId") Long buildingId);

    /**
     * 检查楼层编码是否存在
     *
     * @param floorCode 楼层编码
     * @param excludeId 排除的ID
     * @return 存在数量
     */
    int checkFloorCodeExists(@Param("floorCode") String floorCode, @Param("excludeId") Long excludeId);

    /**
     * 获取楼层列表（包含建筑物信息）
     *
     * @return 楼层列表
     */
    List<AssetFloor> selectFloorListWithBuilding();
}