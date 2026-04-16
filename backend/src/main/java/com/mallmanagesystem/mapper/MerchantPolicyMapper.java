package com.mallmanagesystem.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mallmanagesystem.entity.MerchantPolicy;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

/**
 * 招商政策Mapper接口
 *
 * @author system
 * @version 1.0.0
 * @since 2025-01-11
 */
@Mapper
public interface MerchantPolicyMapper extends BaseMapper<MerchantPolicy> {

    /**
     * 检查政策名称是否存在（同项目下不能有同名政策）
     *
     * @param policyName 政策名称
     * @param orgId      项目ID
     * @param excludeId  排除的ID（用于更新时检查）
     * @return 存在数量
     */
    int checkPolicyNameExists(@Param("policyName") String policyName, @Param("orgId") Long orgId, @Param("excludeId") Long excludeId);

    /**
     * 根据业态ID获取政策列表
     *
     * @param businessTypeId 业态ID
     * @return 政策列表
     */
    List<MerchantPolicy> selectPoliciesByBusinessTypeId(@Param("businessTypeId") Long businessTypeId);

    /**
     * 获取有效期内的政策列表
     *
     * @return 有效政策列表
     */
    List<MerchantPolicy> selectEffectivePolicies();

    /**
     * 查询可用资源列表（排除已绑定到当前大政策的）
     *
     * @param parentPolicyId 大政策ID
     * @return 可用资源列表
     */
    List<Map<String, Object>> selectAvailableAssets(@Param("parentPolicyId") Long parentPolicyId,
                                                      @Param("buildingId") Long buildingId,
                                                      @Param("floorId") Long floorId,
                                                      @Param("shopType") String shopType);
}
