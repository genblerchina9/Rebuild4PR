package com.mallmanagesystem.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mallmanagesystem.entity.AssetOfficeSpace;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

import java.util.List;

/**
 * 写字间Mapper接口
 *
 * @author system
 * @version 1.0.0
 * @since 2026-04-13
 */
@Mapper
public interface AssetOfficeSpaceMapper extends BaseMapper<AssetOfficeSpace> {

    /**
     * 根据楼层ID获取写字间列表
     */
    List<AssetOfficeSpace> selectByFloorId(@Param("floorId") Long floorId);

    /**
     * 根据建筑物ID获取写字间列表
     */
    List<AssetOfficeSpace> selectByBuildingId(@Param("buildingId") Long buildingId);

    /**
     * 检查编码是否存在
     */
    int checkCodeExists(@Param("officeCode") String officeCode, @Param("excludeId") Long excludeId);

    /**
     * 更新写字间状态
     */
    @Update("UPDATE asset_office_space SET status = #{status}, update_time = NOW() WHERE id = #{id} AND deleted = 0")
    int updateOfficeStatus(@Param("id") Long id, @Param("status") String status);
}
