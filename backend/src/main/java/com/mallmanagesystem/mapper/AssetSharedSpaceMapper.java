package com.mallmanagesystem.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mallmanagesystem.entity.AssetSharedSpace;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 共享空间Mapper接口
 *
 * @author system
 * @version 1.0.0
 * @since 2025-01-21
 */
@Mapper
public interface AssetSharedSpaceMapper extends BaseMapper<AssetSharedSpace> {

    /**
     * 根据楼层ID获取共享空间列表
     *
     * @param floorId 楼层ID
     * @return 共享空间列表
     */
    List<AssetSharedSpace> selectByFloorId(@Param("floorId") Long floorId);

    /**
     * 根据建筑物ID获取共享空间列表
     *
     * @param buildingId 建筑物ID
     * @return 共享空间列表
     */
    List<AssetSharedSpace> selectByBuildingId(@Param("buildingId") Long buildingId);

    /**
     * 检查空间编码是否存在
     *
     * @param spaceCode 空间编码
     * @param excludeId 排除的ID
     * @return 存在数量
     */
    int checkCodeExists(@Param("spaceCode") String spaceCode, @Param("excludeId") Long excludeId);
}
