package com.mallmanagesystem.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.mallmanagesystem.common.BusinessException;
import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.entity.AssetShop;
import com.mallmanagesystem.entity.MerchantPolicy;
import com.mallmanagesystem.entity.BaseAssetType;
import com.mallmanagesystem.entity.AssetFloor;
import com.mallmanagesystem.entity.AssetBuilding;
import com.mallmanagesystem.mapper.AssetShopMapper;
import com.mallmanagesystem.mapper.AssetFloorMapper;
import com.mallmanagesystem.mapper.AssetBuildingMapper;
import com.mallmanagesystem.mapper.MerchantPolicyMapper;
import com.mallmanagesystem.service.IBaseAssetTypeService;
import com.mallmanagesystem.service.IMerchantPolicyService;
import com.mallmanagesystem.util.DataScopeHelper;
import com.mallmanagesystem.util.SecurityUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 招商政策Service实现类
 *
 * @author system
 * @version 2.0.0 - 大政策+资源政策重构
 * @since 2025-01-11
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MerchantPolicyServiceImpl extends ServiceImpl<MerchantPolicyMapper, MerchantPolicy> implements IMerchantPolicyService {

    private final MerchantPolicyMapper merchantPolicyMapper;
    private final IBaseAssetTypeService baseAssetTypeService;
    private final AssetShopMapper assetShopMapper;
    private final AssetFloorMapper assetFloorMapper;
    private final AssetBuildingMapper assetBuildingMapper;
    private final DataScopeHelper dataScopeHelper;

    @Override
    public PageResult<MerchantPolicy> getPolicyPage(Integer page, Integer size, String keyword, String policyType, Long businessTypeId, Long assetTypeId, Integer policyLevel, Integer year) {
        try {
            LambdaQueryWrapper<MerchantPolicy> queryWrapper = new LambdaQueryWrapper<>();
            queryWrapper.eq(MerchantPolicy::getDeleted, 0);

            // 政策层级过滤（默认查大政策）
            int level = (policyLevel != null) ? policyLevel : 0;
            queryWrapper.eq(MerchantPolicy::getPolicyLevel, level);

            // 数据权限：组织维度过滤（替换原手动 SecurityUtils.getCurrentOrgId()）
            DataScopeHelper.DataScopeContext ctx = dataScopeHelper.resolveContext(
                    SecurityUtils.getCurrentUserId(),
                    SecurityUtils.getCurrentDeptId(),
                    SecurityUtils.getCurrentOrgId(),
                    SecurityUtils.getCurrentOrgLevel());
            if (ctx.getOrgLevel() != null && ctx.getOrgLevel() != 1 && ctx.getOrgId() != null) {
                queryWrapper.eq(MerchantPolicy::getOrgId, ctx.getOrgId());
            }

            // 年度过滤
            if (year != null) {
                queryWrapper.eq(MerchantPolicy::getYear, year);
            }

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

            // 资源类型ID过滤
            if (assetTypeId != null) {
                queryWrapper.eq(MerchantPolicy::getAssetTypeId, assetTypeId);
            }

            // 排序
            queryWrapper.orderByAsc(MerchantPolicy::getSortOrder)
                    .orderByDesc(MerchantPolicy::getCreateTime);

            // 分页查询
            IPage<MerchantPolicy> pageInfo = new Page<>(page, size);
            pageInfo = this.page(pageInfo, queryWrapper);

            // 填充资源类型名称
            List<MerchantPolicy> records = pageInfo.getRecords();
            fillAssetTypeName(records);

            return PageResult.of(records, pageInfo.getTotal(), page, size);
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

            // 填充资源类型名称
            fillAssetTypeName(policy);

            // 资源政策填充资源物理信息
            if (policy.getPolicyLevel() != null && policy.getPolicyLevel() == 1) {
                fillAssetInfo(Collections.singletonList(policy));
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

            // 自动注入 orgId
            if (policy.getOrgId() == null) {
                Long currentOrgId = SecurityUtils.getCurrentOrgId();
                if (currentOrgId != null) {
                    policy.setOrgId(currentOrgId);
                }
            }

            // 默认为大政策
            if (policy.getPolicyLevel() == null) {
                policy.setPolicyLevel(0);
            }

            // 检查政策名称是否已存在（同项目下）
            if (checkPolicyNameExists(policy.getPolicyName(), policy.getOrgId(), null)) {
                throw BusinessException.badRequest("政策名称已存在");
            }

            // 设置默认值
            if (policy.getStatus() == null) {
                policy.setStatus(1);
            }
            if (policy.getSortOrder() == null) {
                policy.setSortOrder(0);
            }
            if (!StringUtils.hasText(policy.getPolicyType())) {
                policy.setPolicyType("RENT");
            }

            return this.save(policy);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("创建招商政策失败", e);
            throw BusinessException.systemError("创建招商政策失败: " + e.getMessage());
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

            // 检查政策名称是否已存在（同项目下，排除当前政策）
            if (!Objects.equals(existingPolicy.getPolicyName(), policy.getPolicyName()) &&
                    checkPolicyNameExists(policy.getPolicyName(), existingPolicy.getOrgId(), policy.getId())) {
                throw BusinessException.badRequest("政策名称已存在");
            }

            // 保持不能修改的字段
            policy.setCreateBy(existingPolicy.getCreateBy());
            policy.setCreateTime(existingPolicy.getCreateTime());
            policy.setOrgId(existingPolicy.getOrgId());
            policy.setPolicyLevel(existingPolicy.getPolicyLevel());
            policy.setParentPolicyId(existingPolicy.getParentPolicyId());
            policy.setAssetId(existingPolicy.getAssetId());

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

            // 如果是大政策，同时删除其下所有资源政策
            if (policy.getPolicyLevel() != null && policy.getPolicyLevel() == 0) {
                LambdaQueryWrapper<MerchantPolicy> childWrapper = new LambdaQueryWrapper<>();
                childWrapper.eq(MerchantPolicy::getParentPolicyId, id);
                this.remove(childWrapper);
            }

            // 逻辑删除（使用 removeById，MyBatis-Plus 会自动执行 UPDATE SET deleted=1）
            return this.removeById(id);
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
            policy.setUpdateTime(LocalDateTime.now());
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
        return checkPolicyNameExists(policyName, null, excludeId);
    }

    /**
     * 检查政策名称是否存在（同项目下）
     */
    public boolean checkPolicyNameExists(String policyName, Long orgId, Long excludeId) {
        try {
            if (!StringUtils.hasText(policyName)) {
                return false;
            }

            int count = merchantPolicyMapper.checkPolicyNameExists(policyName, orgId, excludeId);
            return count > 0;
        } catch (Exception e) {
            log.error("检查政策名称是否存在失败, policyName: {}, orgId: {}, excludeId: {}", policyName, orgId, excludeId, e);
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

    @Override
    public List<MerchantPolicy> getActivePolicies() {
        try {
            LambdaQueryWrapper<MerchantPolicy> qw = new LambdaQueryWrapper<>();
            qw.eq(MerchantPolicy::getDeleted, 0)
              .eq(MerchantPolicy::getStatus, 1)
              .eq(MerchantPolicy::getPolicyLevel, 0);

            // 数据权限：组织维度过滤
            DataScopeHelper.DataScopeContext ctx = dataScopeHelper.resolveContext(
                    SecurityUtils.getCurrentUserId(),
                    SecurityUtils.getCurrentDeptId(),
                    SecurityUtils.getCurrentOrgId(),
                    SecurityUtils.getCurrentOrgLevel());
            if (ctx.getOrgLevel() != null && ctx.getOrgLevel() != 1 && ctx.getOrgId() != null) {
                qw.eq(MerchantPolicy::getOrgId, ctx.getOrgId());
            }

            qw.orderByDesc(MerchantPolicy::getCreateTime);
            return this.list(qw);
        } catch (Exception e) {
            log.error("获取启用的大政策列表失败", e);
            throw BusinessException.systemError("获取启用的大政策列表失败");
        }
    }

    // ========== 资源政策相关 ==========

    @Override
    public List<MerchantPolicy> getAssetPolicies(Long parentPolicyId, String keyword) {
        try {
            if (parentPolicyId == null) {
                throw BusinessException.badRequest("大政策ID不能为空");
            }

            LambdaQueryWrapper<MerchantPolicy> queryWrapper = new LambdaQueryWrapper<>();
            queryWrapper.eq(MerchantPolicy::getDeleted, 0)
                    .eq(MerchantPolicy::getPolicyLevel, 1)
                    .eq(MerchantPolicy::getParentPolicyId, parentPolicyId);

            if (StringUtils.hasText(keyword)) {
                queryWrapper.and(wrapper -> wrapper
                        .like(MerchantPolicy::getPolicyName, keyword)
                );
            }

            queryWrapper.orderByAsc(MerchantPolicy::getSortOrder)
                    .orderByDesc(MerchantPolicy::getCreateTime);

            List<MerchantPolicy> list = this.list(queryWrapper);

            // 填充资源信息
            fillAssetInfo(list);
            fillAssetTypeName(list);

            return list;
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("查询资源政策列表失败, parentPolicyId: {}", parentPolicyId, e);
            throw BusinessException.systemError("查询资源政策列表失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public MerchantPolicy createAssetPolicy(Long parentPolicyId, Long assetId) {
        try {
            if (parentPolicyId == null) {
                throw BusinessException.badRequest("大政策ID不能为空");
            }
            if (assetId == null) {
                throw BusinessException.badRequest("资源ID不能为空");
            }

            // 获取大政策
            MerchantPolicy parentPolicy = getPolicyById(parentPolicyId);
            if (parentPolicy == null) {
                throw BusinessException.notFound("大政策不存在");
            }
            if (parentPolicy.getPolicyLevel() != null && parentPolicy.getPolicyLevel() != 0) {
                throw BusinessException.badRequest("只能从大政策创建资源政策");
            }

            // 检查是否已存在
            LambdaQueryWrapper<MerchantPolicy> existWrapper = new LambdaQueryWrapper<>();
            existWrapper.eq(MerchantPolicy::getParentPolicyId, parentPolicyId)
                    .eq(MerchantPolicy::getAssetId, assetId)
                    .eq(MerchantPolicy::getDeleted, 0);
            if (this.count(existWrapper) > 0) {
                throw BusinessException.badRequest("该资源已存在对应的资源政策");
            }

            // 获取资源信息
            AssetShop asset = assetShopMapper.selectById(assetId);
            if (asset == null) {
                throw BusinessException.notFound("资源不存在");
            }

            // 快照复制大政策的所有策略字段值
            MerchantPolicy assetPolicy = new MerchantPolicy();
            copyPolicyFields(parentPolicy, assetPolicy);

            // 设置资源政策特有字段
            assetPolicy.setId(null);
            assetPolicy.setPolicyLevel(1);
            assetPolicy.setParentPolicyId(parentPolicyId);
            assetPolicy.setAssetId(assetId);
            assetPolicy.setOrgId(parentPolicy.getOrgId());
            assetPolicy.setYear(parentPolicy.getYear());
            assetPolicy.setPolicyName(parentPolicy.getPolicyName() + "-" + asset.getShopCode());
            assetPolicy.setStatus(1);
            assetPolicy.setCreateTime(null);
            assetPolicy.setUpdateTime(null);
            assetPolicy.setCreateBy(null);
            assetPolicy.setUpdateBy(null);

            this.save(assetPolicy);

            // 同步更新铺位的 policy_id，确保工作台能通过 asset_shop.policy_id 查到关联政策
            asset.setPolicyId(assetPolicy.getId());
            assetShopMapper.updateById(asset);

            return assetPolicy;
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("创建资源政策失败, parentPolicyId: {}, assetId: {}", parentPolicyId, assetId, e);
            throw BusinessException.systemError("创建资源政策失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int batchCreateAssetPolicies(Long parentPolicyId, List<Long> assetIds) {
        try {
            if (parentPolicyId == null) {
                throw BusinessException.badRequest("大政策ID不能为空");
            }
            if (assetIds == null || assetIds.isEmpty()) {
                throw BusinessException.badRequest("资源ID列表不能为空");
            }

            int count = 0;
            for (Long assetId : assetIds) {
                try {
                    createAssetPolicy(parentPolicyId, assetId);
                    count++;
                } catch (BusinessException e) {
                    log.warn("批量创建资源政策: 资源 {} 跳过 - {}", assetId, e.getMessage());
                }
            }
            return count;
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("批量创建资源政策失败, parentPolicyId: {}", parentPolicyId, e);
            throw BusinessException.systemError("批量创建资源政策失败");
        }
    }

    @Override
    public List<Map<String, Object>> getAvailableAssets(Long parentPolicyId, Long assetTypeId,
                                                         Long buildingId, Long floorId, String shopType) {
        try {
            if (parentPolicyId == null) {
                throw BusinessException.badRequest("大政策ID不能为空");
            }
            return merchantPolicyMapper.selectAvailableAssets(parentPolicyId, buildingId, floorId, shopType);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("查询可用资源列表失败, parentPolicyId: {}", parentPolicyId, e);
            throw BusinessException.systemError("查询可用资源列表失败");
        }
    }

    // ========== 私有方法 ==========

    /**
     * 从大政策复制策略字段到资源政策
     */
    private void copyPolicyFields(MerchantPolicy source, MerchantPolicy target) {
        target.setPolicyType(source.getPolicyType());
        target.setBusinessTypeId(source.getBusinessTypeId());
        target.setAssetTypeId(source.getAssetTypeId());
        target.setMinRent(source.getMinRent());
        target.setStandardRent(source.getStandardRent());
        target.setMaxRent(source.getMaxRent());
        target.setRentCalculation(source.getRentCalculation());
        target.setCommissionRate(source.getCommissionRate());
        target.setGuaranteedAmount(source.getGuaranteedAmount());
        target.setExcessThreshold(source.getExcessThreshold());
        target.setAnnualIncreaseRate(source.getAnnualIncreaseRate());
        target.setIncreaseCycle(source.getIncreaseCycle());
        target.setMinLeaseYears(source.getMinLeaseYears());
        target.setMaxLeaseYears(source.getMaxLeaseYears());
        target.setOperationFreePeriod(source.getOperationFreePeriod());
        target.setDecorationSubsidy(source.getDecorationSubsidy());
        target.setPromotionFund(source.getPromotionFund());
        target.setFloorCoefficient(source.getFloorCoefficient());
        target.setPositionCoefficient(source.getPositionCoefficient());
        target.setRentAreaType(source.getRentAreaType());
        target.setBrandLevelRequirement(source.getBrandLevelRequirement());
        target.setMinTurnover(source.getMinTurnover());
        target.setMinEfficiency(source.getMinEfficiency());
        target.setExclusivityClause(source.getExclusivityClause());
        target.setOperationHours(source.getOperationHours());
        target.setBillingCycle(source.getBillingCycle());
        target.setMinRentalPeriod(source.getMinRentalPeriod());
        target.setMaxRentalPeriod(source.getMaxRentalPeriod());
        target.setExtAttributes(source.getExtAttributes());
        target.setManagementFee(source.getManagementFee());
        target.setRentFreePeriod(source.getRentFreePeriod());
        target.setDecorationPeriod(source.getDecorationPeriod());
        target.setDepositMonths(source.getDepositMonths());
        target.setPaymentMethod(source.getPaymentMethod());
        target.setPreferredBrands(source.getPreferredBrands());
        target.setAlternativeBrands(source.getAlternativeBrands());
        target.setLayoutRequirements(source.getLayoutRequirements());
        target.setOtherConditions(source.getOtherConditions());
        target.setEffectiveDate(source.getEffectiveDate());
        target.setExpiryDate(source.getExpiryDate());
        target.setSortOrder(source.getSortOrder());
        target.setRemark(source.getRemark());
    }

    /**
     * 填充资源信息（编号+名称+面积+楼层+楼栋+类型+状态）
     */
    private void fillAssetInfo(List<MerchantPolicy> policies) {
        if (policies == null || policies.isEmpty()) return;

        List<Long> assetIds = policies.stream()
                .map(MerchantPolicy::getAssetId)
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());

        if (assetIds.isEmpty()) return;

        try {
            // 1. 批量查 AssetShop
            List<AssetShop> assets = assetShopMapper.selectBatchIds(assetIds);
            Map<Long, AssetShop> assetMap = assets.stream()
                    .collect(Collectors.toMap(AssetShop::getId, a -> a));

            // 2. 收集 floorId → 批量查 asset_floor
            Set<Long> floorIds = assets.stream()
                    .map(AssetShop::getFloorId)
                    .filter(Objects::nonNull)
                    .collect(Collectors.toSet());
            Map<Long, AssetFloor> floorMap = new HashMap<>();
            if (!floorIds.isEmpty()) {
                List<AssetFloor> floors = assetFloorMapper.selectBatchIds(floorIds);
                floorMap = floors.stream()
                        .collect(Collectors.toMap(AssetFloor::getId, f -> f));
            }

            // 3. 收集 buildingId → 批量查 asset_building
            Set<Long> buildingIds = assets.stream()
                    .map(AssetShop::getBuildingId)
                    .filter(Objects::nonNull)
                    .collect(Collectors.toSet());
            // 楼层也可能有 buildingId
            for (AssetFloor floor : floorMap.values()) {
                if (floor.getBuildingId() != null) {
                    buildingIds.add(floor.getBuildingId());
                }
            }
            Map<Long, AssetBuilding> buildingMap = new HashMap<>();
            if (!buildingIds.isEmpty()) {
                List<AssetBuilding> buildings = assetBuildingMapper.selectBatchIds(buildingIds);
                buildingMap = buildings.stream()
                        .collect(Collectors.toMap(AssetBuilding::getId, b -> b));
            }

            // 4. 填充到 MerchantPolicy
            for (MerchantPolicy policy : policies) {
                if (policy.getAssetId() != null) {
                    AssetShop asset = assetMap.get(policy.getAssetId());
                    if (asset != null) {
                        policy.setAssetInfo(asset.getShopCode() + " " + (asset.getShopName() != null ? asset.getShopName() : ""));
                        policy.setAssetArea(asset.getArea());
                        policy.setAssetShopType(asset.getShopType());
                        policy.setAssetStatus(asset.getStatus());

                        // 楼层名称
                        if (asset.getFloorId() != null) {
                            AssetFloor floor = floorMap.get(asset.getFloorId());
                            if (floor != null) {
                                policy.setAssetFloorName(floor.getFloorName());
                                // 如果铺位没有 buildingId，从楼层取
                                if (asset.getBuildingId() == null && floor.getBuildingId() != null) {
                                    AssetBuilding building = buildingMap.get(floor.getBuildingId());
                                    if (building != null) {
                                        policy.setAssetBuildingName(building.getBuildingName());
                                    }
                                }
                            }
                        }

                        // 楼栋名称（优先从铺位的 buildingId）
                        if (asset.getBuildingId() != null && policy.getAssetBuildingName() == null) {
                            AssetBuilding building = buildingMap.get(asset.getBuildingId());
                            if (building != null) {
                                policy.setAssetBuildingName(building.getBuildingName());
                            }
                        }
                    }
                }
            }
        } catch (Exception e) {
            log.warn("批量填充资源信息失败", e);
        }
    }

    /**
     * 填充资源类型名称（单个）
     */
    private void fillAssetTypeName(MerchantPolicy policy) {
        if (policy != null && policy.getAssetTypeId() != null) {
            try {
                BaseAssetType assetType = baseAssetTypeService.getById(policy.getAssetTypeId());
                if (assetType != null) {
                    policy.setAssetTypeName(assetType.getTypeName());
                }
            } catch (Exception e) {
                log.warn("填充资源类型名称失败, assetTypeId: {}", policy.getAssetTypeId());
            }
        }
    }

    /**
     * 填充资源类型名称（批量）
     */
    private void fillAssetTypeName(List<MerchantPolicy> policies) {
        if (policies == null || policies.isEmpty()) {
            return;
        }
        // 收集所有资源类型ID
        List<Long> assetTypeIds = policies.stream()
                .map(MerchantPolicy::getAssetTypeId)
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());
        if (assetTypeIds.isEmpty()) {
            return;
        }
        // 批量查询资源类型
        try {
            List<BaseAssetType> assetTypes = baseAssetTypeService.listByIds(assetTypeIds);
            Map<Long, String> assetTypeMap = assetTypes.stream()
                    .collect(Collectors.toMap(BaseAssetType::getId, BaseAssetType::getTypeName));
            for (MerchantPolicy policy : policies) {
                if (policy.getAssetTypeId() != null) {
                    policy.setAssetTypeName(assetTypeMap.get(policy.getAssetTypeId()));
                }
            }
        } catch (Exception e) {
            log.warn("批量填充资源类型名称失败", e);
        }
    }
}
