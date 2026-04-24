package com.mallmanagesystem.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.mallmanagesystem.common.BusinessException;
import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.entity.*;
import com.mallmanagesystem.mapper.MerchantPlacementMapper;
import com.mallmanagesystem.service.IAssetShopService;
import com.mallmanagesystem.service.IAssetFloorService;
import com.mallmanagesystem.service.IBaseBusinessTypeService;
import com.mallmanagesystem.service.IMerchantBrandService;
import com.mallmanagesystem.service.IMerchantPlacementService;
import com.mallmanagesystem.service.IMerchantIntentionService;

import com.mallmanagesystem.util.DataScopeHelper;
import com.mallmanagesystem.util.SecurityUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 品牌落位Service实现类
 *
 * @author system
 * @version 1.0.0
 * @since 2026-02-18
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MerchantPlacementServiceImpl extends ServiceImpl<MerchantPlacementMapper, MerchantPlacement> implements IMerchantPlacementService {

    private final MerchantPlacementMapper merchantPlacementMapper;
    private final IAssetShopService assetShopService;
    private final IAssetFloorService assetFloorService;
    private final com.mallmanagesystem.service.IAssetBuildingService assetBuildingService;
    private final IMerchantBrandService merchantBrandService;
    private final IBaseBusinessTypeService baseBusinessTypeService;
    private final IMerchantIntentionService merchantIntentionService;
    private final com.mallmanagesystem.service.IMerchantInfoService merchantInfoService;
    private final DataScopeHelper dataScopeHelper;

    @Override
    public PageResult<MerchantPlacement> getPlacementPage(Integer page, Integer size, Long buildingId, Long floorId,
                                                           Long businessTypeId, String placementStatus,
                                                           String approvalStatus, String placementType,
                                                           String brandLevel, String keyword) {
        try {
            // 新逻辑：返回铺位列表（包含落位信息）
            // 1. 获取铺位列表
            List<AssetShop> shops;
            if (floorId != null) {
                // 指定楼层
                shops = assetShopService.getShopsByFloorId(floorId);
            } else if (buildingId != null) {
                // 指定建筑物（但未指定楼层）
                shops = assetShopService.getShopsByBuildingId(buildingId);
            } else {
                // 未指定楼层和建筑物时，按用户所属组织获取铺位
                shops = getShopsWithOrgFilter();
            }

            if (shops.isEmpty()) {
                return PageResult.of(Collections.emptyList(), 0L, size, page);
            }

            // 2. 按业态筛选铺位
            if (businessTypeId != null) {
                shops = shops.stream()
                        .filter(shop -> businessTypeId.equals(shop.getBusinessTypeId()))
                        .collect(Collectors.toList());
            }

            // 3. 获取这些铺位的落位信息
            List<Long> shopIds = shops.stream().map(AssetShop::getId).collect(Collectors.toList());
            LambdaQueryWrapper<MerchantPlacement> placementWrapper = new LambdaQueryWrapper<>();
            placementWrapper.in(MerchantPlacement::getShopId, shopIds)
                           .eq(MerchantPlacement::getStatus, "PLACED")
                           .eq(MerchantPlacement::getDeleted, 0);
            List<MerchantPlacement> placements = this.list(placementWrapper);

            // 加载落位的关联信息（品牌、业态等）
            loadRelatedInfo(placements);

            // 构建铺位ID到落位列表的映射（一个铺位可能有多个品牌落位）
            Map<Long, List<MerchantPlacement>> placementMap = placements.stream()
                    .collect(Collectors.groupingBy(MerchantPlacement::getShopId));

            // 4. 批量加载楼层和业态信息
            Set<Long> floorIds = shops.stream()
                    .map(AssetShop::getFloorId)
                    .filter(Objects::nonNull)
                    .collect(Collectors.toSet());
            Set<Long> businessTypeIds = shops.stream()
                    .map(AssetShop::getBusinessTypeId)
                    .filter(Objects::nonNull)
                    .collect(Collectors.toSet());
            // 也加入落位记录的业态ID（落位业态可能和铺位规划业态不同）
            for (MerchantPlacement p : placements) {
                if (p.getBusinessTypeId() != null) {
                    businessTypeIds.add(p.getBusinessTypeId());
                }
            }

            Map<Long, AssetFloor> floorMap = new HashMap<>();
            Map<Long, BaseBusinessType> businessTypeMap = new HashMap<>();

            // 加载楼层信息及关联建筑物
            if (!floorIds.isEmpty()) {
                List<AssetFloor> floors = assetFloorService.listByIds(floorIds);
                // 加载建筑物信息
                Set<Long> buildingIds = floors.stream()
                        .map(AssetFloor::getBuildingId)
                        .filter(Objects::nonNull)
                        .collect(Collectors.toSet());
                if (!buildingIds.isEmpty()) {
                    Map<Long, com.mallmanagesystem.entity.AssetBuilding> buildingMap =
                            assetBuildingService.listByIds(buildingIds).stream()
                                    .collect(Collectors.toMap(com.mallmanagesystem.entity.AssetBuilding::getId, b -> b, (a, b) -> a));
                    floors.forEach(f -> {
                        if (f.getBuildingId() != null) {
                            f.setBuilding(buildingMap.get(f.getBuildingId()));
                        }
                    });
                }
                floorMap = floors.stream().collect(Collectors.toMap(AssetFloor::getId, f -> f, (a, b) -> a));
            }

            // 加载业态信息
            if (!businessTypeIds.isEmpty()) {
                List<BaseBusinessType> businessTypes = baseBusinessTypeService.listByIds(businessTypeIds);
                businessTypeMap = businessTypes.stream().collect(Collectors.toMap(BaseBusinessType::getId, bt -> bt, (a, b) -> a));
            }

            // 5. 为每个铺位创建结果对象
            List<MerchantPlacement> results = new ArrayList<>();
            for (AssetShop shop : shops) {
                // 设置铺位的楼层和业态关联
                if (shop.getFloorId() != null) {
                    shop.setFloor(floorMap.get(shop.getFloorId()));
                }

                List<MerchantPlacement> shopPlacements = placementMap.get(shop.getId());
                if (shopPlacements != null && !shopPlacements.isEmpty()) {
                    // 已落位的铺位 - 取首选品牌作为主记录
                    MerchantPlacement primaryPlacement = shopPlacements.stream()
                            .filter(p -> p.getPriority() != null && p.getPriority() == 1)
                            .findFirst()
                            .orElse(shopPlacements.get(0));

                    primaryPlacement.setShop(shop);
                    // 后备：如果 loadRelatedInfo 未能加载业态，从 businessTypeMap 补充
                    if (primaryPlacement.getBusinessType() == null && primaryPlacement.getBusinessTypeId() != null) {
                        primaryPlacement.setBusinessType(businessTypeMap.get(primaryPlacement.getBusinessTypeId()));
                    }
                    // 附加所有落位品牌（包含首选、次选、备选）
                    primaryPlacement.setAllPlacements(shopPlacements);
                    results.add(primaryPlacement);
                } else {
                    // 未落位的铺位 - 创建一个占位对象
                    MerchantPlacement placeholder = new MerchantPlacement();
                    placeholder.setShopId(shop.getId());
                    placeholder.setBusinessTypeId(shop.getBusinessTypeId());
                    placeholder.setStatus("UNPLACED");
                    placeholder.setShop(shop);

                    // 设置业态信息
                    if (shop.getBusinessTypeId() != null) {
                        placeholder.setBusinessType(businessTypeMap.get(shop.getBusinessTypeId()));
                    }

                    results.add(placeholder);
                }
            }

            // 6. 筛选：按落位状态
            if (StringUtils.hasText(placementStatus)) {
                results = results.stream()
                        .filter(p -> placementStatus.equals(p.getStatus()))
                        .collect(Collectors.toList());
            }

            // 7. 筛选：按品牌等级
            if (StringUtils.hasText(brandLevel)) {
                results = results.stream()
                        .filter(p -> p.getBrand() != null && brandLevel.equals(p.getBrand().getBrandLevel()))
                        .collect(Collectors.toList());
            }

            // 8. 分页
            int total = results.size();
            int fromIndex = (page - 1) * size;
            int toIndex = Math.min(fromIndex + size, total);

            if (fromIndex >= total) {
                return PageResult.of(Collections.emptyList(), (long) total, size, page);
            }

            List<MerchantPlacement> pagedResults = results.subList(fromIndex, toIndex);
            return PageResult.of(pagedResults, (long) total, page, size);

        } catch (Exception e) {
            log.error("分页查询落位列表失败", e);
            throw BusinessException.systemError("查询落位列表失败");
        }
    }

    @Override
    public MerchantPlacement getPlacementById(Long id) {
        try {
            if (id == null) {
                throw BusinessException.badRequest("落位ID不能为空");
            }

            MerchantPlacement placement = this.getById(id);
            if (placement == null || placement.getDeleted() == 1) {
                throw BusinessException.notFound("落位不存在");
            }

            loadRelatedInfo(placement);
            return placement;
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("根据ID获取落位详情失败, id: {}", id, e);
            throw BusinessException.systemError("获取落位详情失败");
        }
    }

    @Override
    public MerchantPlacement getActiveByShopId(Long shopId) {
        try {
            if (shopId == null) {
                return null;
            }
            LambdaQueryWrapper<MerchantPlacement> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(MerchantPlacement::getShopId, shopId)
                   .eq(MerchantPlacement::getDeleted, 0)
                   .eq(MerchantPlacement::getStatus, "PLACED")
                   .last("LIMIT 1");
            return this.getOne(wrapper);
        } catch (Exception e) {
            log.error("根据铺位ID获取有效落位失败, shopId: {}", shopId, e);
            return null;
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean createPlacement(MerchantPlacement placement) {
        try {
            if (placement == null) {
                throw BusinessException.badRequest("落位信息不能为空");
            }

            // 验证必填字段
            if (placement.getShopId() == null) {
                throw BusinessException.badRequest("铺位ID不能为空");
            }
            if (placement.getBrandId() == null) {
                throw BusinessException.badRequest("品牌ID不能为空");
            }
            if (placement.getBusinessTypeId() == null) {
                throw BusinessException.badRequest("业态ID不能为空");
            }

            // 验证铺位是否存在
            AssetShop shop = assetShopService.getShopById(placement.getShopId());
            if (shop == null) {
                throw BusinessException.notFound("铺位不存在");
            }

            // 验证品牌是否存在
            MerchantBrand brand = merchantBrandService.getBrandById(placement.getBrandId());
            if (brand == null) {
                throw BusinessException.notFound("品牌不存在");
            }

            // 设置默认落位类型
            if (placement.getPlacementType() == null) {
                placement.setPlacementType("PRIMARY");
            }

            // 检查铺位是否已有同类型有效落位
            if (hasActivePlacementByType(placement.getShopId(), placement.getPlacementType())) {
                throw BusinessException.badRequest("该铺位已有" + getPlacementTypeName(placement.getPlacementType()) + "落位，请先删除后再添加");
            }

            // 验证业态一致性
            if (!validateBusinessType(placement.getShopId(), placement.getBusinessTypeId())) {
                log.warn("落位业态与铺位规划业态不一致, shopId: {}, businessTypeId: {}",
                    placement.getShopId(), placement.getBusinessTypeId());
            }

            // 设置默认值
            if (placement.getPlacementType() == null) {
                placement.setPlacementType("PRIMARY");
            }
            if (placement.getPriority() == null) {
                placement.setPriority(1);
            }
            if (placement.getStatus() == null) {
                placement.setStatus("PLACED");
            }
            if (placement.getRentCalculation() == null) {
                placement.setRentCalculation("FIXED");
            }

            // 保存落位
            boolean result = this.save(placement);

            // 更新铺位的业态ID（用于业态规划统计）
            if (result && placement.getBusinessTypeId() != null) {
                try {
                    shop.setBusinessTypeId(placement.getBusinessTypeId());
                    assetShopService.updateById(shop);
                    log.info("更新铺位业态, shopId: {}, businessTypeId: {}", shop.getId(), placement.getBusinessTypeId());
                } catch (Exception e) {
                    log.warn("更新铺位业态失败, shopId: {}", shop.getId(), e);
                }
            }

            return result;
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("创建落位失败", e);
            throw BusinessException.systemError("创建落位失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean updatePlacement(MerchantPlacement placement) {
        try {
            if (placement == null || placement.getId() == null) {
                throw BusinessException.badRequest("落位ID不能为空");
            }

            MerchantPlacement existingPlacement = getPlacementById(placement.getId());
            if (existingPlacement == null) {
                throw BusinessException.notFound("落位不存在");
            }

            // 保持不能修改的字段
            placement.setCreateBy(existingPlacement.getCreateBy());
            placement.setCreateTime(existingPlacement.getCreateTime());

            return this.updateById(placement);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("更新落位失败", e);
            throw BusinessException.systemError("更新落位失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deletePlacement(Long id) {
        try {
            if (id == null) {
                throw BusinessException.badRequest("落位ID不能为空");
            }

            MerchantPlacement placement = getPlacementById(id);
            if (placement == null) {
                throw BusinessException.notFound("落位不存在");
            }

            return this.removeById(id);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("删除落位失败, id: {}", id, e);
            throw BusinessException.systemError("删除落位失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deletePlacements(List<Long> ids) {
        try {
            if (ids == null || ids.isEmpty()) {
                throw BusinessException.badRequest("落位ID列表不能为空");
            }

            return this.removeByIds(ids);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("批量删除落位失败", e);
            throw BusinessException.systemError("批量删除落位失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean assignPlacement(Long shopId, Long brandId, Long businessTypeId, Long merchantId,
                                   BigDecimal proposedRent, BigDecimal placementArea,
                                   java.time.LocalDate startDate, java.time.LocalDate endDate) {
        try {
            log.info("分配落位, shopId: {}, brandId: {}, businessTypeId: {}", shopId, brandId, businessTypeId);

            MerchantPlacement placement = new MerchantPlacement();
            placement.setShopId(shopId);
            placement.setBrandId(brandId);
            placement.setBusinessTypeId(businessTypeId);
            placement.setMerchantId(merchantId);
            placement.setProposedRent(proposedRent);
            placement.setPlacementType("PRIMARY");
            placement.setPriority(1);
            placement.setStatus("PLACED");
            placement.setRentCalculation("FIXED");

            return createPlacement(placement);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("分配落位失败", e);
            throw BusinessException.systemError("分配落位失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean replacePlacement(Long shopId, Long newBrandId, Long newBusinessTypeId,
                                    Long newMerchantId, BigDecimal proposedRent, BigDecimal placementArea) {
        try {
            log.info("替换落位, shopId: {}, newBrandId: {}", shopId, newBrandId);

            // 取消现有有效落位
            MerchantPlacement existingPlacement = getActiveByShopId(shopId);
            if (existingPlacement != null) {
                existingPlacement.setStatus("CANCELLED");
                updatePlacement(existingPlacement);
            }

            // 创建新落位
            return assignPlacement(shopId, newBrandId, newBusinessTypeId, newMerchantId,
                proposedRent, placementArea, null, null);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("替换落位失败", e);
            throw BusinessException.systemError("替换落位失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean clearPlacement(Long shopId) {
        try {
            log.info("清空落位, shopId: {}", shopId);

            // 将所有有效落位标记为取消
            LambdaUpdateWrapper<MerchantPlacement> updateWrapper = new LambdaUpdateWrapper<>();
            updateWrapper.eq(MerchantPlacement::getShopId, shopId)
                        .eq(MerchantPlacement::getStatus, "PLACED")
                        .eq(MerchantPlacement::getDeleted, 0)
                        .set(MerchantPlacement::getStatus, "CANCELLED");

            boolean result = this.update(updateWrapper);

            // 清空铺位的业态信息（因为业态是根据落位设置的）
            // 注意：必须使用 LambdaUpdateWrapper 显式 set null，
            // 因为 updateById 默认忽略 null 字段（FieldStrategy.NOT_NULL）
            try {
                AssetShop shop = assetShopService.getShopById(shopId);
                if (shop != null && shop.getBusinessTypeId() != null) {
                    com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper<AssetShop> shopUpdate =
                            new com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper<>();
                    shopUpdate.eq(AssetShop::getId, shopId)
                              .set(AssetShop::getBusinessTypeId, null);
                    assetShopService.update(shopUpdate);
                    log.info("清空铺位业态, shopId: {}", shopId);
                }
            } catch (Exception e) {
                log.warn("清空铺位业态失败, shopId: {}", shopId, e);
            }

            return result;
        } catch (Exception e) {
            log.error("清空落位失败, shopId: {}", shopId, e);
            throw BusinessException.systemError("清空落位失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int batchUpdateStatus(List<Long> ids, String status) {
        try {
            if (ids == null || ids.isEmpty()) {
                throw BusinessException.badRequest("落位ID列表不能为空");
            }

            LambdaUpdateWrapper<MerchantPlacement> updateWrapper = new LambdaUpdateWrapper<>();
            updateWrapper.in(MerchantPlacement::getId, ids)
                        .set(MerchantPlacement::getStatus, status);

            return this.update(updateWrapper) ? ids.size() : 0;
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("批量更新落位状态失败", e);
            throw BusinessException.systemError("批量更新落位状态失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean approvePlacement(Long id, String approvalStatus, String approvalRemark) {
        // 新设计简化了审批流程，直接更新状态
        try {
            if (id == null) {
                throw BusinessException.badRequest("落位ID不能为空");
            }

            MerchantPlacement placement = getPlacementById(id);

            // 根据审批结果更新状态
            if ("APPROVED".equals(approvalStatus)) {
                placement.setStatus("PLACED");
            } else if ("REJECTED".equals(approvalStatus)) {
                placement.setStatus("CANCELLED");
            }

            if (StringUtils.hasText(approvalRemark)) {
                placement.setRemark(approvalRemark);
            }

            return updatePlacement(placement);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("审批落位失败, id: {}", id, e);
            throw BusinessException.systemError("审批落位失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean convertFromIntention(Long intentionId) {
        // TODO: 实现从意向转换
        log.info("从意向转换落位, intentionId: {}", intentionId);
        return true;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean generateFromContract(Long contractId) {
        // TODO: 实现从合同生成
        log.info("从合同生成落位, contractId: {}", contractId);
        return true;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean updatePosition(Long id, BigDecimal positionX, BigDecimal positionY) {
        // 新设计没有坐标字段，暂时忽略
        log.info("更新可视化坐标, id: {}", id);
        return true;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean updateVisualConfig(Long id, String visualConfig) {
        // 新设计没有visualConfig字段，暂时忽略
        log.info("更新可视化配置, id: {}", id);
        return true;
    }

    @Override
    public Map<String, Object> getFloorPlacementOverview(Long floorId) {
        try {
            // 获取铺位列表
            List<AssetShop> shops;
            if (floorId != null) {
                // 指定楼层时获取该楼层的铺位
                shops = assetShopService.getShopsByFloorId(floorId);
            } else {
                // 未指定楼层时，按用户所属组织获取铺位
                shops = getShopsWithOrgFilter();
            }
            int totalShops = shops.size();

            // 统计已落位的铺位数和品牌数
            int placedShops = 0;
            int placedBrands = 0;
            if (!shops.isEmpty()) {
                List<Long> shopIds = shops.stream().map(AssetShop::getId).collect(Collectors.toList());
                // 已落位铺位数（按shop_id去重，一个铺位可能有多个品牌落位）
                QueryWrapper<MerchantPlacement> shopWrapper = new QueryWrapper<>();
                shopWrapper.select("DISTINCT shop_id")
                       .in("shop_id", shopIds)
                       .eq("status", "PLACED")
                       .eq("deleted", 0);
                placedShops = this.listObjs(shopWrapper).size();
                // 已落位品牌数（落位记录总数）
                LambdaQueryWrapper<MerchantPlacement> brandWrapper = new LambdaQueryWrapper<>();
                brandWrapper.in(MerchantPlacement::getShopId, shopIds)
                       .eq(MerchantPlacement::getStatus, "PLACED")
                       .eq(MerchantPlacement::getDeleted, 0);
                placedBrands = (int) this.count(brandWrapper);
            }

            Map<String, Object> result = new HashMap<>();
            result.put("totalShops", totalShops);
            result.put("placedShops", placedShops);
            result.put("placedBrands", placedBrands);
            result.put("placementRate", totalShops > 0 ? (double) placedShops / totalShops * 100 : 0);
            result.put("byBusinessType", new ArrayList<>());

            return result;
        } catch (Exception e) {
            log.error("获取楼层落位概览统计失败, floorId: {}", floorId, e);
            throw BusinessException.systemError("获取落位概览统计失败");
        }
    }

    @Override
    public List<Map<String, Object>> getPlacementByBusinessType(Long floorId) {
        // 简化实现，返回空列表
        return new ArrayList<>();
    }

    @Override
    public List<MerchantPlacement> getActivePlacementsByShopId(Long shopId) {
        try {
            if (shopId == null) {
                return Collections.emptyList();
            }
            LambdaQueryWrapper<MerchantPlacement> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(MerchantPlacement::getShopId, shopId)
                   .eq(MerchantPlacement::getDeleted, 0)
                   .and(w -> w
                       // 模拟落位：PLACED状态
                       .nested(n -> n.eq(MerchantPlacement::getStatus, "PLACED")
                                     .and(nn -> nn.isNull(MerchantPlacement::getIsFormal)
                                                  .or().eq(MerchantPlacement::getIsFormal, 0)))
                       // 正式落位：所有未取消状态
                       .or().nested(n -> n.eq(MerchantPlacement::getIsFormal, 1)
                                          .ne(MerchantPlacement::getStatus, "CANCELLED"))
                   )
                   .orderByDesc(MerchantPlacement::getIsFormal)
                   .orderByAsc(MerchantPlacement::getPriority);
            List<MerchantPlacement> placements = this.list(wrapper);
            loadRelatedInfo(placements);
            return placements;
        } catch (Exception e) {
            log.error("根据铺位ID获取所有有效落位失败, shopId: {}", shopId, e);
            return Collections.emptyList();
        }
    }

    @Override
    public boolean hasActivePlacement(Long shopId) {
        try {
            if (shopId == null) {
                return false;
            }
            LambdaQueryWrapper<MerchantPlacement> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(MerchantPlacement::getShopId, shopId)
                   .eq(MerchantPlacement::getStatus, "PLACED")
                   .eq(MerchantPlacement::getDeleted, 0);
            return this.count(wrapper) > 0;
        } catch (Exception e) {
            log.error("检查铺位是否有有效落位失败, shopId: {}", shopId, e);
            return false;
        }
    }

    @Override
    public boolean validateBusinessType(Long shopId, Long businessTypeId) {
        try {
            if (shopId == null || businessTypeId == null) {
                return false;
            }

            AssetShop shop = assetShopService.getShopById(shopId);
            if (shop == null) {
                return false;
            }

            return Objects.equals(shop.getBusinessTypeId(), businessTypeId);
        } catch (Exception e) {
            log.error("验证落位业态一致性失败, shopId: {}, businessTypeId: {}", shopId, businessTypeId, e);
            return false;
        }
    }

    // ========== 私有方法 ==========

    /**
     * 按用户所属组织获取铺位列表（组织维度数据权限过滤）
     * 非总公司用户只获取其所属组织的铺位，总公司用户获取所有铺位。
     */
    private List<AssetShop> getShopsWithOrgFilter() {
        Long userId = SecurityUtils.getCurrentUserId();
        Long deptId = SecurityUtils.getCurrentDeptId();
        Long orgId = SecurityUtils.getCurrentOrgId();
        Integer orgLevel = SecurityUtils.getCurrentOrgLevel();

        DataScopeHelper.DataScopeContext ctx = dataScopeHelper.resolveContext(userId, deptId, orgId, orgLevel);

        if (ctx.getOrgLevel() != null && ctx.getOrgLevel() != 1 && ctx.getOrgId() != null) {
            // 非总公司用户，只获取其所属组织的铺位
            return assetShopService.getShopsByOrgId(ctx.getOrgId());
        } else {
            // 总公司用户可查看所有铺位
            return assetShopService.getAllShops();
        }
    }

    private void loadRelatedInfo(MerchantPlacement placement) {
        if (placement == null) {
            return;
        }

        if (placement.getShopId() != null) {
            try {
                AssetShop shop = assetShopService.getShopById(placement.getShopId());
                // 加载楼层和建筑物信息
                if (shop != null && shop.getFloorId() != null) {
                    AssetFloor floor = assetFloorService.getById(shop.getFloorId());
                    if (floor != null) {
                        shop.setFloor(floor);
                        if (floor.getBuildingId() != null) {
                            AssetBuilding building = assetBuildingService.getById(floor.getBuildingId());
                            floor.setBuilding(building);
                        }
                    }
                }
                placement.setShop(shop);
            } catch (Exception e) {
                log.warn("加载铺位信息失败, shopId: {}", placement.getShopId());
            }
        }

        if (placement.getBrandId() != null) {
            try {
                MerchantBrand brand = merchantBrandService.getBrandById(placement.getBrandId());
                placement.setBrand(brand);
            } catch (Exception e) {
                log.warn("加载品牌信息失败, brandId: {}", placement.getBrandId());
            }
        }

        if (placement.getBusinessTypeId() != null) {
            try {
                BaseBusinessType businessType = baseBusinessTypeService.getById(placement.getBusinessTypeId());
                placement.setBusinessType(businessType);
            } catch (Exception e) {
                log.warn("加载业态信息失败, businessTypeId: {}", placement.getBusinessTypeId());
            }
        }

        if (placement.getMerchantId() != null && placement.getMerchant() == null) {
            try {
                com.mallmanagesystem.entity.MerchantInfo merchant = merchantInfoService.getMerchantById(placement.getMerchantId());
                placement.setMerchant(merchant);
            } catch (Exception e) {
                log.warn("加载商户信息失败, merchantId: {}", placement.getMerchantId());
            }
        }

        if (placement.getIntentionId() != null && placement.getIntention() == null) {
            try {
                com.mallmanagesystem.entity.MerchantIntention intention = merchantIntentionService.getIntentionById(placement.getIntentionId());
                placement.setIntention(intention);
            } catch (Exception e) {
                log.warn("加载意向信息失败, intentionId: {}", placement.getIntentionId());
            }
        }
    }

    private void loadRelatedInfo(List<MerchantPlacement> placements) {
        if (placements == null || placements.isEmpty()) {
            return;
        }
        for (MerchantPlacement placement : placements) {
            loadRelatedInfo(placement);
        }
    }

    /**
     * 检查铺位是否已有指定类型的有效落位
     */
    private boolean hasActivePlacementByType(Long shopId, String placementType) {
        try {
            if (shopId == null || placementType == null) {
                return false;
            }
            LambdaQueryWrapper<MerchantPlacement> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(MerchantPlacement::getShopId, shopId)
                   .eq(MerchantPlacement::getPlacementType, placementType)
                   .eq(MerchantPlacement::getStatus, "PLACED")
                   .eq(MerchantPlacement::getDeleted, 0);
            return this.count(wrapper) > 0;
        } catch (Exception e) {
            log.error("检查铺位类型落位失败, shopId: {}, type: {}", shopId, placementType, e);
            return false;
        }
    }

    /**
     * 获取落位类型名称
     */
    private String getPlacementTypeName(String placementType) {
        if (placementType == null) return "";
        switch (placementType) {
            case "PRIMARY": return "首选";
            case "SECONDARY": return "次选";
            case "ALTERNATIVE": return "备选";
            default: return placementType;
        }
    }

    // ========================================
    // 正式落位相关方法实现
    // ========================================

    @Override
    public List<MerchantPlacement> getCandidates() {
        try {
            // 查询已确认的意向（意向确认即可落位）
            List<MerchantIntention> confirmedIntentions = merchantIntentionService.list(
                new LambdaQueryWrapper<MerchantIntention>()
                    .eq(MerchantIntention::getConfirmationStatus, "CONFIRMED")
                    .eq(MerchantIntention::getIntentionStatus, "ACTIVE")
                    .eq(MerchantIntention::getDeleted, 0)
                    .orderByDesc(MerchantIntention::getCreateTime)
            );

            // 过滤掉已有正式落位的意向
            List<MerchantPlacement> candidates = new ArrayList<>();
            for (MerchantIntention intention : confirmedIntentions) {
                long formalCount = this.count(
                    new LambdaQueryWrapper<MerchantPlacement>()
                        .eq(MerchantPlacement::getIntentionId, intention.getId())
                        .eq(MerchantPlacement::getIsFormal, 1)
                        .eq(MerchantPlacement::getDeleted, 0)
                        .ne(MerchantPlacement::getStatus, "CANCELLED")
                );
                if (formalCount == 0) {
                    MerchantPlacement p = new MerchantPlacement();
                    p.setIntentionId(intention.getId());
                    p.setShopId(intention.getAssetId());
                    p.setMerchantId(intention.getMerchantId());
                    p.setBrandId(intention.getBrandId() != null && !intention.getBrandId().isEmpty()
                        ? Long.parseLong(intention.getBrandId().split(",")[0].trim()) : null);
                    p.setProposedRent(intention.getProposedRent());
                    p.setStatus("CANDIDATE");
                    // 直接携带意向对象，Controller 从中取名称字段
                    p.setIntention(intention);
                    candidates.add(p);
                }
            }
            return candidates;
        } catch (Exception e) {
            log.error("获取可落位意向列表失败", e);
            throw BusinessException.systemError("获取可落位意向列表失败");
        }
    }

    @Override
    public String validatePlacement(Long intentionId, Long shopId) {
        try {
            if (intentionId == null) {
                return "意向ID不能为空";
            }
            if (shopId == null) {
                return "铺位ID不能为空";
            }

            MerchantIntention intention = merchantIntentionService.getIntentionById(intentionId);
            if (intention == null) {
                return "意向不存在";
            }

            // 校验1：意向确认状态必须为CONFIRMED
            if (!"CONFIRMED".equals(intention.getConfirmationStatus())) {
                return "意向确认状态必须为已确认";
            }

            // 校验2：铺位未被占用（已有正式落位且状态为PLACED）
            if (hasActivePlacement(shopId)) {
                return "铺位已被占用";
            }

            return null;
        } catch (BusinessException e) {
            return e.getMessage();
        } catch (Exception e) {
            log.error("校验正式落位前置条件失败, intentionId: {}, shopId: {}", intentionId, shopId, e);
            return "校验失败";
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean createFormalPlacement(Long intentionId, Long shopId, LocalDate startDate,
                                        String engineeringRequirements, String remark) {
        try {
            // 前置校验
            String validationResult = validatePlacement(intentionId, shopId);
            if (validationResult != null) {
                throw BusinessException.badRequest(validationResult);
            }

            // 获取意向信息
            MerchantIntention intention = merchantIntentionService.getIntentionById(intentionId);

            // 检查是否已有正式落位
            LambdaQueryWrapper<MerchantPlacement> queryWrapper = new LambdaQueryWrapper<>();
            queryWrapper.eq(MerchantPlacement::getIntentionId, intentionId)
                    .eq(MerchantPlacement::getIsFormal, 1)
                    .eq(MerchantPlacement::getDeleted, 0);
            long count = this.count(queryWrapper);
            if (count > 0) {
                throw BusinessException.badRequest("该意向已存在正式落位");
            }

            // 获取铺位信息
            AssetShop shop = assetShopService.getShopById(shopId);

            // 创建正式落位
            MerchantPlacement placement = new MerchantPlacement();
            placement.setPlacementNo(generateFormalPlacementNo());
            placement.setShopId(shopId);
            placement.setBrandId(intention.getBrandId() != null && !intention.getBrandId().isEmpty()
                ? Long.parseLong(intention.getBrandId().split(",")[0].trim()) : null);
            placement.setMerchantId(intention.getMerchantId());
            // businessTypeId 优先从意向获取，若为空则从铺位获取
            Long bizTypeId = intention.getBusinessTypeId();
            if (bizTypeId == null && shop != null) {
                bizTypeId = shop.getBusinessTypeId();
            }
            placement.setBusinessTypeId(bizTypeId);
            placement.setPlacementType("PRIMARY");
            placement.setPriority(1);
            placement.setProposedRent(intention.getProposedRent());
            placement.setRentCalculation(intention.getRentCalculation());
            placement.setCommissionRate(intention.getCommissionRate());
            placement.setGuaranteedAmount(intention.getGuaranteedAmount());
            placement.setIntentionId(intentionId);
            placement.setStatus("PLACED");
            placement.setIsFormal(1);
            placement.setFormalPlacementNo(placement.getPlacementNo());
            placement.setStartDate(startDate);
            placement.setEngineeringRequirements(engineeringRequirements);
            placement.setWorkflowStatus("DRAFT");
            placement.setRemark(remark);

            return this.save(placement);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("发起正式落位失败, intentionId: {}, shopId: {}", intentionId, shopId, e);
            throw BusinessException.systemError("发起正式落位失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean effectPlacement(Long id) {
        try {
            if (id == null) {
                throw BusinessException.badRequest("落位ID不能为空");
            }

            // 检查落位是否存在
            MerchantPlacement placement = getPlacementById(id);
            if (placement == null) {
                throw BusinessException.notFound("落位不存在");
            }

            // 检查是否为正式落位
            if (placement.getIsFormal() == null || placement.getIsFormal() != 1) {
                throw BusinessException.badRequest("只能对正式落位进行生效操作");
            }

            // 检查落位状态（PLACED状态才能生效）
            if (!"PLACED".equals(placement.getStatus())) {
                throw BusinessException.badRequest("当前状态不允许生效");
            }

            // 落位生效
            placement.setStatus("EFFECTIVE");
            placement.setEffectiveTime(LocalDateTime.now());
            placement.setWorkflowStatus("EFFECTED");

            return this.updateById(placement);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("落位生效失败, id: {}", id, e);
            throw BusinessException.systemError("落位生效失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean cancelPlacement(Long id, String reason) {
        try {
            if (id == null) {
                throw BusinessException.badRequest("落位ID不能为空");
            }

            // 检查落位是否存在
            MerchantPlacement placement = getPlacementById(id);
            if (placement == null) {
                throw BusinessException.notFound("落位不存在");
            }

            // 检查状态：只有未生效的落位可以取消
            if ("EFFECTED".equals(placement.getWorkflowStatus())) {
                throw BusinessException.badRequest("已生效的落位不能取消");
            }

            // 取消落位
            placement.setStatus("CANCELLED");
            placement.setWorkflowStatus("CANCELLED");
            placement.setRemark(reason);

            return this.updateById(placement);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("取消落位失败, id: {}", id, e);
            throw BusinessException.systemError("取消落位失败");
        }
    }

    @Override
    public String generateFormalPlacementNo() {
        try {
            // 生成格式: FP + yyyyMMdd + 4位序号
            String dateStr = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
            String prefix = "FP" + dateStr;

            // 查询今天已生成的落位单数量
            int count = Math.toIntExact(merchantPlacementMapper.selectCount(
                    new LambdaQueryWrapper<MerchantPlacement>()
                            .likeRight(MerchantPlacement::getFormalPlacementNo, prefix)
            ));

            // 生成新序号
            String sequence = String.format("%04d", count + 1);
            return prefix + sequence;
        } catch (Exception e) {
            log.error("生成正式落位编号失败", e);
            throw BusinessException.systemError("生成落位编号失败");
        }
    }
}
