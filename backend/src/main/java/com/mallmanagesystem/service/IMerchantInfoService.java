package com.mallmanagesystem.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.entity.MerchantInfo;

import java.util.List;
import java.util.Map;

/**
 * 商户信息Service接口
 *
 * @author system
 * @version 1.0.0
 * @since 2025-01-11
 */
public interface IMerchantInfoService extends IService<MerchantInfo> {

    /**
     * 分页查询商户列表
     *
     * @param page    页码
     * @param size    每页大小
     * @param keyword 关键词搜索
     * @param status  商户状态
     * @return 分页结果
     */
    PageResult<MerchantInfo> getMerchantPage(Integer page, Integer size, String keyword, String status);

    /**
     * 获取所有商户列表
     *
     * @return 商户列表
     */
    List<MerchantInfo> getAllMerchants();

    /**
     * 根据ID获取商户详情
     *
     * @param id 商户ID
     * @return 商户详情
     */
    MerchantInfo getMerchantById(Long id);

    /**
     * 创建商户
     *
     * @param merchant 商户信息
     * @return 创建结果
     */
    boolean createMerchant(MerchantInfo merchant);

    /**
     * 更新商户
     *
     * @param merchant 商户信息
     * @return 更新结果
     */
    boolean updateMerchant(MerchantInfo merchant);

    /**
     * 删除商户
     *
     * @param id 商户ID
     * @return 删除结果
     */
    boolean deleteMerchant(Long id);

    /**
     * 批量删除商户
     *
     * @param ids 商户ID列表
     * @return 删除结果
     */
    boolean deleteMerchants(List<Long> ids);

    /**
     * 更新商户状态
     *
     * @param id     商户ID
     * @param status 状态
     * @return 更新结果
     */
    boolean updateMerchantStatus(Long id, Integer status);

    /**
     * 更新商户业务状态
     *
     * @param id            商户ID
     * @param merchantStatus 业务状态
     * @return 更新结果
     */
    boolean updateMerchantBusinessStatus(Long id, String merchantStatus);

    /**
     * 检查商户编码是否存在
     *
     * @param merchantCode 商户编码
     * @param excludeId    排除的ID
     * @return 是否存在
     */
    boolean checkMerchantCodeExists(String merchantCode, Long excludeId);

    /**
     * 根据业务状态获取商户列表
     *
     * @param merchantStatus 业务状态
     * @return 商户列表
     */
    List<MerchantInfo> getMerchantsByStatus(String merchantStatus);

    /**
     * 根据品牌ID获取商户列表
     *
     * @param brandId 品牌ID
     * @return 商户列表
     */
    List<MerchantInfo> getMerchantsByBrand(Long brandId);

    /**
     * 根据行业ID获取商户列表
     *
     * @param industryId 行业ID
     * @return 商户列表
     */
    List<MerchantInfo> getMerchantsByIndustry(Long industryId);

    /**
     * 获取商户统计信息
     *
     * @return 统计信息
     */
    Map<String, Object> getMerchantStatistics();

    /**
     * 批量更新商户状态
     *
     * @param merchantIds 商户ID数组
     * @param status      状态
     * @return 更新数量
     */
    int batchUpdateStatus(Long[] merchantIds, Integer status);

    /**
     * 获取商户关联的品牌ID列表
     *
     * @param merchantId 商户ID
     * @return 品牌ID列表
     */
    java.util.List<Long> getBrandIdsByMerchantId(Long merchantId);
}
