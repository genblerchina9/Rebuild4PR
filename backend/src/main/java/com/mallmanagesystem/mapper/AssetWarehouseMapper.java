package com.mallmanagesystem.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mallmanagesystem.entity.AssetWarehouse;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 仓库Mapper接口
 *
 * @author system
 * @version 1.0.0
 * @since 2025-01-21
 */
@Mapper
public interface AssetWarehouseMapper extends BaseMapper<AssetWarehouse> {

    /**
     * 根据楼层ID获取仓库列表
     *
     * @param floorId 楼层ID
     * @return 仓库列表
     */
    List<AssetWarehouse> selectByFloorId(@Param("floorId") Long floorId);

    /**
     * 根据建筑物ID获取仓库列表
     *
     * @param buildingId 建筑物ID
     * @return 仓库列表
     */
    List<AssetWarehouse> selectByBuildingId(@Param("buildingId") Long buildingId);

    /**
     * 检查仓库编码是否存在
     *
     * @param warehouseCode 仓库编码
     * @param excludeId 排除的ID
     * @return 存在数量
     */
    int checkCodeExists(@Param("warehouseCode") String warehouseCode, @Param("excludeId") Long excludeId);
}
