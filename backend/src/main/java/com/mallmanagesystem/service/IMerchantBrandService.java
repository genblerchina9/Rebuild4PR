package com.mallmanagesystem.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.entity.MerchantBrand;

import java.util.List;
import java.util.Map;

/**
 * 品牌Service接口
 *
 * @author system
 * @version 1.0.0
 * @since 2025-01-11
 */
public interface IMerchantBrandService extends IService<MerchantBrand> {

    /**
     * 分页查询品牌列表
     *
     * @param page    页码
     * @param size    每页大小
     * @param keyword 关键词搜索
     * @return 分页结果
     */
    PageResult<MerchantBrand> getBrandPage(Integer page, Integer size, String keyword);

    /**
     * 分页查询品牌列表（支持状态筛选）
     *
     * @param page              页码
     * @param size              每页大小
     * @param keyword           关键词搜索
     * @param approvalStatus    审核状态筛选
     * @param cooperationStatus 合作状态筛选
     * @return 分页结果
     */
    PageResult<MerchantBrand> getBrandPage(Integer page, Integer size, String keyword,
                                            String approvalStatus, String cooperationStatus);

    /**
     * 获取所有品牌列表
     *
     * @return 品牌列表
     */
    List<MerchantBrand> getAllBrands();

    /**
     * 根据ID获取品牌详情
     *
     * @param id 品牌ID
     * @return 品牌详情
     */
    MerchantBrand getBrandById(Long id);

    /**
     * 创建品牌
     *
     * @param brand 品牌信息
     * @return 创建结果
     */
    boolean createBrand(MerchantBrand brand);

    /**
     * 更新品牌
     *
     * @param brand 品牌信息
     * @return 更新结果
     */
    boolean updateBrand(MerchantBrand brand);

    /**
     * 删除品牌
     *
     * @param id 品牌ID
     * @return 删除结果
     */
    boolean deleteBrand(Long id);

    /**
     * 批量删除品牌
     *
     * @param ids 品牌ID列表
     * @return 删除结果
     */
    boolean deleteBrands(List<Long> ids);

    /**
     * 更新品牌状态
     *
     * @param id     品牌ID
     * @param status 状态
     * @return 更新结果
     */
    boolean updateBrandStatus(Long id, Integer status);

    /**
     * 检查品牌编码是否存在
     *
     * @param brandCode 品牌编码
     * @param excludeId 排除的ID（用于更新时检查）
     * @return 是否存在
     */
    boolean checkBrandCodeExists(String brandCode, Long excludeId);

    /**
     * 根据品牌等级获取品牌列表
     *
     * @param brandLevel 品牌等级
     * @return 品牌列表
     */
    List<MerchantBrand> getBrandsByLevel(String brandLevel);

    /**
     * 根据行业ID获取品牌列表
     *
     * @param industryId 行业ID
     * @return 品牌列表
     */
    List<MerchantBrand> getBrandsByIndustry(Long industryId);

    /**
     * 获取首选品牌列表
     *
     * @return 首选品牌列表
     */
    List<MerchantBrand> getPreferredBrands();

    /**
     * 获取备选品牌列表
     *
     * @return 备选品牌列表
     */
    List<MerchantBrand> getAlternativeBrands();

    /**
     * 获取品牌统计信息
     *
     * @return 统计信息
     */
    Map<String, Object> getBrandStatistics();

    /**
     * 批量更新品牌状态
     *
     * @param brandIds 品牌ID数组
     * @param status   状态
     * @return 更新数量
     */
    int batchUpdateStatus(Long[] brandIds, Integer status);

    /**
     * 根据业务场景获取可选品牌列表
     * <p>
     * 场景说明：
     * - PLANNING: 业态规划/品牌落位 → APPROVED + (AVAILABLE, INTENTION, COOPERATING)
     * - INTENTION: 创建招商意向 → APPROVED + (AVAILABLE)
     * - CONTRACT: 签订合同 → APPROVED + (AVAILABLE, INTENTION)
     * - MERCHANT: 商户信息维护 → APPROVED + (COOPERATING)
     *
     * @param scene 业务场景
     * @return 可选品牌列表
     */
    List<MerchantBrand> getBrandsByScene(String scene);

    /**
     * 更新品牌审核状态
     *
     * @param id             品牌ID
     * @param approvalStatus 审核状态
     * @return 更新结果
     */
    boolean updateApprovalStatus(Long id, String approvalStatus);

    /**
     * 更新品牌合作状态
     *
     * @param id                品牌ID
     * @param cooperationStatus 合作状态
     * @return 更新结果
     */
    boolean updateCooperationStatus(Long id, String cooperationStatus);
}
