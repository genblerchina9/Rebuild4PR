package com.mallmanagesystem.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.mallmanagesystem.common.BusinessException;
import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.entity.MerchantPolicy;
import com.mallmanagesystem.mapper.MerchantPolicyMapper;
import com.mallmanagesystem.service.IMerchantPolicyService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 招商政策Service实现类
 *
 * @author system
 * @version 1.0.0
 * @since 2025-01-11
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MerchantPolicyServiceImpl extends ServiceImpl<MerchantPolicyMapper, MerchantPolicy> implements IMerchantPolicyService {

    private final MerchantPolicyMapper merchantPolicyMapper;

    @Override
    public PageResult<MerchantPolicy> getPolicyPage(Integer page, Integer size, String keyword, String policyType, Long businessTypeId) {
        try {
            LambdaQueryWrapper<MerchantPolicy> queryWrapper = new LambdaQueryWrapper<>();
            queryWrapper.eq(MerchantPolicy::getDeleted, 0);

            // 关键词搜索
            if (StringUtils.hasText(keyword)) {
                queryWrapper.and(wrapper -> wrapper
                        .like(MerchantPolicy::getPolicyName, keyword)
                        .or()
                        .like(MerchantPolicy::getLayoutRequirements, keyword)
                );
            }

            // 政策类型过滤
            if (StringUtils.hasText(policyType)) {
                queryWrapper.eq(MerchantPolicy::getPolicyType, policyType);
            }

            // 业态ID过滤
            if (businessTypeId != null) {
                queryWrapper.eq(MerchantPolicy::getBusinessTypeId, businessTypeId);
            }

            // 排序
            queryWrapper.orderByAsc(MerchantPolicy::getSortOrder)
                    .orderByDesc(MerchantPolicy::getCreateTime);

            // 分页查询
            IPage<MerchantPolicy> pageInfo = new Page<>(page, size);
            pageInfo = this.page(pageInfo, queryWrapper);

            return PageResult.of(pageInfo.getRecords(), pageInfo.getTotal(), page, size);
        } catch (Exception e) {
            log.error("分页查询招商政策列表失败", e);
            throw BusinessException.systemError("查询招商政策列表失败");
        }
    }

    @Override
    public List<MerchantPolicy> getAllPolicies() {
        try {
            LambdaQueryWrapper<MerchantPolicy> queryWrapper = new LambdaQueryWrapper<>();
            queryWrapper.eq(MerchantPolicy::getDeleted, 0)
                    .orderByAsc(MerchantPolicy::getSortOrder)
                    .orderByDesc(MerchantPolicy::getCreateTime);

            return this.list(queryWrapper);
        } catch (Exception e) {
            log.error("获取所有招商政策列表失败", e);
            throw BusinessException.systemError("获取招商政策列表失败");
        }
    }

    @Override
    public MerchantPolicy getPolicyById(Long id) {
        try {
            if (id == null) {
                throw BusinessException.badRequest("政策ID不能为空");
            }

            MerchantPolicy policy = this.getById(id);
            if (policy == null || policy.getDeleted() == 1) {
                throw BusinessException.notFound("招商政策不存在");
            }

            return policy;
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("根据ID获取招商政策详情失败, id: {}", id, e);
            throw BusinessException.systemError("获取招商政策详情失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean createPolicy(MerchantPolicy policy) {
        try {
            if (policy == null) {
                throw BusinessException.badRequest("招商政策信息不能为空");
            }

            // 验证必填字段
            if (!StringUtils.hasText(policy.getPolicyName())) {
                throw BusinessException.badRequest("政策名称不能为空");
            }
            if (policy.getBusinessTypeId() == null) {
                throw BusinessException.badRequest("业态ID不能为空");
            }

            // 检查政策名称是否已存在
            if (checkPolicyNameExists(policy.getPolicyName(), null)) {
                throw BusinessException.badRequest("政策名称已存在");
            }

            // 设置默认值
            if (policy.getStatus() == null) {
                policy.setStatus(1);
            }
            if (policy.getSortOrder() == null) {
                policy.setSortOrder(0);
            }
            if (policy.getMinRent() == null) {
                policy.setMinRent(java.math.BigDecimal.ZERO);
            }
            if (policy.getStandardRent() == null) {
                policy.setStandardRent(java.math.BigDecimal.ZERO);
            }
            if (policy.getMaxRent() == null) {
                policy.setMaxRent(java.math.BigDecimal.ZERO);
            }
            if (policy.getManagementFee() == null) {
                policy.setManagementFee(java.math.BigDecimal.ZERO);
            }
            if (policy.getRentFreePeriod() == null) {
                policy.setRentFreePeriod(0);
            }
            if (policy.getDecorationPeriod() == null) {
                policy.setDecorationPeriod(0);
            }
            if (policy.getDepositMonths() == null) {
                policy.setDepositMonths(3);
            }
            if (!StringUtils.hasText(policy.getPolicyType())) {
                policy.setPolicyType("RENT");
            }
            if (!StringUtils.hasText(policy.getPaymentMethod())) {
                policy.setPaymentMethod("MONTHLY");
            }

            return this.save(policy);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("创建招商政策失败", e);
            throw BusinessException.systemError("创建招商政策失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean updatePolicy(MerchantPolicy policy) {
        try {
            if (policy == null || policy.getId() == null) {
                throw BusinessException.badRequest("政策ID不能为空");
            }

            // 检查政策是否存在
            MerchantPolicy existingPolicy = getPolicyById(policy.getId());
            if (existingPolicy == null) {
                throw BusinessException.notFound("招商政策不存在");
            }

            // 验证必填字段
            if (!StringUtils.hasText(policy.getPolicyName())) {
                throw BusinessException.badRequest("政策名称不能为空");
            }
            if (policy.getBusinessTypeId() == null) {
                throw BusinessException.badRequest("业态ID不能为空");
            }

            // 检查政策名称是否已存在（排除当前政策）
            if (!Objects.equals(existingPolicy.getPolicyName(), policy.getPolicyName()) &&
                    checkPolicyNameExists(policy.getPolicyName(), policy.getId())) {
                throw BusinessException.badRequest("政策名称已存在");
            }

            // 保持不能修改的字段
            policy.setCreateBy(existingPolicy.getCreateBy());
            policy.setCreateTime(existingPolicy.getCreateTime());

            return this.updateById(policy);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("更新招商政策失败", e);
            throw BusinessException.systemError("更新招商政策失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deletePolicy(Long id) {
        try {
            if (id == null) {
                throw BusinessException.badRequest("政策ID不能为空");
            }

            // 检查政策是否存在
            MerchantPolicy policy = getPolicyById(id);
            if (policy == null) {
                throw BusinessException.notFound("招商政策不存在");
            }

            // 逻辑删除
            policy.setDeleted(1);
            policy.setUpdateTime(java.time.LocalDateTime.now());
            return this.updateById(policy);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("删除招商政策失败, id: {}", id, e);
            throw BusinessException.systemError("删除招商政策失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deletePolicies(List<Long> ids) {
        try {
            if (ids == null || ids.isEmpty()) {
                throw BusinessException.badRequest("政策ID列表不能为空");
            }

            boolean result = true;
            for (Long id : ids) {
                if (!deletePolicy(id)) {
                    result = false;
                }
            }
            return result;
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("批量删除招商政策失败", e);
            throw BusinessException.systemError("批量删除招商政策失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean updatePolicyStatus(Long id, Integer status) {
        try {
            if (id == null) {
                throw BusinessException.badRequest("政策ID不能为空");
            }
            if (status == null || (status != 0 && status != 1)) {
                throw BusinessException.badRequest("状态值无效");
            }

            // 检查政策是否存在
            MerchantPolicy policy = getPolicyById(id);
            if (policy == null) {
                throw BusinessException.notFound("招商政策不存在");
            }

            policy.setStatus(status);
            policy.setUpdateTime(java.time.LocalDateTime.now());
            return this.updateById(policy);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("更新招商政策状态失败, id: {}, status: {}", id, status, e);
            throw BusinessException.systemError("更新招商政策状态失败");
        }
    }

    @Override
    public boolean checkPolicyNameExists(String policyName, Long excludeId) {
        try {
            if (!StringUtils.hasText(policyName)) {
                return false;
            }

            int count = merchantPolicyMapper.checkPolicyNameExists(policyName, excludeId);
            return count > 0;
        } catch (Exception e) {
            log.error("检查政策名称是否存在失败, policyName: {}, excludeId: {}", policyName, excludeId, e);
            return false;
        }
    }

    @Override
    public List<MerchantPolicy> getPoliciesByBusinessTypeId(Long businessTypeId) {
        try {
            if (businessTypeId == null) {
                throw BusinessException.badRequest("业态ID不能为空");
            }

            return merchantPolicyMapper.selectPoliciesByBusinessTypeId(businessTypeId);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("根据业态ID获取政策列表失败, businessTypeId: {}", businessTypeId, e);
            throw BusinessException.systemError("获取政策列表失败");
        }
    }

    @Override
    public List<MerchantPolicy> getEffectivePolicies() {
        try {
            return merchantPolicyMapper.selectEffectivePolicies();
        } catch (Exception e) {
            log.error("获取有效期内的政策列表失败", e);
            throw BusinessException.systemError("获取有效政策列表失败");
        }
    }

    @Override
    public List<MerchantPolicy> getPoliciesByType(String policyType) {
        try {
            if (!StringUtils.hasText(policyType)) {
                throw BusinessException.badRequest("政策类型不能为空");
            }

            LambdaQueryWrapper<MerchantPolicy> queryWrapper = new LambdaQueryWrapper<>();
            queryWrapper.eq(MerchantPolicy::getDeleted, 0)
                    .eq(MerchantPolicy::getPolicyType, policyType)
                    .orderByAsc(MerchantPolicy::getSortOrder)
                    .orderByDesc(MerchantPolicy::getCreateTime);

            return this.list(queryWrapper);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("根据政策类型获取政策列表失败, policyType: {}", policyType, e);
            throw BusinessException.systemError("获取政策列表失败");
        }
    }

    @Override
    public Map<String, Object> getPolicyStatistics() {
        try {
            Map<String, Object> statistics = new HashMap<>();

            // 总政策数量
            long totalPolicies = this.count();
            statistics.put("totalPolicies", totalPolicies);

            // 正常状态的政策数量
            long activePolicies = this.lambdaQuery()
                    .eq(MerchantPolicy::getStatus, 1)
                    .eq(MerchantPolicy::getDeleted, 0)
                    .count();
            statistics.put("activePolicies", activePolicies);

            // 停用状态的政策数量
            long inactivePolicies = totalPolicies - activePolicies;
            statistics.put("inactivePolicies", inactivePolicies);

            // 政策类型统计
            List<MerchantPolicy> policies = this.list();
            Map<String, Long> typeStatistics = new HashMap<>();
            for (MerchantPolicy policy : policies) {
                if (StringUtils.hasText(policy.getPolicyType())) {
                    typeStatistics.merge(policy.getPolicyType(), 1L, Long::sum);
                }
            }
            statistics.put("typeStatistics", typeStatistics);

            // 当前有效的政策数量（在有效期内）
            LocalDate now = LocalDate.now();
            long effectiveCount = policies.stream()
                    .filter(p -> p.getDeleted() == 0 && p.getStatus() == 1)
                    .filter(p -> (p.getEffectiveDate() == null || !p.getEffectiveDate().isAfter(now)))
                    .filter(p -> (p.getExpiryDate() == null || !p.getExpiryDate().isBefore(now)))
                    .count();
            statistics.put("effectiveCount", effectiveCount);

            return statistics;
        } catch (Exception e) {
            log.error("获取招商政策统计信息失败", e);
            throw BusinessException.systemError("获取统计信息失败");
        }
    }
}
