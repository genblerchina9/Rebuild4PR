package com.mallmanagesystem.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mallmanagesystem.entity.MerchantPlacement;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 品牌落位Mapper接口
 *
 * @author system
 * @version 1.0.0
 * @since 2026-02-18
 */
@Mapper
public interface MerchantPlacementMapper extends BaseMapper<MerchantPlacement> {

    /**
     * 根据铺位ID查询已落位列表
     *
     * @param shopId 铺位ID
     * @return 落位列表
     */
    List<MerchantPlacement> selectByShopId(@Param("shopId") Long shopId);

    /**
     * 根据铺位ID和落位类型查询落位列表
     *
     * @param shopId       铺位ID
     * @param placementType 落位类型
     * @return 落位列表
     */
    List<MerchantPlacement> selectByShopIdAndType(@Param("shopId") Long shopId,
                                                   @Param("placementType") String placementType);

    /**
     * 根据品牌ID查询落位列表
     *
     * @param brandId 品牌ID
     * @return 落位列表
     */
    List<MerchantPlacement> selectByBrandId(@Param("brandId") Long brandId);

    /**
     * 根据业态ID查询落位列表
     *
     * @param businessTypeId 业态ID
     * @return 落位列表
     */
    List<MerchantPlacement> selectByBusinessTypeId(@Param("businessTypeId") Long businessTypeId);

    /**
     * 根据意向ID查询落位列表
     *
     * @param intentionId 意向ID
     * @return 落位列表
     */
    List<MerchantPlacement> selectByIntentionId(@Param("intentionId") Long intentionId);

    /**
     * 根据状态查询落位列表
     *
     * @param status 状态
     * @return 落位列表
     */
    List<MerchantPlacement> selectByStatus(@Param("status") String status);

    /**
     * 查询楼层落位概览统计
     *
     * @param floorId 楼层ID（可选）
     * @return 统计数据
     */
    java.util.Map<String, Object> selectFloorPlacementOverview(@Param("floorId") Long floorId);

    /**
     * 按业态统计落位情况
     *
     * @param floorId 楼层ID（可选）
     * @return 各业态落位统计
     */
    List<java.util.Map<String, Object>> selectPlacementByBusinessType(@Param("floorId") Long floorId);

    /**
     * 批量更新落位状态
     *
     * @param ids     落位ID列表
     * @param status  新状态
     * @return 更新数量
     */
    int batchUpdateStatus(@Param("ids") List<Long> ids, @Param("status") String status);

    /**
     * 根据意向ID更新落位状态
     *
     * @param intentionId 意向ID
     * @param status      新状态
     * @return 更新数量
     */
    int updateStatusByIntentionId(@Param("intentionId") Long intentionId, @Param("status") String status);

    /**
     * 检查铺位是否有指定类型的已落位记录
     *
     * @param shopId       铺位ID
     * @param placementType 落位类型
     * @return 数量
     */
    int countPlacedByShopIdAndType(@Param("shopId") Long shopId, @Param("placementType") String placementType);

    /**
     * 获取可落位意向列表
     *
     * @return 可落位意向列表
     */
    List<MerchantPlacement> selectCandidates();
}
