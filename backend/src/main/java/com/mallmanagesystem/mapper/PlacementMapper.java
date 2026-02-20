package com.mallmanagesystem.mapper;

import com.mallmanagesystem.vo.PlacementListVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

/**
 * 模拟落位Mapper接口
 *
 * @author system
 * @version 1.0.0
 * @since 2026-02-15
 */
@Mapper
public interface PlacementMapper {

    /**
     * 查询落位概览统计
     *
     * @param floorId 楼层ID（可选）
     * @return 统计数据
     */
    Map<String, Object> selectPlacementOverview(@Param("floorId") Long floorId);

    /**
     * 按业态统计落位情况
     *
     * @param floorId 楼层ID（可选）
     * @return 各业态落位统计
     */
    List<Map<String, Object>> selectPlacementByBusinessType(@Param("floorId") Long floorId);

    /**
     * 分页查询落位列表
     *
     * @param floorId          楼层ID
     * @param businessTypeName 业态名称
     * @param placed           是否已落位
     * @param brandLevel       品牌等级
     * @param keyword          关键词
     * @return 落位列表
     */
    List<PlacementListVO> selectPlacementList(
            @Param("floorId") Long floorId,
            @Param("businessTypeName") String businessTypeName,
            @Param("placed") Boolean placed,
            @Param("brandLevel") String brandLevel,
            @Param("keyword") String keyword
    );

    /**
     * 统计落位列表总数
     *
     * @param floorId          楼层ID
     * @param businessTypeName 业态名称
     * @param placed           是否已落位
     * @param brandLevel       品牌等级
     * @param keyword          关键词
     * @return 总数
     */
    long countPlacementList(
            @Param("floorId") Long floorId,
            @Param("businessTypeName") String businessTypeName,
            @Param("placed") Boolean placed,
            @Param("brandLevel") String brandLevel,
            @Param("keyword") String keyword
    );
}
