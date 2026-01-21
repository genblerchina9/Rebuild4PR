package com.mallmanagesystem.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.mallmanagesystem.common.BusinessException;
import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.entity.MerchantPlan;
import com.mallmanagesystem.mapper.MerchantPlanMapper;
import com.mallmanagesystem.service.IMerchantPlanService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 招商计划Service实现类
 *
 * @author system
 * @version 1.0.0
 * @since 2025-01-11
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MerchantPlanServiceImpl extends ServiceImpl<MerchantPlanMapper, MerchantPlan> implements IMerchantPlanService {

    private final MerchantPlanMapper merchantPlanMapper;

    @Override
    public PageResult<MerchantPlan> getPlanPage(Integer page, Integer size, String keyword, String planType, String approvalStatus) {
        try {
            LambdaQueryWrapper<MerchantPlan> queryWrapper = new LambdaQueryWrapper<>();
            queryWrapper.eq(MerchantPlan::getDeleted, 0);

            // 关键词搜索
            if (StringUtils.hasText(keyword)) {
                queryWrapper.and(wrapper -> wrapper
                        .like(MerchantPlan::getPlanName, keyword)
                        .or()
                        .like(MerchantPlan::getResponsiblePerson, keyword)
                        .or()
                        .like(MerchantPlan::getPlanDescription, keyword)
                );
            }

            // 计划类型过滤
            if (StringUtils.hasText(planType)) {
                queryWrapper.eq(MerchantPlan::getPlanType, planType);
            }

            // 审批状态过滤
            if (StringUtils.hasText(approvalStatus)) {
                queryWrapper.eq(MerchantPlan::getApprovalStatus, approvalStatus);
            }

            // 排序
            queryWrapper.orderByAsc(MerchantPlan::getSortOrder)
                    .orderByDesc(MerchantPlan::getCreateTime);

            // 分页查询
            IPage<MerchantPlan> pageInfo = new Page<>(page, size);
            pageInfo = this.page(pageInfo, queryWrapper);

            return PageResult.of(pageInfo.getRecords(), pageInfo.getTotal(), page, size);
        } catch (Exception e) {
            log.error("分页查询招商计划列表失败", e);
            throw BusinessException.systemError("查询招商计划列表失败");
        }
    }

    @Override
    public List<MerchantPlan> getAllPlans() {
        try {
            LambdaQueryWrapper<MerchantPlan> queryWrapper = new LambdaQueryWrapper<>();
            queryWrapper.eq(MerchantPlan::getDeleted, 0)
                    .orderByAsc(MerchantPlan::getSortOrder)
                    .orderByDesc(MerchantPlan::getCreateTime);

            return this.list(queryWrapper);
        } catch (Exception e) {
            log.error("获取所有招商计划列表失败", e);
            throw BusinessException.systemError("获取招商计划列表失败");
        }
    }

    @Override
    public MerchantPlan getPlanById(Long id) {
        try {
            if (id == null) {
                throw BusinessException.badRequest("计划ID不能为空");
            }

            MerchantPlan plan = this.getById(id);
            if (plan == null || plan.getDeleted() == 1) {
                throw BusinessException.notFound("招商计划不存在");
            }

            return plan;
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("根据ID获取招商计划详情失败, id: {}", id, e);
            throw BusinessException.systemError("获取招商计划详情失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean createPlan(MerchantPlan plan) {
        try {
            if (plan == null) {
                throw BusinessException.badRequest("招商计划信息不能为空");
            }

            // 验证必填字段
            if (!StringUtils.hasText(plan.getPlanName())) {
                throw BusinessException.badRequest("计划名称不能为空");
            }

            // 检查计划名称是否已存在
            if (checkPlanNameExists(plan.getPlanName(), null)) {
                throw BusinessException.badRequest("计划名称已存在");
            }

            // 设置默认值
            if (plan.getStatus() == null) {
                plan.setStatus(1);
            }
            if (plan.getSortOrder() == null) {
                plan.setSortOrder(0);
            }
            if (plan.getTargetRentRate() == null) {
                plan.setTargetRentRate(java.math.BigDecimal.ZERO);
            }
            if (plan.getTargetTotalIncome() == null) {
                plan.setTargetTotalIncome(java.math.BigDecimal.ZERO);
            }
            if (!StringUtils.hasText(plan.getPlanType())) {
                plan.setPlanType("ANNUAL");
            }
            if (!StringUtils.hasText(plan.getApprovalStatus())) {
                plan.setApprovalStatus("DRAFT");
            }

            return this.save(plan);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("创建招商计划失败", e);
            throw BusinessException.systemError("创建招商计划失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean updatePlan(MerchantPlan plan) {
        try {
            if (plan == null || plan.getId() == null) {
                throw BusinessException.badRequest("计划ID不能为空");
            }

            // 检查计划是否存在
            MerchantPlan existingPlan = getPlanById(plan.getId());
            if (existingPlan == null) {
                throw BusinessException.notFound("招商计划不存在");
            }

            // 验证必填字段
            if (!StringUtils.hasText(plan.getPlanName())) {
                throw BusinessException.badRequest("计划名称不能为空");
            }

            // 检查计划名称是否已存在（排除当前计划）
            if (!Objects.equals(existingPlan.getPlanName(), plan.getPlanName()) &&
                    checkPlanNameExists(plan.getPlanName(), plan.getId())) {
                throw BusinessException.badRequest("计划名称已存在");
            }

            // 保持不能修改的字段
            plan.setCreateBy(existingPlan.getCreateBy());
            plan.setCreateTime(existingPlan.getCreateTime());

            return this.updateById(plan);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("更新招商计划失败", e);
            throw BusinessException.systemError("更新招商计划失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deletePlan(Long id) {
        try {
            if (id == null) {
                throw BusinessException.badRequest("计划ID不能为空");
            }

            // 检查计划是否存在
            MerchantPlan plan = getPlanById(id);
            if (plan == null) {
                throw BusinessException.notFound("招商计划不存在");
            }

            // 逻辑删除
            plan.setDeleted(1);
            plan.setUpdateTime(LocalDateTime.now());
            return this.updateById(plan);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("删除招商计划失败, id: {}", id, e);
            throw BusinessException.systemError("删除招商计划失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deletePlans(List<Long> ids) {
        try {
            if (ids == null || ids.isEmpty()) {
                throw BusinessException.badRequest("计划ID列表不能为空");
            }

            boolean result = true;
            for (Long id : ids) {
                if (!deletePlan(id)) {
                    result = false;
                }
            }
            return result;
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("批量删除招商计划失败", e);
            throw BusinessException.systemError("批量删除招商计划失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean updatePlanStatus(Long id, Integer status) {
        try {
            if (id == null) {
                throw BusinessException.badRequest("计划ID不能为空");
            }
            if (status == null || (status != 0 && status != 1)) {
                throw BusinessException.badRequest("状态值无效");
            }

            // 检查计划是否存在
            MerchantPlan plan = getPlanById(id);
            if (plan == null) {
                throw BusinessException.notFound("招商计划不存在");
            }

            plan.setStatus(status);
            plan.setUpdateTime(LocalDateTime.now());
            return this.updateById(plan);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("更新招商计划状态失败, id: {}, status: {}", id, status, e);
            throw BusinessException.systemError("更新招商计划状态失败");
        }
    }

    @Override
    public boolean checkPlanNameExists(String planName, Long excludeId) {
        try {
            if (!StringUtils.hasText(planName)) {
                return false;
            }

            int count = merchantPlanMapper.checkPlanNameExists(planName, excludeId);
            return count > 0;
        } catch (Exception e) {
            log.error("检查计划名称是否存在失败, planName: {}, excludeId: {}", planName, excludeId, e);
            return false;
        }
    }

    @Override
    public List<MerchantPlan> getPlansByApprovalStatus(String approvalStatus) {
        try {
            if (!StringUtils.hasText(approvalStatus)) {
                throw BusinessException.badRequest("审批状态不能为空");
            }

            return merchantPlanMapper.selectPlansByApprovalStatus(approvalStatus);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("根据审批状态获取计划列表失败, approvalStatus: {}", approvalStatus, e);
            throw BusinessException.systemError("获取计划列表失败");
        }
    }

    @Override
    public List<MerchantPlan> getPlansByResponsiblePerson(String responsiblePerson) {
        try {
            if (!StringUtils.hasText(responsiblePerson)) {
                throw BusinessException.badRequest("负责人不能为空");
            }

            return merchantPlanMapper.selectPlansByResponsiblePerson(responsiblePerson);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("根据负责人获取计划列表失败, responsiblePerson: {}", responsiblePerson, e);
            throw BusinessException.systemError("获取计划列表失败");
        }
    }

    @Override
    public List<MerchantPlan> getActivePlans() {
        try {
            return merchantPlanMapper.selectActivePlans();
        } catch (Exception e) {
            log.error("获取执行中的计划列表失败", e);
            throw BusinessException.systemError("获取执行中计划列表失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean approvePlan(Long id, String approvalStatus, String approvalComments, String approver) {
        try {
            if (id == null) {
                throw BusinessException.badRequest("计划ID不能为空");
            }
            if (!StringUtils.hasText(approvalStatus)) {
                throw BusinessException.badRequest("审批状态不能为空");
            }
            if (!StringUtils.hasText(approver)) {
                throw BusinessException.badRequest("审批人不能为空");
            }

            // 检查计划是否存在
            MerchantPlan plan = getPlanById(id);
            if (plan == null) {
                throw BusinessException.notFound("招商计划不存在");
            }

            // 更新审批信息
            plan.setApprovalStatus(approvalStatus);
            plan.setApprover(approver);
            plan.setApprovalComments(approvalComments);
            plan.setApprovalDate(LocalDateTime.now());
            plan.setUpdateTime(LocalDateTime.now());

            return this.updateById(plan);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("审批招商计划失败, id: {}, approvalStatus: {}", id, approvalStatus, e);
            throw BusinessException.systemError("审批招商计划失败");
        }
    }

    @Override
    public Map<String, Object> getPlanStatistics() {
        try {
            Map<String, Object> statistics = new HashMap<>();

            // 总计划数量
            long totalPlans = this.count();
            statistics.put("totalPlans", totalPlans);

            // 正常状态的计划数量
            long activePlans = this.lambdaQuery()
                    .eq(MerchantPlan::getStatus, 1)
                    .eq(MerchantPlan::getDeleted, 0)
                    .count();
            statistics.put("activePlans", activePlans);

            // 停用状态的计划数量
            long inactivePlans = totalPlans - activePlans;
            statistics.put("inactivePlans", inactivePlans);

            // 审批状态统计
            List<MerchantPlan> plans = this.list();
            Map<String, Long> approvalStatusStatistics = new HashMap<>();
            for (MerchantPlan plan : plans) {
                if (StringUtils.hasText(plan.getApprovalStatus())) {
                    approvalStatusStatistics.merge(plan.getApprovalStatus(), 1L, Long::sum);
                }
            }
            statistics.put("approvalStatusStatistics", approvalStatusStatistics);

            // 计划类型统计
            Map<String, Long> typeStatistics = new HashMap<>();
            for (MerchantPlan plan : plans) {
                if (StringUtils.hasText(plan.getPlanType())) {
                    typeStatistics.merge(plan.getPlanType(), 1L, Long::sum);
                }
            }
            statistics.put("typeStatistics", typeStatistics);

            return statistics;
        } catch (Exception e) {
            log.error("获取招商计划统计信息失败", e);
            throw BusinessException.systemError("获取统计信息失败");
        }
    }
}
