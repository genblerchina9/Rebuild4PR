package com.mallmanagesystem.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.entity.MerchantPlacement;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * 品牌落位Service接口
 *
 * @author system
 * @version 1.0.0
 * @since 2026-02-18
 */
public interface IMerchantPlacementService extends IService<MerchantPlacement> {

    /**
     * 分页查询落位列表
     *
     * @param page             页码
     * @param size             每页大小
     * @param floorId          楼层ID（可选）
     * @param businessTypeId   业态ID（可选）
     * @param placementStatus  落位状态（可选）
     * @param approvalStatus   审批状态（可选）
     * @param placementType    落位类型（可选）
     * @param brandLevel       品牌等级（可选）
     * @param keyword          关键词搜索（可选）
     * @return 分页结果
     */
    PageResult<MerchantPlacement> getPlacementPage(Integer page, Integer size, Long buildingId, Long floorId,
                                                    Long businessTypeId, String placementStatus,
                                                    String approvalStatus, String placementType,
                                                    String brandLevel, String keyword);

    /**
     * 根据ID获取落位详情
     *
     * @param id 落位ID
     * @return 落位详情
     */
    MerchantPlacement getPlacementById(Long id);

    /**
     * 根据铺位ID获取有效落位
     *
     * @param shopId 铺位ID
     * @return 落位信息
     */
    MerchantPlacement getActiveByShopId(Long shopId);

    /**
     * 创建落位
     *
     * @param placement 落位信息
     * @return 创建结果
     */
    boolean createPlacement(MerchantPlacement placement);

    /**
     * 更新落位
     *
     * @param placement 落位信息
     * @return 更新结果
     */
    boolean updatePlacement(MerchantPlacement placement);

    /**
     * 删除落位
     *
     * @param id 落位ID
     * @return 删除结果
     */
    boolean deletePlacement(Long id);

    /**
     * 批量删除落位
     *
     * @param ids 落位ID列表
     * @return 删除结果
     */
    boolean deletePlacements(List<Long> ids);

    /**
     * 分配落位（手动创建）
     *
     * @param shopId          铺位ID
     * @param brandId         品牌ID
     * @param businessTypeId  业态ID
     * @param merchantId      商户ID（可选）
     * @param proposedRent    拟议租金
     * @param placementArea   落位面积
     * @param startDate       开始日期
     * @param endDate         结束日期
     * @return 创建结果
     */
    boolean assignPlacement(Long shopId, Long brandId, Long businessTypeId, Long merchantId,
                           BigDecimal proposedRent, BigDecimal placementArea,
                           LocalDate startDate, LocalDate endDate);

    /**
     * 替换落位品牌
     *
     * @param shopId          铺位ID
     * @param newBrandId      新品牌ID
     * @param newBusinessTypeId 新业态ID
     * @param newMerchantId   新商户ID
     * @param proposedRent    拟议租金
     * @param placementArea   落位面积
     * @return 替换结果
     */
    boolean replacePlacement(Long shopId, Long newBrandId, Long newBusinessTypeId,
                            Long newMerchantId, BigDecimal proposedRent, BigDecimal placementArea);

    /**
     * 清空落位
     *
     * @param shopId 铺位ID
     * @return 清空结果
     */
    boolean clearPlacement(Long shopId);

    /**
     * 批量更新落位状态
     *
     * @param ids              落位ID列表
     * @param placementStatus  新状态
     * @return 更新数量
     */
    int batchUpdateStatus(List<Long> ids, String placementStatus);

    /**
     * 审批落位
     *
     * @param id            落位ID
     * @param approvalStatus 审批状态（APPROVED/REJECTED）
     * @param approvalRemark 审批备注
     * @return 审批结果
     */
    boolean approvePlacement(Long id, String approvalStatus, String approvalRemark);

    /**
     * 从意向转换落位
     *
     * @param intentionId 意向ID
     * @return 创建结果
     */
    boolean convertFromIntention(Long intentionId);

    /**
     * 从合同生成落位
     *
     * @param contractId 合同ID
     * @return 创建结果
     */
    boolean generateFromContract(Long contractId);

    /**
     * 更新可视化坐标
     *
     * @param id         落位ID
     * @param positionX  X坐标
     * @param positionY  Y坐标
     * @return 更新结果
     */
    boolean updatePosition(Long id, BigDecimal positionX, BigDecimal positionY);

    /**
     * 更新可视化配置
     *
     * @param id             落位ID
     * @param visualConfig   可视化配置JSON
     * @return 更新结果
     */
    boolean updateVisualConfig(Long id, String visualConfig);

    /**
     * 获取楼层落位概览统计
     *
     * @param floorId 楼层ID（可选）
     * @return 统计数据
     */
    Map<String, Object> getFloorPlacementOverview(Long floorId);

    /**
     * 按业态统计落位情况
     *
     * @param floorId 楼层ID（可选）
     * @return 各业态落位统计
     */
    List<Map<String, Object>> getPlacementByBusinessType(Long floorId);

    /**
     * 根据铺位ID获取所有有效落位（含关联信息）
     *
     * @param shopId 铺位ID
     * @return 落位列表
     */
    List<MerchantPlacement> getActivePlacementsByShopId(Long shopId);

    /**
     * 检查铺位是否有有效落位
     *
     * @param shopId 铺位ID
     * @return 是否有有效落位
     */
    boolean hasActivePlacement(Long shopId);

    /**
     * 验证落位业态与铺位规划业态是否一致
     *
     * @param shopId         铺位ID
     * @param businessTypeId 实际业态ID
     * @return 是否一致
     */
    boolean validateBusinessType(Long shopId, Long businessTypeId);

    // ========================================
    // 正式落位相关方法
    // ========================================

    /**
     * 获取可落位意向列表
     *
     * @return 可落位意向列表
     */
    List<MerchantPlacement> getCandidates();

    /**
     * 前置校验意向是否可以正式落位
     *
     * @param intentionId 意向ID
     * @param shopId      铺位ID
     * @return 校验结果（通过返回null，不通过返回错误信息）
     */
    String validatePlacement(Long intentionId, Long shopId);

    /**
     * 发起正式落位
     *
     * @param intentionId 意向ID
     * @param shopId      铺位ID
     * @param startDate   计划进场日期
     * @param engineeringRequirements 工程要求
     * @param remark      备注
     * @return 创建结果
     */
    boolean createFormalPlacement(Long intentionId, Long shopId, LocalDate startDate,
                                  String engineeringRequirements, String remark);

    /**
     * 落位生效
     *
     * @param id 落位ID
     * @return 生效结果
     */
    boolean effectPlacement(Long id);

    /**
     * 取消落位
     *
     * @param id     落位ID
     * @param reason 取消原因
     * @return 取消结果
     */
    boolean cancelPlacement(Long id, String reason);

    /**
     * 生成正式落位编号
     *
     * @return 落位编号
     */
    String generateFormalPlacementNo();
}
