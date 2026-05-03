package com.mallmanagesystem.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mallmanagesystem.common.BusinessException;
import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.entity.AssetShop;
import com.mallmanagesystem.entity.MerchantBrand;
import com.mallmanagesystem.entity.MerchantInfo;
import com.mallmanagesystem.entity.MerchantIntention;
import com.mallmanagesystem.entity.MerchantNegotiation;
import com.mallmanagesystem.mapper.AssetShopMapper;
import com.mallmanagesystem.mapper.MerchantBrandMapper;
import com.mallmanagesystem.mapper.MerchantInfoMapper;
import com.mallmanagesystem.mapper.MerchantIntentionMapper;
import com.mallmanagesystem.mapper.MerchantNegotiationMapper;
import com.mallmanagesystem.service.IMerchantNegotiationService;
import com.mallmanagesystem.util.DataScopeHelper;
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
 * 商户洽谈记录Service实现类
 *
 * @author system
 * @version 1.0.0
 * @since 2025-01-11
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MerchantNegotiationServiceImpl extends ServiceImpl<MerchantNegotiationMapper, MerchantNegotiation> implements IMerchantNegotiationService {

    private final MerchantNegotiationMapper merchantNegotiationMapper;
    private final MerchantInfoMapper merchantInfoMapper;
    private final MerchantBrandMapper merchantBrandMapper;
    private final MerchantIntentionMapper merchantIntentionMapper;
    private final AssetShopMapper assetShopMapper;
    private final DataScopeHelper dataScopeHelper;

    @Override
    public PageResult<MerchantNegotiation> getNegotiationPage(Integer page, Integer size, String keyword, Long merchantId, String brandId, Long assetId, String negotiationType, String result) {
        try {
            LambdaQueryWrapper<MerchantNegotiation> queryWrapper = new LambdaQueryWrapper<>();
            queryWrapper.eq(MerchantNegotiation::getDeleted, 0);

            // 关键词搜索
            if (StringUtils.hasText(keyword)) {
                queryWrapper.and(wrapper -> wrapper
                        .like(MerchantNegotiation::getNegotiationContent, keyword)
                        .or()
                        .like(MerchantNegotiation::getLocation, keyword)
                );
            }

            // 商户ID过滤
            if (merchantId != null) {
                queryWrapper.eq(MerchantNegotiation::getMerchantId, merchantId);
            }

            // 品牌ID过滤（逗号分隔字段，使用FIND_IN_SET）
            if (StringUtils.hasText(brandId)) {
                queryWrapper.apply("FIND_IN_SET({0}, brand_id) > 0", brandId);
            }

            // 铺位ID过滤
            if (assetId != null) {
                queryWrapper.eq(MerchantNegotiation::getAssetId, assetId);
            }

            // 洽谈方式过滤
            if (StringUtils.hasText(negotiationType)) {
                queryWrapper.eq(MerchantNegotiation::getNegotiationType, negotiationType);
            }

            // 洽谈结果过滤
            if (StringUtils.hasText(result)) {
                queryWrapper.eq(MerchantNegotiation::getResult, result);
            }

            // 排序
            queryWrapper.orderByAsc(MerchantNegotiation::getSortOrder)
                    .orderByDesc(MerchantNegotiation::getNegotiationDate);

            // 数据权限过滤（org_id 维度）
            dataScopeHelper.applyTo(queryWrapper);

            // 分页查询
            IPage<MerchantNegotiation> pageInfo = new Page<>(page, size);
            pageInfo = this.page(pageInfo, queryWrapper);

            // 补充商户名称和品牌名称
            List<MerchantNegotiation> records = pageInfo.getRecords();
            if (!records.isEmpty()) {
                // 补充商户名称
                Set<Long> merchantIds = records.stream()
                        .map(MerchantNegotiation::getMerchantId)
                        .filter(Objects::nonNull)
                        .collect(Collectors.toSet());
                if (!merchantIds.isEmpty()) {
                    Map<Long, String> nameMap = merchantInfoMapper.selectBatchIds(merchantIds)
                            .stream()
                            .collect(Collectors.toMap(MerchantInfo::getId, MerchantInfo::getMerchantName, (a, b) -> a));
                    records.forEach(r -> r.setMerchantName(nameMap.get(r.getMerchantId())));
                }

                // 补充铺位名称
                Set<Long> assetIds = records.stream()
                        .map(MerchantNegotiation::getAssetId)
                        .filter(Objects::nonNull)
                        .collect(Collectors.toSet());
                if (!assetIds.isEmpty()) {
                    Map<Long, String> assetNameMap = assetShopMapper.selectBatchIds(assetIds)
                            .stream()
                            .filter(s -> s.getShopName() != null)
                            .collect(Collectors.toMap(AssetShop::getId, AssetShop::getShopName, (a, b) -> a));
                    records.forEach(r -> r.setAssetName(assetNameMap.get(r.getAssetId())));
                }

                // 补充品牌信息
                fillBrandInfo(records);

                // 补充带看铺位名称
                fillViewingAssetNames(records);
            }

            return PageResult.of(records, pageInfo.getTotal(), page, size);
        } catch (Exception e) {
            log.error("分页查询洽谈记录列表失败", e);
            throw BusinessException.systemError("查询洽谈记录列表失败");
        }
    }

    @Override
    public List<MerchantNegotiation> getAllNegotiations() {
        try {
            LambdaQueryWrapper<MerchantNegotiation> queryWrapper = new LambdaQueryWrapper<>();
            queryWrapper.eq(MerchantNegotiation::getDeleted, 0)
                    .orderByAsc(MerchantNegotiation::getSortOrder)
                    .orderByDesc(MerchantNegotiation::getNegotiationDate);

            return this.list(queryWrapper);
        } catch (Exception e) {
            log.error("获取所有洽谈记录列表失败", e);
            throw BusinessException.systemError("获取洽谈记录列表失败");
        }
    }

    @Override
    public MerchantNegotiation getNegotiationById(Long id) {
        try {
            if (id == null) {
                throw BusinessException.badRequest("洽谈ID不能为空");
            }

            MerchantNegotiation negotiation = this.getById(id);
            if (negotiation == null || negotiation.getDeleted() == 1) {
                throw BusinessException.notFound("洽谈记录不存在");
            }

            // 补充商户名称
            if (negotiation.getMerchantId() != null) {
                MerchantInfo merchant = merchantInfoMapper.selectById(negotiation.getMerchantId());
                if (merchant != null) {
                    negotiation.setMerchantName(merchant.getMerchantName());
                }
            }

            // 补充铺位名称
            if (negotiation.getAssetId() != null) {
                AssetShop shop = assetShopMapper.selectById(negotiation.getAssetId());
                if (shop != null) {
                    negotiation.setAssetName(shop.getShopName());
                }
            }

            // 补充品牌信息
            fillBrandInfo(Collections.singletonList(negotiation));

            // 补充带看铺位名称
            fillViewingAssetNames(Collections.singletonList(negotiation));

            return negotiation;
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("根据ID获取洽谈记录详情失败, id: {}", id, e);
            throw BusinessException.systemError("获取洽谈记录详情失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean createNegotiation(MerchantNegotiation negotiation) {
        try {
            if (negotiation == null) {
                throw BusinessException.badRequest("洽谈记录信息不能为空");
            }

            // 验证必填字段
            if (negotiation.getMerchantId() == null) {
                throw BusinessException.badRequest("商户ID不能为空");
            }

            // 查询并设置品牌名称（支持逗号分隔的多品牌）
            if (StringUtils.hasText(negotiation.getBrandId()) && !StringUtils.hasText(negotiation.getBrandName())) {
                java.util.List<Long> ids = new java.util.ArrayList<>();
                for (String s : negotiation.getBrandId().split(",")) {
                    try { ids.add(Long.parseLong(s.trim())); } catch (NumberFormatException e) { /* skip */ }
                }
                if (!ids.isEmpty()) {
                    java.util.List<String> names = merchantBrandMapper.selectBatchIds(ids).stream()
                        .map(MerchantBrand::getBrandName).filter(Objects::nonNull).collect(Collectors.toList());
                    if (!names.isEmpty()) {
                        negotiation.setBrandName(String.join(",", names));
                    }
                }
            }

            // 设置默认值
            if (negotiation.getStatus() == null) {
                negotiation.setStatus(1);
            }
            if (negotiation.getSortOrder() == null) {
                negotiation.setSortOrder(0);
            }
            if (negotiation.getProbability() == null) {
                negotiation.setProbability(0);
            }
            if (!StringUtils.hasText(negotiation.getNegotiationType())) {
                negotiation.setNegotiationType("VISIT");
            }
            if (!StringUtils.hasText(negotiation.getResult())) {
                negotiation.setResult("CONTINUE");
            }
            if (negotiation.getNegotiationDate() == null) {
                negotiation.setNegotiationDate(LocalDateTime.now());
            }

            return this.save(negotiation);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("创建洽谈记录失败", e);
            throw BusinessException.systemError("创建洽谈记录失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean updateNegotiation(MerchantNegotiation negotiation) {
        try {
            if (negotiation == null || negotiation.getId() == null) {
                throw BusinessException.badRequest("洽谈ID不能为空");
            }

            // 检查洽谈记录是否存在
            MerchantNegotiation existingNegotiation = getNegotiationById(negotiation.getId());
            if (existingNegotiation == null) {
                throw BusinessException.notFound("洽谈记录不存在");
            }

            // 保持不能修改的字段
            negotiation.setCreateBy(existingNegotiation.getCreateBy());
            negotiation.setCreateTime(existingNegotiation.getCreateTime());

            return this.updateById(negotiation);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("更新洽谈记录失败", e);
            throw BusinessException.systemError("更新洽谈记录失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deleteNegotiation(Long id) {
        try {
            if (id == null) {
                throw BusinessException.badRequest("洽谈ID不能为空");
            }

            // 检查洽谈记录是否存在
            MerchantNegotiation negotiation = this.getById(id);
            if (negotiation == null) {
                throw BusinessException.notFound("洽谈记录不存在");
            }

            // 使用 removeById 让 MyBatis-Plus 全局逻辑删除生效
            return this.removeById(id);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("删除洽谈记录失败, id: {}", id, e);
            throw BusinessException.systemError("删除洽谈记录失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deleteNegotiations(List<Long> ids) {
        try {
            if (ids == null || ids.isEmpty()) {
                throw BusinessException.badRequest("洽谈ID列表不能为空");
            }

            // 使用 removeByIds 让 MyBatis-Plus 全局逻辑删除生效
            return this.removeByIds(ids);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("批量删除洽谈记录失败", e);
            throw BusinessException.systemError("批量删除洽谈记录失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean updateNegotiationStatus(Long id, Integer status) {
        try {
            if (id == null) {
                throw BusinessException.badRequest("洽谈ID不能为空");
            }
            if (status == null || (status != 0 && status != 1)) {
                throw BusinessException.badRequest("状态值无效");
            }

            // 检查洽谈记录是否存在
            MerchantNegotiation negotiation = getNegotiationById(id);
            if (negotiation == null) {
                throw BusinessException.notFound("洽谈记录不存在");
            }

            negotiation.setStatus(status);
            negotiation.setUpdateTime(LocalDateTime.now());
            return this.updateById(negotiation);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("更新洽谈记录状态失败, id: {}, status: {}", id, status, e);
            throw BusinessException.systemError("更新洽谈记录状态失败");
        }
    }

    @Override
    public List<MerchantNegotiation> getNegotiationsByMerchantId(Long merchantId) {
        try {
            if (merchantId == null) {
                throw BusinessException.badRequest("商户ID不能为空");
            }

            return merchantNegotiationMapper.selectNegotiationsByMerchantId(merchantId);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("根据商户ID获取洽谈记录列表失败, merchantId: {}", merchantId, e);
            throw BusinessException.systemError("获取洽谈记录列表失败");
        }
    }

    @Override
    public List<MerchantNegotiation> getNegotiationsByTaskId(Long taskId) {
        try {
            if (taskId == null) {
                throw BusinessException.badRequest("任务ID不能为空");
            }

            return merchantNegotiationMapper.selectNegotiationsByTaskId(taskId);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("根据任务ID获取洽谈记录列表失败, taskId: {}", taskId, e);
            throw BusinessException.systemError("获取洽谈记录列表失败");
        }
    }

    @Override
    public List<MerchantNegotiation> getNegotiationsByIntentionId(Long intentionId) {
        try {
            if (intentionId == null) {
                throw BusinessException.badRequest("意向ID不能为空");
            }

            // 第1步：按 intentionId 直接查询
            LambdaQueryWrapper<MerchantNegotiation> queryWrapper = new LambdaQueryWrapper<>();
            queryWrapper.eq(MerchantNegotiation::getDeleted, 0)
                    .eq(MerchantNegotiation::getIntentionId, intentionId)
                    .orderByDesc(MerchantNegotiation::getNegotiationDate);

            List<MerchantNegotiation> records = this.list(queryWrapper);

            // 第2步：如果按 intentionId 没查到，回退到按意向的 merchantId + assetId 查询
            if (records.isEmpty()) {
                MerchantIntention intention = merchantIntentionMapper.selectById(intentionId);
                if (intention != null && intention.getMerchantId() != null && intention.getAssetId() != null) {
                    LambdaQueryWrapper<MerchantNegotiation> fallbackWrapper = new LambdaQueryWrapper<>();
                    fallbackWrapper.eq(MerchantNegotiation::getDeleted, 0)
                            .eq(MerchantNegotiation::getMerchantId, intention.getMerchantId())
                            .eq(MerchantNegotiation::getAssetId, intention.getAssetId())
                            .orderByDesc(MerchantNegotiation::getNegotiationDate);
                    records = this.list(fallbackWrapper);
                }
            }

            // 补充商户名称
            if (!records.isEmpty()) {
                Set<Long> merchantIds = records.stream()
                        .map(MerchantNegotiation::getMerchantId)
                        .filter(Objects::nonNull)
                        .collect(Collectors.toSet());
                if (!merchantIds.isEmpty()) {
                    Map<Long, String> nameMap = merchantInfoMapper.selectBatchIds(merchantIds)
                            .stream()
                            .collect(Collectors.toMap(MerchantInfo::getId, MerchantInfo::getMerchantName, (a, b) -> a));
                    records.forEach(r -> r.setMerchantName(nameMap.get(r.getMerchantId())));
                }

                // 补充资产名称
                Set<Long> assetIds = records.stream()
                        .map(MerchantNegotiation::getAssetId)
                        .filter(Objects::nonNull)
                        .collect(Collectors.toSet());
                if (!assetIds.isEmpty()) {
                    Map<Long, String> assetNameMap = assetShopMapper.selectBatchIds(assetIds)
                            .stream()
                            .collect(Collectors.toMap(AssetShop::getId, AssetShop::getShopName, (a, b) -> a));
                    records.forEach(r -> r.setAssetName(assetNameMap.get(r.getAssetId())));
                }
            }

            return records;
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("根据意向ID获取洽谈记录列表失败, intentionId: {}", intentionId, e);
            throw BusinessException.systemError("获取洽谈记录列表失败");
        }
    }

    @Override
    public List<MerchantNegotiation> getNegotiationsByResult(String result) {
        try {
            if (!StringUtils.hasText(result)) {
                throw BusinessException.badRequest("洽谈结果不能为空");
            }

            return merchantNegotiationMapper.selectNegotiationsByResult(result);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("根据洽谈结果获取记录列表失败, result: {}", result, e);
            throw BusinessException.systemError("获取洽谈记录列表失败");
        }
    }

    @Override
    public List<MerchantNegotiation> getNegotiationsByNegotiator(String negotiator) {
        try {
            if (!StringUtils.hasText(negotiator)) {
                throw BusinessException.badRequest("洽谈负责人不能为空");
            }

            return merchantNegotiationMapper.selectNegotiationsByNegotiator(negotiator);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("根据洽谈负责人获取记录列表失败, negotiator: {}", negotiator, e);
            throw BusinessException.systemError("获取洽谈记录列表失败");
        }
    }

    @Override
    public List<MerchantNegotiation> getPendingFollowUps() {
        try {
            return merchantNegotiationMapper.selectPendingFollowUps();
        } catch (Exception e) {
            log.error("获取需要跟进的洽谈记录失败", e);
            throw BusinessException.systemError("获取需要跟进的洽谈记录失败");
        }
    }

    @Override
    public List<MerchantNegotiation> getRecentNegotiations(int limit) {
        try {
            return merchantNegotiationMapper.selectRecentNegotiations(limit);
        } catch (Exception e) {
            log.error("获取最近的洽谈记录失败, limit: {}", limit, e);
            throw BusinessException.systemError("获取最近洽谈记录失败");
        }
    }

    @Override
    public Map<String, Object> getNegotiationStatistics() {
        try {
            Map<String, Object> statistics = new HashMap<>();

            // 总洽谈记录数量
            long totalNegotiations = this.count();
            statistics.put("totalNegotiations", totalNegotiations);

            // 洽谈结果统计
            List<MerchantNegotiation> negotiations = this.list();
            Map<String, Long> resultStatistics = new HashMap<>();
            for (MerchantNegotiation negotiation : negotiations) {
                if (StringUtils.hasText(negotiation.getResult())) {
                    resultStatistics.merge(negotiation.getResult(), 1L, Long::sum);
                }
            }
            statistics.put("resultStatistics", resultStatistics);

            // 洽谈方式统计
            Map<String, Long> typeStatistics = new HashMap<>();
            for (MerchantNegotiation negotiation : negotiations) {
                if (StringUtils.hasText(negotiation.getNegotiationType())) {
                    typeStatistics.merge(negotiation.getNegotiationType(), 1L, Long::sum);
                }
            }
            statistics.put("typeStatistics", typeStatistics);

            // 需要跟进的洽谈数量
            LocalDate now = LocalDate.now();
            long pendingFollowUpCount = negotiations.stream()
                    .filter(n -> n.getDeleted() == 0)
                    .filter(n -> n.getFollowUpDate() != null && !n.getFollowUpDate().isBefore(now))
                    .filter(n -> "CONTINUE".equals(n.getResult()) || "NEGOTIATE".equals(n.getResult()))
                    .count();
            statistics.put("pendingFollowUpCount", pendingFollowUpCount);

            // 平均成功概率
            double avgProbability = negotiations.stream()
                    .filter(n -> n.getProbability() != null)
                    .mapToInt(MerchantNegotiation::getProbability)
                    .average()
                    .orElse(0.0);
            statistics.put("averageProbability", avgProbability);

            return statistics;
        } catch (Exception e) {
            log.error("获取洽谈记录统计信息失败", e);
            throw BusinessException.systemError("获取统计信息失败");
        }
    }

    /**
     * 补充洽谈记录的品牌信息
     * 策略：
     * 1. brandId 不为空 → 从品牌表查 brandName
     * 2. brandId 为空但 intentionId 不为空 → 从意向表反查品牌
     * 3. brandId 为空且 intentionId 为空 → 通过 merchantId + assetId 从意向表反查品牌
     */
    private void fillBrandInfo(List<MerchantNegotiation> records) {
        if (records == null || records.isEmpty()) return;

        // 第1步：有 brandId 但缺 brandName 的记录，从品牌表补充
        Set<Long> allBrandIds = new java.util.HashSet<>();
        records.stream()
                .filter(r -> !StringUtils.hasText(r.getBrandName()) && StringUtils.hasText(r.getBrandId()))
                .forEach(r -> {
                    for (String s : r.getBrandId().split(",")) {
                        try { allBrandIds.add(Long.parseLong(s.trim())); } catch (NumberFormatException e) { /* skip */ }
                    }
                });
        if (!allBrandIds.isEmpty()) {
            Map<Long, String> brandNameMap = merchantBrandMapper.selectBatchIds(allBrandIds)
                    .stream()
                    .collect(Collectors.toMap(MerchantBrand::getId, MerchantBrand::getBrandName, (a, b) -> a));
            records.stream()
                    .filter(r -> !StringUtils.hasText(r.getBrandName()) && StringUtils.hasText(r.getBrandId()))
                    .forEach(r -> {
                        java.util.List<String> names = new java.util.ArrayList<>();
                        for (String s : r.getBrandId().split(",")) {
                            try {
                                String name = brandNameMap.get(Long.parseLong(s.trim()));
                                if (name != null) names.add(name);
                            } catch (NumberFormatException e) { /* skip */ }
                        }
                        if (!names.isEmpty()) r.setBrandName(String.join(",", names));
                    });
        }

        // 第2步：brandId 为空的记录，尝试从意向表反查
        List<MerchantNegotiation> noBrand = records.stream()
                .filter(r -> !StringUtils.hasText(r.getBrandId()))
                .collect(Collectors.toList());
        if (noBrand.isEmpty()) return;

        // 2a: 有 intentionId 的，批量查意向
        Set<Long> intentionIds = noBrand.stream()
                .filter(r -> r.getIntentionId() != null)
                .map(MerchantNegotiation::getIntentionId)
                .collect(Collectors.toSet());
        if (!intentionIds.isEmpty()) {
            Map<Long, MerchantIntention> intentionMap = merchantIntentionMapper.selectBatchIds(intentionIds)
                    .stream()
                    .collect(Collectors.toMap(MerchantIntention::getId, i -> i, (a, b) -> a));
            for (MerchantNegotiation r : noBrand) {
                if (r.getIntentionId() != null) {
                    MerchantIntention intention = intentionMap.get(r.getIntentionId());
                    if (intention != null && StringUtils.hasText(intention.getBrandId())) {
                        r.setBrandId(intention.getBrandId());
                        r.setBrandName(intention.getBrandName());
                    }
                }
            }
        }

        // 2b: 仍然没有品牌的，通过 merchantId + assetId 从意向表查最新一条
        List<MerchantNegotiation> stillNoBrand = noBrand.stream()
                .filter(r -> !StringUtils.hasText(r.getBrandId()) && r.getMerchantId() != null && r.getAssetId() != null)
                .collect(Collectors.toList());
        for (MerchantNegotiation r : stillNoBrand) {
            try {
                MerchantIntention intention = merchantIntentionMapper.selectOne(
                        new LambdaQueryWrapper<MerchantIntention>()
                                .eq(MerchantIntention::getMerchantId, r.getMerchantId())
                                .eq(MerchantIntention::getAssetId, r.getAssetId())
                                .isNotNull(MerchantIntention::getBrandId)
                                .ne(MerchantIntention::getBrandId, "")
                                .eq(MerchantIntention::getDeleted, 0)
                                .orderByDesc(MerchantIntention::getCreateTime)
                                .last("LIMIT 1")
                );
                if (intention != null && StringUtils.hasText(intention.getBrandId())) {
                    r.setBrandId(intention.getBrandId());
                    r.setBrandName(intention.getBrandName());
                    // 同时补充品牌名称（意向表中可能也没有）
                    if (!StringUtils.hasText(r.getBrandName())) {
                        Set<Long> ids = new java.util.HashSet<>();
                        for (String s : intention.getBrandId().split(",")) {
                            try { ids.add(Long.parseLong(s.trim())); } catch (NumberFormatException e) { /* skip */ }
                        }
                        if (!ids.isEmpty()) {
                            java.util.List<String> names = merchantBrandMapper.selectBatchIds(ids).stream()
                                .map(MerchantBrand::getBrandName).filter(Objects::nonNull).collect(Collectors.toList());
                            if (!names.isEmpty()) r.setBrandName(String.join(",", names));
                        }
                    }
                }
            } catch (Exception e) {
                log.debug("反查品牌信息失败, negotiationId: {}", r.getId(), e);
            }
        }
    }

    private static final ObjectMapper objectMapper = new ObjectMapper();

    /**
     * 补充带看铺位名称列表
     */
    private void fillViewingAssetNames(List<MerchantNegotiation> records) {
        if (records == null || records.isEmpty()) return;

        for (MerchantNegotiation record : records) {
            if (!StringUtils.hasText(record.getViewingAssetIds())) continue;
            try {
                // 解析 JSON 数组，兼容字符串和数字类型 ID
                com.fasterxml.jackson.databind.JsonNode arr = objectMapper.readTree(record.getViewingAssetIds());
                if (arr.isArray() && arr.size() > 0) {
                    Set<Long> ids = new HashSet<>();
                    for (com.fasterxml.jackson.databind.JsonNode node : arr) {
                        ids.add(node.asLong());
                    }
                    if (!ids.isEmpty()) {
                        List<String> names = assetShopMapper.selectBatchIds(ids)
                                .stream()
                                .map(AssetShop::getShopName)
                                .filter(Objects::nonNull)
                                .collect(Collectors.toList());
                        record.setViewingAssetNames(names);
                    }
                }
            } catch (Exception e) {
                log.debug("解析带看铺位ID列表失败, negotiationId: {}", record.getId(), e);
            }
        }
    }
}
