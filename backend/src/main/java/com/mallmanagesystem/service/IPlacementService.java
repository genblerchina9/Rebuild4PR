package com.mallmanagesystem.service;

import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.entity.MerchantBrand;
import com.mallmanagesystem.vo.PlacementListVO;
import com.mallmanagesystem.vo.PlacementOverviewVO;

import java.math.BigDecimal;
import java.util.List;

/**
 * 模拟落位Service接口
 *
 * @author system
 * @version 1.0.0
 * @since 2026-02-15
 */
public interface IPlacementService {

    /**
     * 获取概览统计
     *
     * @param floorId 楼层ID（可选，为null时统计所有楼层）
     * @return 概览统计VO
     */
    PlacementOverviewVO getOverview(Long floorId);

    /**
     * 分页查询落位列表
     *
     * @param page             页码
     * @param size             每页大小
     * @param floorId          楼层ID（可选）
     * @param businessTypeName 业态名称（可选）
     * @param placed           是否已落位（可选）
     * @param brandLevel       品牌等级（可选）
     * @param keyword          关键词搜索（可选）
     * @return 分页结果
     */
    PageResult<PlacementListVO> getPlacementPage(Integer page, Integer size, Long floorId,
                                                  String businessTypeName, Boolean placed,
                                                  String brandLevel, String keyword);

    /**
     * 分配落位（创建意向，来源标识"模拟落位"）
     *
     * @param shopId         铺位ID
     * @param brandId        品牌ID
     * @param businessTypeId 业态ID
     * @param merchantId     商户ID
     * @param proposedRent   拟议租金
     */
    void assignPlacement(Long shopId, Long brandId, Long businessTypeId, Long merchantId, BigDecimal proposedRent);

    /**
     * 替换品牌（取消旧意向 + 创建新意向）
     *
     * @param shopId           铺位ID
     * @param newBrandId       新品牌ID
     * @param newBusinessTypeId 新业态ID
     * @param newMerchantId    新商户ID
     * @param proposedRent     拟议租金
     */
    void replacePlacement(Long shopId, Long newBrandId, Long newBusinessTypeId, Long newMerchantId, BigDecimal proposedRent);

    /**
     * 清空落位（取消意向）
     *
     * @param shopId 铺位ID
     */
    void clearPlacement(Long shopId);

    /**
     * 获取候选品牌（按面积和业态匹配排序）
     *
     * @param shopId 铺位ID
     * @return 候选品牌列表
     */
    List<MerchantBrand> getCandidateBrands(Long shopId);
}
