package com.mallmanagesystem.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mallmanagesystem.entity.AssetParking;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 车位Mapper接口
 *
 * @author system
 * @version 1.0.0
 * @since 2025-01-21
 */
@Mapper
public interface AssetParkingMapper extends BaseMapper<AssetParking> {

    /**
     * 根据楼层ID获取车位列表
     *
     * @param floorId 楼层ID
     * @return 车位列表
     */
    List<AssetParking> selectByFloorId(@Param("floorId") Long floorId);

    /**
     * 根据建筑物ID获取车位列表
     *
     * @param buildingId 建筑物ID
     * @return 车位列表
     */
    List<AssetParking> selectByBuildingId(@Param("buildingId") Long buildingId);

    /**
     * 检查车位编码是否存在
     *
     * @param parkingCode 车位编码
     * @param excludeId 排除的ID
     * @return 存在数量
     */
    int checkCodeExists(@Param("parkingCode") String parkingCode, @Param("excludeId") Long excludeId);
}
