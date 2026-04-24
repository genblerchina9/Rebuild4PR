package com.mallmanagesystem.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.mallmanagesystem.common.BusinessException;
import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.entity.AssetShop;
import com.mallmanagesystem.entity.MerchantBrand;
import com.mallmanagesystem.entity.MerchantIntention;
import com.mallmanagesystem.mapper.PlacementMapper;
import com.mallmanagesystem.service.IAssetShopService;
import com.mallmanagesystem.service.IMerchantBrandService;
import com.mallmanagesystem.service.IMerchantIntentionService;
import com.mallmanagesystem.service.IPlacementService;
import com.mallmanagesystem.vo.PlacementListVO;
import com.mallmanagesystem.vo.PlacementOverviewVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 模拟落位Service实现类
 *
 * @author system
 * @version 1.0.0
 * @since 2026-02-15
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PlacementServiceImpl implements IPlacementService {

    private final PlacementMapper placementMapper;
    private final IMerchantIntentionService merchantIntentionService;
    private final IAssetShopService assetShopService;
    private final IMerchantBrandService merchantBrandService;

    /**
     * 获取概览统计
     */
    @Override
    public PlacementOverviewVO getOverview(Long floorId) {
        try {
            // 1. 查询总体统计
            Map<String, Object> overview = placementMapper.selectPlacementOverview(floorId);
            int totalShops = getIntValue(overview, "totalShops");
            int placedShops = getIntValue(overview, "placedShops");
            BigDecimal placementRate = BigDecimal.ZERO;
            if (totalShops > 0) {
                placementRate = BigDecimal.valueOf(placedShops)
                        .multiply(BigDecimal.valueOf(100))
                        .divide(BigDecimal.valueOf(totalShops), 1, RoundingMode.HALF_UP);
            }

            // 2. 查询按业态统计
            List<Map<String, Object>> byBusinessType = placementMapper.selectPlacementByBusinessType(floorId);
            List<PlacementOverviewVO.BusinessTypePlacement> businessTypePlacements = byBusinessType.stream()
                    .map(row -> {
                        int total = getIntValue(row, "total");
                        int placed = getIntValue(row, "placed");
                        BigDecimal rate = BigDecimal.ZERO;
                        if (total > 0) {
                            rate = BigDecimal.valueOf(placed)
                                    .multiply(BigDecimal.valueOf(100))
                                    .divide(BigDecimal.valueOf(total), 1, RoundingMode.HALF_UP);
                        }
                        return PlacementOverviewVO.BusinessTypePlacement.builder()
                                .businessTypeName(getStringValue(row, "businessTypeName"))
                                .total(total)
                                .placed(placed)
                                .rate(rate)
                                .build();
                    })
                    .collect(Collectors.toList());

            return PlacementOverviewVO.builder()
                    .totalShops(totalShops)
                    .placedShops(placedShops)
                    .placementRate(placementRate)
                    .byBusinessType(businessTypePlacements)
                    .build();
        } catch (Exception e) {
            log.error("获取落位概览统计失败, floorId: {}", floorId, e);
            throw BusinessException.systemError("获取落位概览统计失败: " + e.getMessage());
        }
    }

    /**
     * 分页查询落位列表
     */
    @Override
    public PageResult<PlacementListVO> getPlacementPage(Integer page, Integer size, Long floorId,
                                                         String businessTypeName, Boolean placed,
                                                         String brandLevel, String keyword) {
        try {
            // 查询总数
            long total = placementMapper.countPlacementList(floorId, businessTypeName, placed, brandLevel, keyword);
            if (total == 0) {
                return PageResult.of(Collections.emptyList(), 0, size, page);
            }

            // 查询全量列表（MyBatis XML 中未做分页，这里通过 subList 实现内存分页）
            List<PlacementListVO> allList = placementMapper.selectPlacementList(floorId, businessTypeName, placed, brandLevel, keyword);

            // 内存分页
            int fromIndex = (page - 1) * size;
            int toIndex = Math.min(fromIndex + size, allList.size());
            if (fromIndex >= allList.size()) {
                return PageResult.of(Collections.emptyList(), total, size, page);
            }
            List<PlacementListVO> records = allList.subList(fromIndex, toIndex);

            return PageResult.of(records, total, size, page);
        } catch (Exception e) {
            log.error("分页查询落位列表失败", e);
            throw BusinessException.systemError("查询落位列表失败: " + e.getMessage());
        }
    }

    /**
     * 分配落位（创建意向，来源标识"模拟落位"）
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void assignPlacement(Long shopId, Long brandId, Long businessTypeId, Long merchantId, BigDecimal proposedRent) {
        log.info("分配落位, shopId: {}, brandId: {}, businessTypeId: {}, merchantId: {}", shopId, brandId, businessTypeId, merchantId);

        // 1. 验证铺位
        AssetShop shop = assetShopService.getShopById(shopId);
        if (shop == null) {
            throw BusinessException.notFound("铺位不存在");
        }

        // 2. 检查是否已有有效意向
        List<MerchantIntention> existingIntentions = merchantIntentionService.getIntentionsByAssetId(shopId, null);
        boolean hasActive = existingIntentions.stream()
                .anyMatch(i -> "ACTIVE".equals(i.getIntentionStatus()) || "CONVERTED".equals(i.getIntentionStatus()));
        if (hasActive) {
            throw BusinessException.badRequest("该铺位已有有效意向，请先清空或替换");
        }

        // 3. 验证品牌
        MerchantBrand brand = merchantBrandService.getBrandById(brandId);
        if (brand == null) {
            throw BusinessException.notFound("品牌不存在");
        }

        // 4. 创建意向
        MerchantIntention intention = buildPlacementIntention(shopId, brandId, businessTypeId, merchantId, proposedRent, shop);
        boolean result = merchantIntentionService.createIntention(intention);
        if (!result) {
            throw BusinessException.systemError("创建落位意向失败");
        }

        // 5. 更新铺位状态为预留
        if ("AVAILABLE".equals(shop.getStatus())) {
            assetShopService.updateShopStatus(shopId, "RESERVED");
        }

        log.info("分配落位成功, shopId: {}, intentionId: {}", shopId, intention.getId());
    }

    /**
     * 替换品牌（取消旧意向 + 创建新意向）
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void replacePlacement(Long shopId, Long newBrandId, Long newBusinessTypeId, Long newMerchantId, BigDecimal proposedRent) {
        log.info("替换落位, shopId: {}, newBrandId: {}, newBusinessTypeId: {}, newMerchantId: {}", shopId, newBrandId, newBusinessTypeId, newMerchantId);

        // 1. 验证铺位
        AssetShop shop = assetShopService.getShopById(shopId);
        if (shop == null) {
            throw BusinessException.notFound("铺位不存在");
        }

        // 2. 取消现有有效意向
        cancelActiveIntentions(shopId);

        // 3. 验证新品牌
        MerchantBrand brand = merchantBrandService.getBrandById(newBrandId);
        if (brand == null) {
            throw BusinessException.notFound("新品牌不存在");
        }

        // 4. 创建新意向
        MerchantIntention intention = buildPlacementIntention(shopId, newBrandId, newBusinessTypeId, newMerchantId, proposedRent, shop);
        boolean result = merchantIntentionService.createIntention(intention);
        if (!result) {
            throw BusinessException.systemError("创建新落位意向失败");
        }

        // 5. 确保铺位状态为预留
        if ("AVAILABLE".equals(shop.getStatus())) {
            assetShopService.updateShopStatus(shopId, "RESERVED");
        }

        log.info("替换落位成功, shopId: {}, newIntentionId: {}", shopId, intention.getId());
    }

    /**
     * 清空落位（取消意向）
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void clearPlacement(Long shopId) {
        log.info("清空落位, shopId: {}", shopId);

        // 1. 验证铺位
        AssetShop shop = assetShopService.getShopById(shopId);
        if (shop == null) {
            throw BusinessException.notFound("铺位不存在");
        }

        // 2. 取消所有有效意向
        int cancelledCount = cancelActiveIntentions(shopId);
        if (cancelledCount == 0) {
            log.warn("铺位没有有效的落位意向, shopId: {}", shopId);
        }

        // 3. 恢复铺位状态为可用
        if ("RESERVED".equals(shop.getStatus())) {
            assetShopService.updateShopStatus(shopId, "AVAILABLE");
        }

        log.info("清空落位成功, shopId: {}, 取消意向数: {}", shopId, cancelledCount);
    }

    /**
     * 获取候选品牌（按面积和业态匹配排序）
     */
    @Override
    public List<MerchantBrand> getCandidateBrands(Long shopId) {
        try {
            // 1. 获取铺位信息
            AssetShop shop = assetShopService.getShopById(shopId);
            if (shop == null) {
                throw BusinessException.notFound("铺位不存在");
            }

            BigDecimal shopArea = shop.getArea();

            // 2. 查询所有有效品牌
            LambdaQueryWrapper<MerchantBrand> queryWrapper = new LambdaQueryWrapper<>();
            queryWrapper.eq(MerchantBrand::getDeleted, 0)
                    .eq(MerchantBrand::getStatus, 1)
                    .orderByDesc(MerchantBrand::getIsPreferred)
                    .orderByAsc(MerchantBrand::getSortOrder);

            List<MerchantBrand> allBrands = merchantBrandService.list(queryWrapper);

            if (shopArea == null || shopArea.compareTo(BigDecimal.ZERO) <= 0) {
                // 如果铺位面积未知，返回所有品牌
                return allBrands;
            }

            // 3. 按面积匹配排序：优先展示面积范围包含铺位面积的品牌
            List<MerchantBrand> matchedBrands = new ArrayList<>();
            List<MerchantBrand> unmatchedBrands = new ArrayList<>();

            for (MerchantBrand brand : allBrands) {
                boolean areaMatched = isAreaMatched(brand, shopArea);
                if (areaMatched) {
                    matchedBrands.add(brand);
                } else {
                    unmatchedBrands.add(brand);
                }
            }

            // 匹配的品牌排在前面
            matchedBrands.addAll(unmatchedBrands);
            return matchedBrands;
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("获取候选品牌失败, shopId: {}", shopId, e);
            throw BusinessException.systemError("获取候选品牌失败: " + e.getMessage());
        }
    }

    // ========== 私有方法 ==========

    /**
     * 构建模拟落位意向实体
     */
    private MerchantIntention buildPlacementIntention(Long shopId, Long brandId, Long businessTypeId,
                                                      Long merchantId, BigDecimal proposedRent, AssetShop shop) {
        MerchantIntention intention = new MerchantIntention();

        // 生成意向编号
        String intentionNo = generatePlacementIntentionNo();
        intention.setIntentionNo(intentionNo);

        // 基本信息
        intention.setAssetId(shopId);
        intention.setAssetType("SHOP");
        intention.setMerchantId(merchantId);
        intention.setBrandId(brandId != null ? brandId.toString() : null);
        intention.setBusinessTypeId(businessTypeId);

        // 租金和面积
        intention.setProposedRent(proposedRent != null ? proposedRent : BigDecimal.ZERO);
        intention.setProposedArea(shop.getArea());

        // 日期
        intention.setIntentionDate(LocalDate.now());

        // 默认值
        intention.setIntentionStatus("ACTIVE");
        intention.setPaymentMethod("MONTHLY");
        intention.setRentCalculation("FIXED");
        intention.setRentFreePeriod(0);
        intention.setDepositAmount(BigDecimal.ZERO);
        intention.setStatus(1);
        intention.setSortOrder(0);

        // 标识来源为模拟落位
        intention.setRemark("【模拟落位】系统自动创建");

        return intention;
    }

    /**
     * 生成模拟落位意向编号
     */
    private String generatePlacementIntentionNo() {
        String date = LocalDate.now().toString().replace("-", "");
        String random = String.format("%04X", new Random().nextInt(65536));
        return "PLC" + date + random;
    }

    /**
     * 取消铺位的所有有效意向
     *
     * @return 取消的意向数量
     */
    private int cancelActiveIntentions(Long shopId) {
        List<MerchantIntention> intentions = merchantIntentionService.getIntentionsByAssetId(shopId, null);
        int count = 0;
        for (MerchantIntention intention : intentions) {
            if ("ACTIVE".equals(intention.getIntentionStatus())) {
                merchantIntentionService.cancelIntention(intention.getId(), "模拟落位替换/清空");
                count++;
            }
        }
        return count;
    }

    /**
     * 判断品牌面积需求是否匹配铺位面积
     */
    private boolean isAreaMatched(MerchantBrand brand, BigDecimal shopArea) {
        BigDecimal minArea = brand.getMinArea();
        BigDecimal maxArea = brand.getMaxArea();

        if (minArea == null && maxArea == null) {
            // 没有面积限制，视为匹配
            return true;
        }

        boolean minOk = (minArea == null || shopArea.compareTo(minArea) >= 0);
        boolean maxOk = (maxArea == null || shopArea.compareTo(maxArea) <= 0);

        return minOk && maxOk;
    }

    /**
     * 从Map中安全获取int值
     */
    private int getIntValue(Map<String, Object> map, String key) {
        if (map == null || !map.containsKey(key) || map.get(key) == null) {
            return 0;
        }
        Object val = map.get(key);
        if (val instanceof Number) {
            return ((Number) val).intValue();
        }
        try {
            return Integer.parseInt(val.toString());
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    /**
     * 从Map中安全获取String值
     */
    private String getStringValue(Map<String, Object> map, String key) {
        if (map == null || !map.containsKey(key) || map.get(key) == null) {
            return "";
        }
        return map.get(key).toString();
    }
}
