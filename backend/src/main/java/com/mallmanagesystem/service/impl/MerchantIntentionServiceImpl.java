package com.mallmanagesystem.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.mallmanagesystem.common.BusinessException;
import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.entity.MerchantIntention;
import com.mallmanagesystem.mapper.MerchantIntentionMapper;
import com.mallmanagesystem.service.IMerchantIntentionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 意向管理Service实现类
 *
 * @author system
 * @version 1.0.0
 * @since 2025-01-11
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MerchantIntentionServiceImpl extends ServiceImpl<MerchantIntentionMapper, MerchantIntention> implements IMerchantIntentionService {

    private final MerchantIntentionMapper merchantIntentionMapper;

    @Override
    public PageResult<MerchantIntention> getIntentionPage(Integer page, Integer size, String keyword, Long merchantId, Long assetId, String intentionStatus) {
        try {
            LambdaQueryWrapper<MerchantIntention> queryWrapper = new LambdaQueryWrapper<>();
            queryWrapper.eq(MerchantIntention::getDeleted, 0);

            // 关键词搜索
            if (StringUtils.hasText(keyword)) {
                queryWrapper.and(wrapper -> wrapper
                        .like(MerchantIntention::getIntentionNo, keyword)
                        .or()
                        .like(MerchantIntention::getBusinessPlan, keyword)
                );
            }

            // 商户ID过滤
            if (merchantId != null) {
                queryWrapper.eq(MerchantIntention::getMerchantId, merchantId);
            }

            // 资产ID过滤
            if (assetId != null) {
                queryWrapper.eq(MerchantIntention::getAssetId, assetId);
            }

            // 意向状态过滤
            if (StringUtils.hasText(intentionStatus)) {
                queryWrapper.eq(MerchantIntention::getIntentionStatus, intentionStatus);
            }

            // 排序
            queryWrapper.orderByAsc(MerchantIntention::getSortOrder)
                    .orderByDesc(MerchantIntention::getCreateTime);

            // 分页查询
            IPage<MerchantIntention> pageInfo = new Page<>(page, size);
            pageInfo = this.page(pageInfo, queryWrapper);

            return PageResult.of(pageInfo.getRecords(), pageInfo.getTotal(), page, size);
        } catch (Exception e) {
            log.error("分页查询意向列表失败", e);
            throw BusinessException.systemError("查询意向列表失败");
        }
    }

    @Override
    public List<MerchantIntention> getAllIntentions() {
        try {
            LambdaQueryWrapper<MerchantIntention> queryWrapper = new LambdaQueryWrapper<>();
            queryWrapper.eq(MerchantIntention::getDeleted, 0)
                    .orderByAsc(MerchantIntention::getSortOrder)
                    .orderByDesc(MerchantIntention::getCreateTime);

            return this.list(queryWrapper);
        } catch (Exception e) {
            log.error("获取所有意向列表失败", e);
            throw BusinessException.systemError("获取意向列表失败");
        }
    }

    @Override
    public MerchantIntention getIntentionById(Long id) {
        try {
            if (id == null) {
                throw BusinessException.badRequest("意向ID不能为空");
            }

            MerchantIntention intention = this.getById(id);
            if (intention == null || intention.getDeleted() == 1) {
                throw BusinessException.notFound("意向不存在");
            }

            return intention;
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("根据ID获取意向详情失败, id: {}", id, e);
            throw BusinessException.systemError("获取意向详情失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean createIntention(MerchantIntention intention) {
        try {
            if (intention == null) {
                throw BusinessException.badRequest("意向信息不能为空");
            }

            // 验证必填字段
            if (!StringUtils.hasText(intention.getIntentionNo())) {
                throw BusinessException.badRequest("意向书编号不能为空");
            }
            if (intention.getMerchantId() == null) {
                throw BusinessException.badRequest("商户ID不能为空");
            }
            if (intention.getAssetId() == null) {
                throw BusinessException.badRequest("资产ID不能为空");
            }
            if (!StringUtils.hasText(intention.getAssetType())) {
                throw BusinessException.badRequest("资产类型不能为空");
            }

            // 检查意向书编号是否已存在
            if (checkIntentionNoExists(intention.getIntentionNo(), null)) {
                throw BusinessException.badRequest("意向书编号已存在");
            }

            // 设置默认值
            if (intention.getStatus() == null) {
                intention.setStatus(1);
            }
            if (intention.getSortOrder() == null) {
                intention.setSortOrder(0);
            }
            if (intention.getProposedRent() == null) {
                intention.setProposedRent(java.math.BigDecimal.ZERO);
            }
            if (intention.getProposedArea() == null) {
                intention.setProposedArea(java.math.BigDecimal.ZERO);
            }
            if (intention.getRentFreePeriod() == null) {
                intention.setRentFreePeriod(0);
            }
            if (intention.getDepositAmount() == null) {
                intention.setDepositAmount(java.math.BigDecimal.ZERO);
            }
            if (!StringUtils.hasText(intention.getPaymentMethod())) {
                intention.setPaymentMethod("MONTHLY");
            }
            if (!StringUtils.hasText(intention.getIntentionStatus())) {
                intention.setIntentionStatus("ACTIVE");
            }
            if (intention.getIntentionDate() == null) {
                intention.setIntentionDate(LocalDate.now());
            }

            return this.save(intention);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("创建意向失败", e);
            throw BusinessException.systemError("创建意向失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean updateIntention(MerchantIntention intention) {
        try {
            if (intention == null || intention.getId() == null) {
                throw BusinessException.badRequest("意向ID不能为空");
            }

            // 检查意向是否存在
            MerchantIntention existingIntention = getIntentionById(intention.getId());
            if (existingIntention == null) {
                throw BusinessException.notFound("意向不存在");
            }

            // 验证必填字段
            if (!StringUtils.hasText(intention.getIntentionNo())) {
                throw BusinessException.badRequest("意向书编号不能为空");
            }

            // 检查意向书编号是否已存在（排除当前意向）
            if (!Objects.equals(existingIntention.getIntentionNo(), intention.getIntentionNo()) &&
                    checkIntentionNoExists(intention.getIntentionNo(), intention.getId())) {
                throw BusinessException.badRequest("意向书编号已存在");
            }

            // 保持不能修改的字段
            intention.setCreateBy(existingIntention.getCreateBy());
            intention.setCreateTime(existingIntention.getCreateTime());

            return this.updateById(intention);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("更新意向失败", e);
            throw BusinessException.systemError("更新意向失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deleteIntention(Long id) {
        try {
            if (id == null) {
                throw BusinessException.badRequest("意向ID不能为空");
            }

            // 检查意向是否存在
            MerchantIntention intention = getIntentionById(id);
            if (intention == null) {
                throw BusinessException.notFound("意向不存在");
            }

            // 逻辑删除
            intention.setDeleted(1);
            intention.setUpdateTime(LocalDateTime.now());
            return this.updateById(intention);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("删除意向失败, id: {}", id, e);
            throw BusinessException.systemError("删除意向失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deleteIntentions(List<Long> ids) {
        try {
            if (ids == null || ids.isEmpty()) {
                throw BusinessException.badRequest("意向ID列表不能为空");
            }

            boolean result = true;
            for (Long id : ids) {
                if (!deleteIntention(id)) {
                    result = false;
                }
            }
            return result;
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("批量删除意向失败", e);
            throw BusinessException.systemError("批量删除意向失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean updateIntentionStatus(Long id, String intentionStatus) {
        try {
            if (id == null) {
                throw BusinessException.badRequest("意向ID不能为空");
            }
            if (!StringUtils.hasText(intentionStatus)) {
                throw BusinessException.badRequest("意向状态不能为空");
            }

            // 检查意向是否存在
            MerchantIntention intention = getIntentionById(id);
            if (intention == null) {
                throw BusinessException.notFound("意向不存在");
            }

            intention.setIntentionStatus(intentionStatus);
            intention.setUpdateTime(LocalDateTime.now());
            return this.updateById(intention);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("更新意向状态失败, id: {}, intentionStatus: {}", id, intentionStatus, e);
            throw BusinessException.systemError("更新意向状态失败");
        }
    }

    @Override
    public boolean checkIntentionNoExists(String intentionNo, Long excludeId) {
        try {
            if (!StringUtils.hasText(intentionNo)) {
                return false;
            }

            int count = merchantIntentionMapper.checkIntentionNoExists(intentionNo, excludeId);
            return count > 0;
        } catch (Exception e) {
            log.error("检查意向书编号是否存在失败, intentionNo: {}, excludeId: {}", intentionNo, excludeId, e);
            return false;
        }
    }

    @Override
    public List<MerchantIntention> getIntentionsByMerchantId(Long merchantId) {
        try {
            if (merchantId == null) {
                throw BusinessException.badRequest("商户ID不能为空");
            }

            return merchantIntentionMapper.selectIntentionsByMerchantId(merchantId);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("根据商户ID获取意向列表失败, merchantId: {}", merchantId, e);
            throw BusinessException.systemError("获取意向列表失败");
        }
    }

    @Override
    public List<MerchantIntention> getIntentionsByAssetId(Long assetId) {
        try {
            if (assetId == null) {
                throw BusinessException.badRequest("资产ID不能为空");
            }

            return merchantIntentionMapper.selectIntentionsByAssetId(assetId);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("根据资产ID获取意向列表失败, assetId: {}", assetId, e);
            throw BusinessException.systemError("获取意向列表失败");
        }
    }

    @Override
    public List<MerchantIntention> getIntentionsByStatus(String intentionStatus) {
        try {
            if (!StringUtils.hasText(intentionStatus)) {
                throw BusinessException.badRequest("意向状态不能为空");
            }

            return merchantIntentionMapper.selectIntentionsByStatus(intentionStatus);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("根据意向状态获取意向列表失败, intentionStatus: {}", intentionStatus, e);
            throw BusinessException.systemError("获取意向列表失败");
        }
    }

    @Override
    public List<MerchantIntention> getExpiringIntentions(int days) {
        try {
            return merchantIntentionMapper.selectExpiringIntentions(days);
        } catch (Exception e) {
            log.error("获取即将到期的意向列表失败, days: {}", days, e);
            throw BusinessException.systemError("获取即将到期意向列表失败");
        }
    }

    @Override
    public List<MerchantIntention> getIntentionsByContractId(Long contractId) {
        try {
            if (contractId == null) {
                throw BusinessException.badRequest("合同ID不能为空");
            }

            return merchantIntentionMapper.selectIntentionsByContractId(contractId);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("根据合同ID获取意向列表失败, contractId: {}", contractId, e);
            throw BusinessException.systemError("获取意向列表失败");
        }
    }

    @Override
    public List<MerchantIntention> getActiveIntentions() {
        try {
            return merchantIntentionMapper.selectActiveIntentions();
        } catch (Exception e) {
            log.error("获取有效的意向列表失败", e);
            throw BusinessException.systemError("获取有效意向列表失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean convertToContract(Long id, Long contractId) {
        try {
            if (id == null) {
                throw BusinessException.badRequest("意向ID不能为空");
            }
            if (contractId == null) {
                throw BusinessException.badRequest("合同ID不能为空");
            }

            // 检查意向是否存在
            MerchantIntention intention = getIntentionById(id);
            if (intention == null) {
                throw BusinessException.notFound("意向不存在");
            }

            // 更新意向状态为已转合同
            intention.setIntentionStatus("CONVERTED");
            intention.setContractId(contractId);
            intention.setUpdateTime(LocalDateTime.now());

            return this.updateById(intention);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("转意向为合同失败, id: {}, contractId: {}", id, contractId, e);
            throw BusinessException.systemError("转意向为合同失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean cancelIntention(Long id, String reason) {
        try {
            if (id == null) {
                throw BusinessException.badRequest("意向ID不能为空");
            }

            // 检查意向是否存在
            MerchantIntention intention = getIntentionById(id);
            if (intention == null) {
                throw BusinessException.notFound("意向不存在");
            }

            // 更新意向状态为已取消
            intention.setIntentionStatus("CANCELLED");
            intention.setRemark(reason);
            intention.setUpdateTime(LocalDateTime.now());

            return this.updateById(intention);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("取消意向失败, id: {}", id, e);
            throw BusinessException.systemError("取消意向失败");
        }
    }

    @Override
    public Map<String, Object> getIntentionStatistics() {
        try {
            Map<String, Object> statistics = new HashMap<>();

            // 总意向数量
            long totalIntentions = this.count();
            statistics.put("totalIntentions", totalIntentions);

            // 意向状态统计
            List<MerchantIntention> intentions = this.list();
            Map<String, Long> statusStatistics = new HashMap<>();
            for (MerchantIntention intention : intentions) {
                if (StringUtils.hasText(intention.getIntentionStatus())) {
                    statusStatistics.merge(intention.getIntentionStatus(), 1L, Long::sum);
                }
            }
            statistics.put("statusStatistics", statusStatistics);

            // 即将到期的意向数量
            LocalDate now = LocalDate.now();
            LocalDate thirtyDaysLater = now.plusDays(30);
            long expiringCount = intentions.stream()
                    .filter(i -> i.getDeleted() == 0)
                    .filter(i -> "ACTIVE".equals(i.getIntentionStatus()))
                    .filter(i -> i.getExpiryDate() != null)
                    .filter(i -> !i.getExpiryDate().isAfter(thirtyDaysLater))
                    .count();
            statistics.put("expiringCount", expiringCount);

            // 已转合同的意向数量
            long convertedCount = intentions.stream()
                    .filter(i -> i.getDeleted() == 0)
                    .filter(i -> "CONVERTED".equals(i.getIntentionStatus()))
                    .count();
            statistics.put("convertedCount", convertedCount);

            // 总拟议面积
            java.math.BigDecimal totalProposedArea = intentions.stream()
                    .filter(i -> i.getProposedArea() != null)
                    .map(MerchantIntention::getProposedArea)
                    .reduce(java.math.BigDecimal.ZERO, java.math.BigDecimal::add);
            statistics.put("totalProposedArea", totalProposedArea);

            return statistics;
        } catch (Exception e) {
            log.error("获取意向统计信息失败", e);
            throw BusinessException.systemError("获取统计信息失败");
        }
    }
}
