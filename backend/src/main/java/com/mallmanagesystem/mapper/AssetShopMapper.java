package com.mallmanagesystem.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mallmanagesystem.entity.AssetShop;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

import java.util.List;
import java.util.Map;

/**
 * 铺位Mapper接口
 *
 * @author system
 * @version 1.0.0
 * @since 2025-10-28
 */
@Mapper
public interface AssetShopMapper extends BaseMapper<AssetShop> {

    /**
     * 根据楼层ID获取铺位列表
     *
     * @param floorId 楼层ID
     * @return 铺位列表
     */
    List<AssetShop> selectShopsByFloorId(@Param("floorId") Long floorId);

    /**
     * 根据建筑物ID获取铺位列表
     *
     * @param buildingId 建筑物ID
     * @return 铺位列表
     */
    List<AssetShop> selectShopsByBuildingId(@Param("buildingId") Long buildingId);

    /**
     * 根据楼层ID获取铺位数量
     *
     * @param floorId 楼层ID
     * @return 铺位数量
     */
    int countShopsByFloorId(@Param("floorId") Long floorId);

    /**
     * 根据建筑物ID获取铺位数量
     *
     * @param buildingId 建筑物ID
     * @return 铺位数量
     */
    int countShopsByBuildingId(@Param("buildingId") Long buildingId);

    /**
     * 检查铺位编码是否存在
     *
     * @param code 铺位编码
     * @param floorId 楼层ID（可选）
     * @param excludeId 排除的ID
     * @return 存在数量
     */
    int checkShopCodeExists(@Param("code") String code, @Param("floorId") Long floorId, @Param("excludeId") Long excludeId);

    /**
     * 获取铺位列表（包含楼层和建筑物信息）
     *
     * @return 铺位列表
     */
    List<AssetShop> selectShopListWithFloorAndBuilding();

    /**
     * 根据状态获取铺位统计
     *
     * @param status 状态（可选）
     * @param floorId 楼层ID（可选）
     * @param buildingId 建筑物ID（可选）
     * @return 统计结果
     */
    Map<String, Object> getShopStatistics(@Param("status") String status,
                                         @Param("floorId") Long floorId,
                                         @Param("buildingId") Long buildingId);

    /**
     * 根据组织ID获取铺位列表
     *
     * @param orgId 组织ID
     * @return 铺位列表
     */
    List<AssetShop> selectShopsByOrgId(@Param("orgId") Long orgId);

    /**
     * 更新铺位状态（开业联动）
     */
    @Update("UPDATE asset_shop SET status = #{status}, update_time = NOW() WHERE id = #{shopId} AND deleted = 0")
    int updateShopStatus(@Param("shopId") Long shopId, @Param("status") String status);
}