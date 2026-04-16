package com.mallmanagesystem.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.entity.MerchantPolicy;

import java.util.List;
import java.util.Map;

/**
 * 招商政策Service接口
 *
 * @author system
 * @version 1.0.0
 * @since 2025-01-11
 */
public interface IMerchantPolicyService extends IService<MerchantPolicy> {

    /**
     * 分页查询招商政策列表（支持大政策/资源政策）
     *
     * @param page          页码
     * @param size          每页大小
     * @param keyword       关键词搜索
     * @param policyType    政策类型
     * @param businessTypeId 业态ID
     * @param assetTypeId   资源类型ID
     * @param policyLevel   政策层级：0=大政策 1=资源政策
     * @param year          年度
     * @return 分页结果
     */
    PageResult<MerchantPolicy> getPolicyPage(Integer page, Integer size, String keyword, String policyType, Long businessTypeId, Long assetTypeId, Integer policyLevel, Integer year);

    /**
     * 获取所有招商政策列表
     *
     * @return 政策列表
     */
    List<MerchantPolicy> getAllPolicies();

    /**
     * 根据ID获取招商政策详情
     *
     * @param id 政策ID
     * @return 政策详情
     */
    MerchantPolicy getPolicyById(Long id);

    /**
     * 创建招商政策
     *
     * @param policy 政策信息
     * @return 创建结果
     */
    boolean createPolicy(MerchantPolicy policy);

    /**
     * 更新招商政策
     *
     * @param policy 政策信息
     * @return 更新结果
     */
    boolean updatePolicy(MerchantPolicy policy);

    /**
     * 删除招商政策
     *
     * @param id 政策ID
     * @return 删除结果
     */
    boolean deletePolicy(Long id);

    /**
     * 批量删除招商政策
     *
     * @param ids 政策ID列表
     * @return 删除结果
     */
    boolean deletePolicies(List<Long> ids);

    /**
     * 更新招商政策状态
     *
     * @param id     政策ID
     * @param status 状态
     * @return 更新结果
     */
    boolean updatePolicyStatus(Long id, Integer status);

    /**
     * 检查政策名称是否存在
     *
     * @param policyName 政策名称
     * @param excludeId  排除的ID（用于更新时检查）
     * @return 是否存在
     */
    boolean checkPolicyNameExists(String policyName, Long excludeId);

    /**
     * 根据业态ID获取政策列表
     *
     * @param businessTypeId 业态ID
     * @return 政策列表
     */
    List<MerchantPolicy> getPoliciesByBusinessTypeId(Long businessTypeId);

    /**
     * 获取有效期内的政策列表
     *
     * @return 有效政策列表
     */
    List<MerchantPolicy> getEffectivePolicies();

    /**
     * 根据政策类型获取政策列表
     *
     * @param policyType 政策类型
     * @return 政策列表
     */
    List<MerchantPolicy> getPoliciesByType(String policyType);

    /**
     * 获取招商政策统计信息
     *
     * @return 统计信息
     */
    Map<String, Object> getPolicyStatistics();

    /**
     * 获取当前组织下启用的大政策列表
     *
     * @return 启用的大政策列表
     */
    List<MerchantPolicy> getActivePolicies();

    /**
     * 查询大政策下的资源政策列表
     *
     * @param parentPolicyId 大政策ID
     * @param keyword        关键词搜索
     * @return 资源政策列表
     */
    List<MerchantPolicy> getAssetPolicies(Long parentPolicyId, String keyword);

    /**
     * 从大政策快照创建资源政策
     *
     * @param parentPolicyId 大政策ID
     * @param assetId        资源ID
     * @return 创建的资源政策
     */
    MerchantPolicy createAssetPolicy(Long parentPolicyId, Long assetId);

    /**
     * 批量为多个资源创建政策
     *
     * @param parentPolicyId 大政策ID
     * @param assetIds       资源ID列表
     * @return 创建数量
     */
    int batchCreateAssetPolicies(Long parentPolicyId, List<Long> assetIds);

    /**
     * 查询可用资源列表（排除已绑定的）
     *
     * @param parentPolicyId 大政策ID
     * @param assetTypeId    资源类型ID
     * @return 可用资源列表
     */
    List<Map<String, Object>> getAvailableAssets(Long parentPolicyId, Long assetTypeId,
                                                  Long buildingId, Long floorId, String shopType);
}
