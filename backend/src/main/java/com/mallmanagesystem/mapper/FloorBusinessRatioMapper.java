package com.mallmanagesystem.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mallmanagesystem.entity.FloorBusinessRatio;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

/**
 * 楼层业态配比Mapper接口
 *
 * @author system
 * @version 1.0.0
 * @since 2026-02-14
 */
@Mapper
public interface FloorBusinessRatioMapper extends BaseMapper<FloorBusinessRatio> {

    /**
     * 根据楼层ID查询业态配比列表（含业态类型信息）
     *
     * @param floorId 楼层ID
     * @param year    年度
     * @return 配比列表
     */
    List<FloorBusinessRatio> selectByFloorId(@Param("floorId") Long floorId, @Param("year") Integer year);

    /**
     * 根据楼层ID和业态类型ID查询配比
     *
     * @param floorId        楼层ID
     * @param businessTypeId 业态类型ID
     * @return 配比信息
     */
    FloorBusinessRatio selectByFloorAndType(@Param("floorId") Long floorId, @Param("businessTypeId") Long businessTypeId);

    /**
     * 批量插入或更新配比
     *
     * @param list 配比列表
     * @return 影响行数
     */
    int batchInsertOrUpdate(@Param("list") List<FloorBusinessRatio> list);

    /**
     * 删除楼层所有配比（物理删除用于初始化）
     *
     * @param floorId 楼层ID
     * @return 影响行数
     */
    int deleteByFloorId(@Param("floorId") Long floorId);

    /**
     * 按业态统计楼层下铺位面积和数量
     *
     * @param floorId 楼层ID
     * @return 每条记录包含 businessTypeId, totalArea, totalCount
     */
    List<Map<String, Object>> selectShopStatsByFloor(@Param("floorId") Long floorId);

    /**
     * 获取楼层铺位总数和总面积
     *
     * @param floorId 楼层ID
     * @return 包含 totalCount, totalArea
     */
    Map<String, Object> selectFloorTotalStats(@Param("floorId") Long floorId);
}
