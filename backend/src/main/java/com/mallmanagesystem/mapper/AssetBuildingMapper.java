package com.mallmanagesystem.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mallmanagesystem.entity.AssetBuilding;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 建筑物Mapper接口
 *
 * @author system
 * @version 1.0.0
 * @since 2025-10-28
 */
@Mapper
public interface AssetBuildingMapper extends BaseMapper<AssetBuilding> {

    /**
     * 检查建筑物编码是否存在
     *
     * @param buildingCode 建筑物编码
     * @param excludeId 排除的ID（用于更新时检查）
     * @return 存在数量
     */
    int checkBuildingCodeExists(@Param("buildingCode") String buildingCode, @Param("excludeId") Long excludeId);

    /**
     * 获取建筑物列表（包含关联信息）
     *
     * @return 建筑物列表
     */
    java.util.List<AssetBuilding> selectBuildingListWithInfo();

    /**
     * 根据ID获取建筑物详情（包含关联信息）
     *
     * @param id 建筑物ID
     * @return 建筑物详情
     */
    AssetBuilding selectBuildingByIdWithInfo(@Param("id") Long id);

    /**
     * 检查建筑物名称是否存在
     *
     * @param buildingName 建筑物名称
     * @param excludeId 排除的ID（用于更新时检查）
     * @return 存在数量
     */
    int checkBuildingNameExists(@Param("buildingName") String buildingName, @Param("excludeId") Long excludeId);
}