package com.mallmanagesystem.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mallmanagesystem.entity.MerchantPlan;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 招商计划Mapper接口
 *
 * @author system
 * @version 1.0.0
 * @since 2025-01-11
 */
@Mapper
public interface MerchantPlanMapper extends BaseMapper<MerchantPlan> {

    /**
     * 检查计划名称是否存在
     *
     * @param planName  计划名称
     * @param excludeId 排除的ID（用于更新时检查）
     * @return 存在数量
     */
    int checkPlanNameExists(@Param("planName") String planName, @Param("excludeId") Long excludeId);

    /**
     * 根据审批状态获取计划列表
     *
     * @param approvalStatus 审批状态
     * @return 计划列表
     */
    List<MerchantPlan> selectPlansByApprovalStatus(@Param("approvalStatus") String approvalStatus);

    /**
     * 根据负责人获取计划列表
     *
     * @param responsiblePerson 负责人
     * @return 计划列表
     */
    List<MerchantPlan> selectPlansByResponsiblePerson(@Param("responsiblePerson") String responsiblePerson);

    /**
     * 获取执行中的计划列表
     *
     * @return 执行中的计划列表
     */
    List<MerchantPlan> selectActivePlans();
}
