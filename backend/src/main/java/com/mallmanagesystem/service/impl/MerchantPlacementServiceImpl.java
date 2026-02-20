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
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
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

    @Override
    public PageResult<MerchantPlacement> getPlacementPage(Integer page, Integer size, Long floorId,
                                                           Long businessTypeId, String placementStatus,
                                                           String approvalStatus, String placementType,
                                                           String brandLevel, String keyword) {
        try {
            // 新逻辑：返回铺位列表（包含落位信息）
            // 1. 获取铺位列表
            List<AssetShop> shops;
            if (floorId != null) {
                shops = assetShopService.getShopsByFloorId(floorId);
            } else {
                shops = assetShopService.getAllShops();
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

            // 构建铺位ID到落位的映射
            Map<Long, MerchantPlacement> placementMap = placements.stream()
                    .collect(Collectors.toMap(MerchantPlacement::getShopId, p -> p, (a, b) -> a));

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

                MerchantPlacement placement = placementMap.get(shop.getId());
                if (placement != null) {
                    // 已落位的铺位 - 设置shop信息（包含楼层）
                    placement.setShop(shop);
                    // 后备：如果 loadRelatedInfo 未能加载业态，从 businessTypeMap 补充
                    if (placement.getBusinessType() == null && placement.getBusinessTypeId() != null) {
                        placement.setBusinessType(businessTypeMap.get(placement.getBusinessTypeId()));
                    }
                    results.add(placement);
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
            // 获取所有铺位或指定楼层的铺位
            List<AssetShop> shops;
            if (floorId != null) {
                shops = assetShopService.getShopsByFloorId(floorId);
            } else {
                // floorId为null时获取所有铺位
                shops = assetShopService.getAllShops();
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
                   .eq(MerchantPlacement::getStatus, "PLACED")
                   .eq(MerchantPlacement::getDeleted, 0)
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

    private void loadRelatedInfo(MerchantPlacement placement) {
        if (placement == null) {
            return;
        }

        if (placement.getShopId() != null) {
            try {
                AssetShop shop = assetShopService.getShopById(placement.getShopId());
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
}
