package com.mallmanagesystem.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.mallmanagesystem.common.BusinessException;
import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.entity.MerchantIntention;
import com.mallmanagesystem.entity.MerchantInfo;
import com.mallmanagesystem.entity.MerchantBrand;
import com.mallmanagesystem.entity.AssetShop;
import com.mallmanagesystem.entity.MerchantNegotiation;
import com.mallmanagesystem.mapper.MerchantIntentionMapper;
import com.mallmanagesystem.mapper.MerchantInfoMapper;
import com.mallmanagesystem.mapper.MerchantBrandMapper;
import com.mallmanagesystem.mapper.MerchantNegotiationMapper;
import com.mallmanagesystem.mapper.AssetShopMapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.mallmanagesystem.dto.IntentionDepositFeeDTO;
import com.mallmanagesystem.notification.NotificationHelper;
import com.mallmanagesystem.service.IIntentionDepositFeeService;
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
    private final MerchantInfoMapper merchantInfoMapper;
    private final MerchantBrandMapper merchantBrandMapper;
    private final MerchantNegotiationMapper merchantNegotiationMapper;
    private final AssetShopMapper assetShopMapper;
    private final NotificationHelper notificationHelper;
    private final IIntentionDepositFeeService intentionDepositFeeService;

    @Override
    public PageResult<MerchantIntention> getIntentionPage(Integer page, Integer size, String keyword, Long merchantId, Long assetId, String intentionStatus, String confirmationStatus, Long effectiveOrgId) {
        try {
            LambdaQueryWrapper<MerchantIntention> queryWrapper = new LambdaQueryWrapper<>();
            queryWrapper.eq(MerchantIntention::getDeleted, 0);

            // 组织过滤
            if (effectiveOrgId != null) {
                queryWrapper.eq(MerchantIntention::getOrgId, effectiveOrgId);
            }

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

            // 确认状态过滤
            if (StringUtils.hasText(confirmationStatus)) {
                queryWrapper.eq(MerchantIntention::getConfirmationStatus, confirmationStatus);
            }

            // 排序
            queryWrapper.orderByAsc(MerchantIntention::getSortOrder)
                    .orderByDesc(MerchantIntention::getCreateTime);

            // 分页查询
            IPage<MerchantIntention> pageInfo = new Page<>(page, size);
            pageInfo = this.page(pageInfo, queryWrapper);

            // 填充关联名称（商户名、品牌名、铺位名）
            fillNames(pageInfo.getRecords());

            return PageResult.of(pageInfo.getRecords(), pageInfo.getTotal(), page, size);
        } catch (Exception e) {
            log.error("分页查询意向列表失败", e);
            throw BusinessException.systemError("查询意向列表失败");
        }
    }

    @Override
    public List<MerchantIntention> getAllIntentions(Long effectiveOrgId) {
        try {
            LambdaQueryWrapper<MerchantIntention> queryWrapper = new LambdaQueryWrapper<>();
            queryWrapper.eq(MerchantIntention::getDeleted, 0)
                    .orderByAsc(MerchantIntention::getSortOrder)
                    .orderByDesc(MerchantIntention::getCreateTime);

            if (effectiveOrgId != null) {
                queryWrapper.eq(MerchantIntention::getOrgId, effectiveOrgId);
            }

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

            // 填充关联名称
            fillNames(java.util.Collections.singletonList(intention));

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

            // 商户ID在模拟落位场景下可为空，后续确定商户后再关联
            if (intention.getAssetId() == null) {
                throw BusinessException.badRequest("资产ID不能为空");
            }
            if (!StringUtils.hasText(intention.getAssetType())) {
                throw BusinessException.badRequest("资产类型不能为空");
            }

            // 如果未提供意向书编号，自动生成
            if (!StringUtils.hasText(intention.getIntentionNo())) {
                intention.setIntentionNo(generateIntentionNo());
            } else {
                // 如果提供了编号，检查是否已存在
                if (checkIntentionNoExists(intention.getIntentionNo(), null)) {
                    throw BusinessException.badRequest("意向书编号已存在");
                }
            }

            // 查询并设置商户名称
            if (intention.getMerchantId() != null) {
                MerchantInfo merchant = merchantInfoMapper.selectById(intention.getMerchantId());
                if (merchant != null) {
                    intention.setMerchantName(merchant.getMerchantName());
                }
            }

            // 查询并设置品牌名称（支持逗号分隔的多品牌）
            if (StringUtils.hasText(intention.getBrandId()) && !StringUtils.hasText(intention.getBrandName())) {
                java.util.List<Long> ids = new java.util.ArrayList<>();
                for (String s : intention.getBrandId().split(",")) {
                    try { ids.add(Long.parseLong(s.trim())); } catch (NumberFormatException e) { /* skip */ }
                }
                if (!ids.isEmpty()) {
                    java.util.List<String> names = merchantBrandMapper.selectBatchIds(ids).stream()
                        .map(MerchantBrand::getBrandName).filter(java.util.Objects::nonNull).collect(java.util.stream.Collectors.toList());
                    if (!names.isEmpty()) {
                        intention.setBrandName(String.join(",", names));
                    }
                }
            }

            // 查询并设置资产名称（铺位名）+ 继承组织ID
            if (intention.getAssetId() != null && "SHOP".equals(intention.getAssetType())) {
                AssetShop shop = assetShopMapper.selectById(intention.getAssetId());
                if (shop != null) {
                    intention.setAssetName(shop.getShopName());
                    if (intention.getOrgId() == null && shop.getOrgId() != null) {
                        intention.setOrgId(shop.getOrgId());
                    }
                }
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

            boolean saved = this.save(intention);

            // 保存成功后，自动关联同铺位同商户同品牌的未关联洽谈记录
            if (saved && intention.getId() != null && intention.getAssetId() != null) {
                try {
                    LambdaUpdateWrapper<MerchantNegotiation> updateWrapper = new LambdaUpdateWrapper<>();
                    updateWrapper.set(MerchantNegotiation::getIntentionId, intention.getId())
                        .eq(MerchantNegotiation::getAssetId, intention.getAssetId())
                        .isNull(MerchantNegotiation::getIntentionId)
                        .eq(MerchantNegotiation::getDeleted, 0);
                    if (intention.getMerchantId() != null) {
                        updateWrapper.eq(MerchantNegotiation::getMerchantId, intention.getMerchantId());
                    }
                    // 品牌改为逗号分隔后不再精确匹配，只按商户+铺位关联
                    merchantNegotiationMapper.update(null, updateWrapper);
                    log.info("自动关联洽谈记录到意向, intentionId: {}, assetId: {}, merchantId: {}, brandId: {}",
                        intention.getId(), intention.getAssetId(), intention.getMerchantId(), intention.getBrandId());
                } catch (Exception e) {
                    log.warn("自动关联洽谈记录失败，但意向已创建成功", e);
                }
            }

            // 自动保存意向费用明细
            if (saved && intention.getId() != null && intention.getFeeItems() != null && !intention.getFeeItems().isEmpty()) {
                try {
                    intentionDepositFeeService.saveFees(intention.getId(), intention.getFeeItems());
                    log.info("自动保存意向费用明细成功, intentionId: {}, feeCount: {}",
                        intention.getId(), intention.getFeeItems().size());
                } catch (Exception e) {
                    log.warn("自动保存意向费用明细失败，但意向已创建成功", e);
                }
            }

            return saved;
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

            // 逻辑删除（使用removeById，MyBatis-Plus会自动处理逻辑删除字段）
            return this.removeById(id);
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
    public List<MerchantIntention> getIntentionsByMerchantId(Long merchantId, Long effectiveOrgId) {
        try {
            if (merchantId == null) {
                throw BusinessException.badRequest("商户ID不能为空");
            }

            return merchantIntentionMapper.selectIntentionsByMerchantId(merchantId, effectiveOrgId);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("根据商户ID获取意向列表失败, merchantId: {}", merchantId, e);
            throw BusinessException.systemError("获取意向列表失败");
        }
    }

    @Override
    public List<MerchantIntention> getIntentionsByAssetId(Long assetId, Long effectiveOrgId) {
        try {
            if (assetId == null) {
                throw BusinessException.badRequest("资产ID不能为空");
            }

            return merchantIntentionMapper.selectIntentionsByAssetId(assetId, effectiveOrgId);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("根据资产ID获取意向列表失败, assetId: {}", assetId, e);
            throw BusinessException.systemError("获取意向列表失败");
        }
    }

    @Override
    public List<MerchantIntention> getIntentionsByStatus(String intentionStatus, Long effectiveOrgId) {
        try {
            if (!StringUtils.hasText(intentionStatus)) {
                throw BusinessException.badRequest("意向状态不能为空");
            }

            return merchantIntentionMapper.selectIntentionsByStatus(intentionStatus, effectiveOrgId);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("根据意向状态获取意向列表失败, intentionStatus: {}", intentionStatus, e);
            throw BusinessException.systemError("获取意向列表失败");
        }
    }

    @Override
    public List<MerchantIntention> getExpiringIntentions(int days, Long effectiveOrgId) {
        try {
            return merchantIntentionMapper.selectExpiringIntentions(days, effectiveOrgId);
        } catch (Exception e) {
            log.error("获取即将到期的意向列表失败, days: {}", days, e);
            throw BusinessException.systemError("获取即将到期意向列表失败");
        }
    }

    @Override
    public List<MerchantIntention> getIntentionsByContractId(Long contractId, Long effectiveOrgId) {
        try {
            if (contractId == null) {
                throw BusinessException.badRequest("合同ID不能为空");
            }

            return merchantIntentionMapper.selectIntentionsByContractId(contractId, effectiveOrgId);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("根据合同ID获取意向列表失败, contractId: {}", contractId, e);
            throw BusinessException.systemError("获取意向列表失败");
        }
    }

    @Override
    public List<MerchantIntention> getActiveIntentions(Long effectiveOrgId) {
        try {
            return merchantIntentionMapper.selectActiveIntentions(effectiveOrgId);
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
    public Map<String, Object> getIntentionStatistics(Long effectiveOrgId) {
        try {
            Map<String, Object> statistics = new HashMap<>();

            LambdaQueryWrapper<MerchantIntention> queryWrapper = new LambdaQueryWrapper<MerchantIntention>()
                .eq(MerchantIntention::getDeleted, 0);
            if (effectiveOrgId != null) {
                queryWrapper.eq(MerchantIntention::getOrgId, effectiveOrgId);
            }

            List<MerchantIntention> intentions = this.list(queryWrapper);

            // 1. 待跟进：ACTIVE状态且confirmationStatus为DRAFT或空（尚未提交确认）
            long pendingFollowUp = intentions.stream()
                .filter(i -> "ACTIVE".equals(i.getIntentionStatus()))
                .filter(i -> i.getConfirmationStatus() == null || "DRAFT".equals(i.getConfirmationStatus()))
                .count();
            statistics.put("pendingFollowUp", pendingFollowUp);

            // 2. 确认中：confirmationStatus为PENDING
            long confirming = intentions.stream()
                .filter(i -> "PENDING".equals(i.getConfirmationStatus()))
                .count();
            statistics.put("confirming", confirming);

            // 3. 已缴意向金：depositPaidAmount > 0
            long depositPaid = intentions.stream()
                .filter(i -> i.getDepositPaidAmount() != null
                    && i.getDepositPaidAmount().compareTo(java.math.BigDecimal.ZERO) > 0)
                .count();
            statistics.put("depositPaid", depositPaid);

            // 4. 可落位：confirmationStatus为CONFIRMED
            long readyToLand = intentions.stream()
                .filter(i -> "CONFIRMED".equals(i.getConfirmationStatus()))
                .count();
            statistics.put("readyToLand", readyToLand);

            return statistics;
        } catch (Exception e) {
            log.error("获取意向统计信息失败", e);
            throw BusinessException.systemError("获取统计信息失败");
        }
    }

    // ========================================
    // 意向确认相关方法实现
    // ========================================

    @Override
    public String generateConfirmNo() {
        try {
            // 生成格式: IC + yyyyMMdd + 4位序号
            String dateStr = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
            String prefix = "IC" + dateStr;

            // 查询今天已生成的确认单数量
            int count = Math.toIntExact(merchantIntentionMapper.selectCount(
                    new LambdaQueryWrapper<MerchantIntention>()
                            .likeRight(MerchantIntention::getConfirmationNo, prefix)
            ));

            // 生成新序号
            String sequence = String.format("%04d", count + 1);
            return prefix + sequence;
        } catch (Exception e) {
            log.error("生成意向确认单编号失败", e);
            throw BusinessException.systemError("生成确认单编号失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean submitConfirm(Long id) {
        try {
            if (id == null) {
                throw BusinessException.badRequest("意向ID不能为空");
            }

            // 检查意向是否存在
            MerchantIntention intention = getIntentionById(id);
            if (intention == null) {
                throw BusinessException.notFound("意向不存在");
            }

            // 校验状态流转：DRAFT、NULL（新建）、REJECTED（被驳回）状态可以提交审核
            String currentStatus = intention.getConfirmationStatus();
            if (currentStatus != null && !"DRAFT".equals(currentStatus) && !"REJECTED".equals(currentStatus)) {
                throw BusinessException.badRequest("当前确认状态不允许提交审核");
            }

            // 生成确认单编号
            String confirmNo = generateConfirmNo();
            intention.setConfirmationNo(confirmNo);
            intention.setConfirmationStatus("PENDING");
            intention.setUpdateTime(LocalDateTime.now());

            boolean result = this.updateById(intention);
            if (result) {
                String bizNo = intention.getIntentionNo() != null ? intention.getIntentionNo() : confirmNo;
                notificationHelper.notify("INTENTION_SUBMITTED", id, bizNo);
            }
            return result;
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("提交意向确认审核失败, id: {}", id, e);
            throw BusinessException.systemError("提交审核失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean approveConfirm(Long id, String remark) {
        try {
            if (id == null) {
                throw BusinessException.badRequest("意向ID不能为空");
            }

            // 检查意向是否存在
            MerchantIntention intention = getIntentionById(id);
            if (intention == null) {
                throw BusinessException.notFound("意向不存在");
            }

            // 校验状态流转：只有PENDING状态可以审核通过
            if (!"PENDING".equals(intention.getConfirmationStatus())) {
                throw BusinessException.badRequest("只有待审核状态的确认单可以审核通过");
            }

            intention.setConfirmationStatus("CONFIRMED");
            intention.setConfirmationDate(LocalDate.now());
            intention.setRemark(remark);
            intention.setUpdateTime(LocalDateTime.now());

            boolean result = this.updateById(intention);
            if (result) {
                String bizNo = intention.getIntentionNo() != null ? intention.getIntentionNo() : String.valueOf(id);
                notificationHelper.notify("INTENTION_CONFIRMED", id, bizNo, intention.getCreateBy());
            }
            return result;
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("审核通过意向确认单失败, id: {}", id, e);
            throw BusinessException.systemError("审核失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean rejectConfirm(Long id, String reason) {
        try {
            if (id == null) {
                throw BusinessException.badRequest("意向ID不能为空");
            }

            // 检查意向是否存在
            MerchantIntention intention = getIntentionById(id);
            if (intention == null) {
                throw BusinessException.notFound("意向不存在");
            }

            // 校验状态流转：只有PENDING状态可以拒绝
            if (!"PENDING".equals(intention.getConfirmationStatus())) {
                throw BusinessException.badRequest("只有待审核状态的确认单可以拒绝");
            }

            intention.setConfirmationStatus("REJECTED");
            intention.setRemark(reason);
            intention.setUpdateTime(LocalDateTime.now());

            boolean result = this.updateById(intention);
            if (result) {
                String bizNo = intention.getIntentionNo() != null ? intention.getIntentionNo() : String.valueOf(id);
                notificationHelper.notify("INTENTION_REJECTED", id, bizNo, intention.getCreateBy());
            }
            return result;
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("拒绝意向确认单失败, id: {}", id, e);
            throw BusinessException.systemError("拒绝失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean brandConfirm(Long id, String remark) {
        try {
            if (id == null) {
                throw BusinessException.badRequest("意向ID不能为空");
            }

            // 检查意向是否存在
            MerchantIntention intention = getIntentionById(id);
            if (intention == null) {
                throw BusinessException.notFound("意向不存在");
            }

            // 校验状态：CONFIRMED状态可以品牌确认
            if (!"CONFIRMED".equals(intention.getConfirmationStatus())) {
                throw BusinessException.badRequest("只有已确认状态的确认单可以进行品牌确认");
            }

            // 更新确认人和备注
            intention.setConfirmedBy(getCurrentUserUsername());
            intention.setRemark(remark);
            intention.setUpdateTime(LocalDateTime.now());

            return this.updateById(intention);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("品牌确认失败, id: {}", id, e);
            throw BusinessException.systemError("品牌确认失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean voidConfirm(Long id, String reason) {
        try {
            if (id == null) {
                throw BusinessException.badRequest("意向ID不能为空");
            }

            // 检查意向是否存在
            MerchantIntention intention = getIntentionById(id);
            if (intention == null) {
                throw BusinessException.notFound("意向不存在");
            }

            // 校验状态：DRAFT、PENDING、CONFIRMED状态可以作废
            String status = intention.getConfirmationStatus();
            if (!"DRAFT".equals(status) && !"PENDING".equals(status) && !"CONFIRMED".equals(status)) {
                throw BusinessException.badRequest("当前状态的确认单不能作废");
            }

            intention.setConfirmationStatus("VOIDED");
            intention.setRemark(reason);
            intention.setUpdateTime(LocalDateTime.now());

            return this.updateById(intention);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("作废意向确认单失败, id: {}", id, e);
            throw BusinessException.systemError("作废失败");
        }
    }

    @Override
    public boolean checkConfirmationNoExists(String confirmationNo, Long excludeId) {
        try {
            if (!StringUtils.hasText(confirmationNo)) {
                return false;
            }

            int count = merchantIntentionMapper.checkConfirmationNoExists(confirmationNo, excludeId);
            return count > 0;
        } catch (Exception e) {
            log.error("检查意向确认单编号是否存在失败, confirmationNo: {}, excludeId: {}", confirmationNo, excludeId, e);
            return false;
        }
    }

    /**
     * 批量填充意向的关联名称（商户名、品牌名、铺位名）
     * 仅填充当前为空的字段，避免覆盖已有数据
     */
    private void fillNames(List<MerchantIntention> intentions) {
        if (intentions == null || intentions.isEmpty()) return;

        for (MerchantIntention intention : intentions) {
            // 填充商户名称
            if (!StringUtils.hasText(intention.getMerchantName()) && intention.getMerchantId() != null) {
                try {
                    MerchantInfo merchant = merchantInfoMapper.selectById(intention.getMerchantId());
                    if (merchant != null) {
                        intention.setMerchantName(merchant.getMerchantName());
                    }
                } catch (Exception e) {
                    log.warn("填充商户名称失败, merchantId: {}", intention.getMerchantId());
                }
            }

            // 填充品牌名称（支持逗号分隔的多品牌）
            if (!StringUtils.hasText(intention.getBrandName()) && StringUtils.hasText(intention.getBrandId())) {
                try {
                    java.util.List<Long> ids = new java.util.ArrayList<>();
                    for (String s : intention.getBrandId().split(",")) {
                        try { ids.add(Long.parseLong(s.trim())); } catch (NumberFormatException e) { /* skip */ }
                    }
                    if (!ids.isEmpty()) {
                        java.util.List<String> names = merchantBrandMapper.selectBatchIds(ids).stream()
                            .map(MerchantBrand::getBrandName).filter(java.util.Objects::nonNull).collect(java.util.stream.Collectors.toList());
                        if (!names.isEmpty()) {
                            intention.setBrandName(String.join(",", names));
                        }
                    }
                } catch (Exception e) {
                    log.warn("填充品牌名称失败, brandId: {}", intention.getBrandId());
                }
            }

            // 填充铺位名称
            if (!StringUtils.hasText(intention.getAssetName()) && intention.getAssetId() != null) {
                try {
                    AssetShop shop = assetShopMapper.selectById(intention.getAssetId());
                    if (shop != null) {
                        intention.setAssetName(shop.getShopName());
                    }
                } catch (Exception e) {
                    log.warn("填充铺位名称失败, assetId: {}", intention.getAssetId());
                }
            }
        }
    }

    /**
     * 自动生成意向书编号
     * 格式：YX + 年月日 + 4位序号，如 YX20260224001
     */
    private String generateIntentionNo() {
        String dateStr = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        String prefix = "YX" + dateStr;

        // 查询当天最大的编号
        LambdaQueryWrapper<MerchantIntention> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.likeRight(MerchantIntention::getIntentionNo, prefix)
                .orderByDesc(MerchantIntention::getIntentionNo)
                .last("LIMIT 1");

        MerchantIntention lastIntention = this.getOne(queryWrapper);

        int sequence = 1;
        if (lastIntention != null && lastIntention.getIntentionNo() != null) {
            String lastNo = lastIntention.getIntentionNo();
            if (lastNo.startsWith(prefix)) {
                try {
                    String seqStr = lastNo.substring(prefix.length());
                    sequence = Integer.parseInt(seqStr) + 1;
                } catch (NumberFormatException e) {
                    sequence = 1;
                }
            }
        }

        return prefix + String.format("%03d", sequence);
    }

    /**
     * 获取当前用户名（临时实现）
     * TODO: 从Spring Security上下文获取当前用户信息
     */
    private String getCurrentUserUsername() {
        return "admin";
    }
}
