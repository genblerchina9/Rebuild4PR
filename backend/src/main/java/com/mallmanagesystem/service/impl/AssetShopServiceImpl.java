package com.mallmanagesystem.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.mallmanagesystem.common.BusinessException;
import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.entity.AssetBuilding;
import com.mallmanagesystem.entity.AssetFloor;
import com.mallmanagesystem.entity.AssetShop;
import com.mallmanagesystem.mapper.AssetBuildingMapper;
import com.mallmanagesystem.mapper.AssetFloorMapper;
import com.mallmanagesystem.mapper.AssetShopMapper;
import com.mallmanagesystem.service.IAssetShopService;
import com.mallmanagesystem.service.ICodeRuleService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 铺位Service实现类
 *
 * @author system
 * @version 1.0.0
 * @since 2025-01-11
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AssetShopServiceImpl extends ServiceImpl<AssetShopMapper, AssetShop> implements IAssetShopService {

    private final AssetShopMapper assetShopMapper;
    private final AssetBuildingMapper assetBuildingMapper;
    private final AssetFloorMapper assetFloorMapper;
    private final ICodeRuleService codeRuleService;

    @Override
    public PageResult<AssetShop> getShopPage(Integer page, Integer size, String keyword, String status) {
        try {
            LambdaQueryWrapper<AssetShop> queryWrapper = new LambdaQueryWrapper<>();
            queryWrapper.eq(AssetShop::getDeleted, 0);

            // 关键词搜索
            if (StringUtils.hasText(keyword)) {
                queryWrapper.and(wrapper -> wrapper
                    .like(AssetShop::getShopName, keyword)
                    .or()
                    .like(AssetShop::getShopCode, keyword)
                );
            }

            // 状态筛选
            if (StringUtils.hasText(status)) {
                queryWrapper.eq(AssetShop::getStatus, status);
            }

            // 排序
            queryWrapper.orderByAsc(AssetShop::getSortOrder)
                      .orderByDesc(AssetShop::getCreateTime);

            // 分页查询
            IPage<AssetShop> pageInfo = new Page<>(page, size);
            pageInfo = this.page(pageInfo, queryWrapper);

            // 回填建筑名称和楼层名称
            for (AssetShop shop : pageInfo.getRecords()) {
                if (shop.getBuildingId() != null) {
                    AssetBuilding building = assetBuildingMapper.selectById(shop.getBuildingId());
                    if (building != null) {
                        shop.setBuildingName(building.getBuildingName());
                    }
                }
                if (shop.getFloorId() != null) {
                    AssetFloor floor = assetFloorMapper.selectById(shop.getFloorId());
                    if (floor != null) {
                        shop.setFloorName(floor.getFloorName());
                    }
                }
            }

            return PageResult.of(pageInfo.getRecords(), pageInfo.getTotal(), page, size);
        } catch (Exception e) {
            log.error("分页查询铺位列表失败", e);
            throw BusinessException.systemError("查询铺位列表失败");
        }
    }

    @Override
    public List<AssetShop> getAllShops() {
        return getAllShops(null);
    }

    @Override
    public List<AssetShop> getAllShops(String status) {
        try {
            LambdaQueryWrapper<AssetShop> queryWrapper = new LambdaQueryWrapper<>();
            queryWrapper.eq(AssetShop::getDeleted, 0);
            if (status != null && !status.isEmpty()) {
                queryWrapper.eq(AssetShop::getStatus, status);
            }
            queryWrapper.orderByAsc(AssetShop::getSortOrder)
                      .orderByDesc(AssetShop::getCreateTime);

            return this.list(queryWrapper);
        } catch (Exception e) {
            log.error("获取所有铺位列表失败", e);
            throw BusinessException.systemError("获取铺位列表失败");
        }
    }

    @Override
    public AssetShop getShopById(Long id) {
        try {
            if (id == null) {
                throw BusinessException.badRequest("铺位ID不能为空");
            }

            AssetShop shop = this.getById(id);
            if (shop == null || shop.getDeleted() == 1) {
                throw BusinessException.notFound("铺位不存在");
            }

            return shop;
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("根据ID获取铺位详情失败, id: {}", id, e);
            throw BusinessException.systemError("获取铺位详情失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean createShop(AssetShop shop) {
        try {
            if (shop == null) {
                throw BusinessException.badRequest("铺位信息不能为空");
            }

            // 验证必填字段
            if (!StringUtils.hasText(shop.getShopName())) {
                throw BusinessException.badRequest("铺位名称不能为空");
            }
            if (shop.getBuildingId() == null) {
                throw BusinessException.badRequest("建筑物ID不能为空");
            }
            if (shop.getFloorId() == null) {
                throw BusinessException.badRequest("楼层ID不能为空");
            }

            // 检查建筑物是否存在
            AssetBuilding building = assetBuildingMapper.selectById(shop.getBuildingId());
            if (building == null || building.getDeleted() == 1) {
                throw BusinessException.notFound("建筑物不存在");
            }

            // 检查楼层是否存在
            AssetFloor floor = assetFloorMapper.selectById(shop.getFloorId());
            if (floor == null || floor.getDeleted() == 1) {
                throw BusinessException.notFound("楼层不存在");
            }

            // 自动生成铺位编码（如果未提供）
            if (!StringUtils.hasText(shop.getShopCode())) {
                String floorCode = floor.getFloorCode();
                if (floorCode != null && !floorCode.isEmpty()) {
                    String generatedCode = codeRuleService.generateNextCode("SHOP", floorCode);
                    shop.setShopCode(generatedCode);
                    log.info("自动生成铺位编码: {}", generatedCode);
                } else {
                    throw BusinessException.badRequest("楼层编码为空，无法自动生成铺位编码");
                }
            }

            // 检查楼层是否属于该建筑物
            if (!Objects.equals(floor.getBuildingId(), shop.getBuildingId())) {
                throw BusinessException.badRequest("楼层不属于该建筑物");
            }

            // 校验资产面积不超过楼层剩余可租面积
            BigDecimal existingAssetArea = BigDecimal.ZERO;
            LambdaQueryWrapper<AssetShop> queryWrapper = new LambdaQueryWrapper<>();
            queryWrapper.eq(AssetShop::getFloorId, shop.getFloorId())
                        .eq(AssetShop::getDeleted, 0);
            List<AssetShop> existingShops = assetShopMapper.selectList(queryWrapper);
            for (AssetShop existing : existingShops) {
                if (existing.getArea() != null) {
                    existingAssetArea = existingAssetArea.add(existing.getArea());
                }
            }
            BigDecimal floorRentableArea = floor.getRentableArea() != null ? floor.getRentableArea() : BigDecimal.ZERO;
            BigDecimal remainingRentableArea = floorRentableArea.subtract(existingAssetArea);
            if (shop.getArea() != null && shop.getArea().compareTo(remainingRentableArea) > 0) {
                throw BusinessException.badRequest("资产面积不能超过楼层剩余可租面积，楼层剩余可租面积：" + remainingRentableArea + " 平方米");
            }

            // 检查铺位编码是否已存在
            if (checkShopCodeExists(shop.getShopCode(), shop.getFloorId(), null)) {
                throw BusinessException.badRequest("铺位编码已存在");
            }

            // 继承所属建筑物的组织ID（通过楼层追溯）
            if (shop.getOrgId() == null) {
                if (floor.getOrgId() != null) {
                    shop.setOrgId(floor.getOrgId());
                } else if (building.getOrgId() != null) {
                    shop.setOrgId(building.getOrgId());
                }
            }

            // 设置默认值
            if (!StringUtils.hasText(shop.getStatus())) {
                shop.setStatus("AVAILABLE");
            }
            if (shop.getSortOrder() == null) {
                shop.setSortOrder(0);
            }
            if (shop.getArea() == null) {
                shop.setArea(BigDecimal.ZERO);
            }
            if (shop.getRentableArea() == null) {
                shop.setRentableArea(BigDecimal.ZERO);
            }
            if (!StringUtils.hasText(shop.getShopType())) {
                shop.setShopType("RETAIL");
            }

            return this.save(shop);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("创建铺位失败", e);
            throw BusinessException.systemError("创建铺位失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean updateShop(AssetShop shop) {
        try {
            if (shop == null || shop.getId() == null) {
                throw BusinessException.badRequest("铺位ID不能为空");
            }

            // 检查铺位是否存在
            AssetShop existingShop = getShopById(shop.getId());
            if (existingShop == null) {
                throw BusinessException.notFound("铺位不存在");
            }

            // 验证必填字段
            if (!StringUtils.hasText(shop.getShopName())) {
                throw BusinessException.badRequest("铺位名称不能为空");
            }
            if (!StringUtils.hasText(shop.getShopCode())) {
                throw BusinessException.badRequest("铺位编码不能为空");
            }

            // 如果修改了建筑物或楼层，需要验证
            if (shop.getBuildingId() != null && !Objects.equals(existingShop.getBuildingId(), shop.getBuildingId())) {
                AssetBuilding building = assetBuildingMapper.selectById(shop.getBuildingId());
                if (building == null || building.getDeleted() == 1) {
                    throw BusinessException.notFound("建筑物不存在");
                }
            }

            if (shop.getFloorId() != null && !Objects.equals(existingShop.getFloorId(), shop.getFloorId())) {
                AssetFloor floor = assetFloorMapper.selectById(shop.getFloorId());
                if (floor == null || floor.getDeleted() == 1) {
                    throw BusinessException.notFound("楼层不存在");
                }
                // 检查楼层是否属于该建筑物
                Long buildingId = shop.getBuildingId() != null ? shop.getBuildingId() : existingShop.getBuildingId();
                if (!Objects.equals(floor.getBuildingId(), buildingId)) {
                    throw BusinessException.badRequest("楼层不属于该建筑物");
                }
            }

            // 检查铺位编码是否已存在（排除当前铺位）
            Long floorId = shop.getFloorId() != null ? shop.getFloorId() : existingShop.getFloorId();
            if (!Objects.equals(existingShop.getShopCode(), shop.getShopCode()) &&
                checkShopCodeExists(shop.getShopCode(), floorId, shop.getId())) {
                throw BusinessException.badRequest("铺位编码已存在");
            }

            // 校验资产面积不超过楼层剩余可租面积（编辑时排除自身）
            if (shop.getArea() != null) {
                AssetFloor floorForCheck = assetFloorMapper.selectById(floorId);
                if (floorForCheck != null) {
                    LambdaQueryWrapper<AssetShop> areaQueryWrapper = new LambdaQueryWrapper<>();
                    areaQueryWrapper.eq(AssetShop::getFloorId, floorId)
                                .eq(AssetShop::getDeleted, 0)
                                .ne(AssetShop::getId, shop.getId());
                    List<AssetShop> otherShops = assetShopMapper.selectList(areaQueryWrapper);
                    BigDecimal otherArea = otherShops.stream()
                        .filter(s -> s.getArea() != null)
                        .map(AssetShop::getArea)
                        .reduce(BigDecimal.ZERO, BigDecimal::add);
                    BigDecimal floorRentableArea = floorForCheck.getRentableArea() != null ? floorForCheck.getRentableArea() : BigDecimal.ZERO;
                    BigDecimal remainingRentableArea = floorRentableArea.subtract(otherArea);
                    if (shop.getArea().compareTo(remainingRentableArea) > 0) {
                        throw BusinessException.badRequest("资产面积不能超过楼层剩余可租面积，楼层剩余可租面积：" + remainingRentableArea + " 平方米");
                    }
                }
            }

            // 保持不能修改的字段
            shop.setCreateBy(existingShop.getCreateBy());
            shop.setCreateTime(existingShop.getCreateTime());

            return this.updateById(shop);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("更新铺位失败", e);
            throw BusinessException.systemError("更新铺位失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deleteShop(Long id) {
        try {
            if (id == null) {
                throw BusinessException.badRequest("铺位ID不能为空");
            }

            // 检查铺位是否存在
            AssetShop shop = getShopById(id);
            if (shop == null) {
                throw BusinessException.notFound("铺位不存在");
            }

            // TODO: 检查是否有关联的合同，如果有则不能删除
            // 这里暂时不做关联检查，实际项目中需要加上

            // 逻辑删除 - 使用 LambdaUpdateWrapper 直接更新 deleted 字段
            return this.update(new LambdaUpdateWrapper<AssetShop>()
                    .eq(AssetShop::getId, id)
                    .set(AssetShop::getDeleted, 1)
                    .set(AssetShop::getUpdateTime, LocalDateTime.now()));
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("删除铺位失败, id: {}", id, e);
            throw BusinessException.systemError("删除铺位失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deleteShops(List<Long> ids) {
        try {
            if (ids == null || ids.isEmpty()) {
                throw BusinessException.badRequest("铺位ID列表不能为空");
            }

            boolean result = true;
            for (Long id : ids) {
                if (!deleteShop(id)) {
                    result = false;
                }
            }
            return result;
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("批量删除铺位失败", e);
            throw BusinessException.systemError("批量删除铺位失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean updateShopStatus(Long id, String status) {
        try {
            if (id == null) {
                throw BusinessException.badRequest("铺位ID不能为空");
            }
            if (!StringUtils.hasText(status)) {
                throw BusinessException.badRequest("状态值不能为空");
            }

            // 验证状态值
            if (!isValidStatus(status)) {
                throw BusinessException.badRequest("状态值无效，必须是AVAILABLE、RENTED、MAINTENANCE或RESERVED");
            }

            // 检查铺位是否存在
            AssetShop shop = getShopById(id);
            if (shop == null) {
                throw BusinessException.notFound("铺位不存在");
            }

            shop.setStatus(status);
            shop.setUpdateTime(LocalDateTime.now());
            return this.updateById(shop);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("更新铺位状态失败, id: {}, status: {}", id, status, e);
            throw BusinessException.systemError("更新铺位状态失败");
        }
    }

    @Override
    public boolean checkShopCodeExists(String code, Long floorId, Long excludeId) {
        try {
            if (!StringUtils.hasText(code)) {
                return false;
            }

            int count = assetShopMapper.checkShopCodeExists(code, floorId, excludeId);
            return count > 0;
        } catch (Exception e) {
            log.error("检查铺位编码是否存在失败, code: {}, floorId: {}, excludeId: {}", code, floorId, excludeId, e);
            return false;
        }
    }

    @Override
    public List<AssetShop> getShopsByFloorId(Long floorId) {
        try {
            if (floorId == null) {
                throw BusinessException.badRequest("楼层ID不能为空");
            }

            return assetShopMapper.selectShopsByFloorId(floorId);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("根据楼层ID获取铺位列表失败, floorId: {}", floorId, e);
            throw BusinessException.systemError("获取铺位列表失败");
        }
    }

    @Override
    public List<AssetShop> getShopsByBuildingId(Long buildingId) {
        try {
            if (buildingId == null) {
                throw BusinessException.badRequest("建筑物ID不能为空");
            }

            return assetShopMapper.selectShopsByBuildingId(buildingId);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("根据建筑物ID获取铺位列表失败, buildingId: {}", buildingId, e);
            throw BusinessException.systemError("获取铺位列表失败");
        }
    }

    @Override
    public List<AssetShop> getShopsByStatus(String status) {
        try {
            if (!StringUtils.hasText(status)) {
                throw BusinessException.badRequest("状态不能为空");
            }

            LambdaQueryWrapper<AssetShop> queryWrapper = new LambdaQueryWrapper<>();
            queryWrapper.eq(AssetShop::getDeleted, 0)
                      .eq(AssetShop::getStatus, status)
                      .orderByAsc(AssetShop::getSortOrder)
                      .orderByDesc(AssetShop::getCreateTime);

            return this.list(queryWrapper);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("根据状态获取铺位列表失败, status: {}", status, e);
            throw BusinessException.systemError("获取铺位列表失败");
        }
    }

    @Override
    public List<AssetShop> getShopsWithPolicy() {
        try {
            LambdaQueryWrapper<AssetShop> queryWrapper = new LambdaQueryWrapper<>();
            queryWrapper.eq(AssetShop::getDeleted, 0)
                      .isNotNull(AssetShop::getPolicyId)
                      .orderByAsc(AssetShop::getSortOrder)
                      .orderByDesc(AssetShop::getCreateTime);

            return this.list(queryWrapper);
        } catch (Exception e) {
            log.error("获取有政策的铺位列表失败", e);
            throw BusinessException.systemError("获取铺位列表失败");
        }
    }

    @Override
    public Map<String, Object> getShopStatistics(Long floorId, Long buildingId) {
        try {
            Map<String, Object> statistics = new HashMap<>();

            LambdaQueryWrapper<AssetShop> queryWrapper = new LambdaQueryWrapper<>();
            queryWrapper.eq(AssetShop::getDeleted, 0);

            if (floorId != null) {
                queryWrapper.eq(AssetShop::getFloorId, floorId);
            }
            if (buildingId != null) {
                queryWrapper.eq(AssetShop::getBuildingId, buildingId);
            }

            List<AssetShop> shops = this.list(queryWrapper);

            // 总铺位数量
            statistics.put("totalShops", shops.size());

            // 各状态铺位数量
            long availableCount = shops.stream().filter(s -> "AVAILABLE".equals(s.getStatus())).count();
            long rentedCount = shops.stream().filter(s -> "RENTED".equals(s.getStatus())).count();
            long maintenanceCount = shops.stream().filter(s -> "MAINTENANCE".equals(s.getStatus())).count();
            long reservedCount = shops.stream().filter(s -> "RESERVED".equals(s.getStatus())).count();

            statistics.put("availableShops", availableCount);
            statistics.put("rentedShops", rentedCount);
            statistics.put("maintenanceShops", maintenanceCount);
            statistics.put("reservedShops", reservedCount);

            // 总面积和可租面积
            BigDecimal totalArea = shops.stream()
                    .filter(s -> s.getArea() != null)
                    .map(AssetShop::getArea)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            statistics.put("totalArea", totalArea);

            BigDecimal totalRentableArea = shops.stream()
                    .filter(s -> s.getRentableArea() != null)
                    .map(AssetShop::getRentableArea)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            statistics.put("totalRentableArea", totalRentableArea);

            return statistics;
        } catch (Exception e) {
            log.error("获取铺位统计信息失败, floorId: {}, buildingId: {}", floorId, buildingId, e);
            throw BusinessException.systemError("获取统计信息失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int batchUpdateStatus(Long[] shopIds, String status) {
        try {
            if (shopIds == null || shopIds.length == 0) {
                throw BusinessException.badRequest("铺位ID列表不能为空");
            }
            if (!StringUtils.hasText(status)) {
                throw BusinessException.badRequest("状态值不能为空");
            }

            if (!isValidStatus(status)) {
                throw BusinessException.badRequest("状态值无效");
            }

            int count = 0;
            for (Long shopId : shopIds) {
                if (updateShopStatus(shopId, status)) {
                    count++;
                }
            }
            return count;
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("批量更新铺位状态失败", e);
            throw BusinessException.systemError("批量更新状态失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean updateShopPosition(Long shopId, String positionJson) {
        try {
            if (shopId == null) {
                throw BusinessException.badRequest("铺位ID不能为空");
            }
            if (!StringUtils.hasText(positionJson)) {
                throw BusinessException.badRequest("位置信息不能为空");
            }

            AssetShop shop = getShopById(shopId);
            if (shop == null) {
                throw BusinessException.notFound("铺位不存在");
            }

            shop.setPosition(positionJson);
            shop.setUpdateTime(LocalDateTime.now());
            return this.updateById(shop);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("更新铺位坐标失败, shopId: {}", shopId, e);
            throw BusinessException.systemError("更新铺位坐标失败");
        }
    }

    @Override
    public Map<String, Object> getBuildingShopStatistics(Long buildingId) {
        try {
            if (buildingId == null) {
                throw BusinessException.badRequest("建筑物ID不能为空");
            }

            AssetBuilding building = assetBuildingMapper.selectById(buildingId);
            if (building == null || building.getDeleted() == 1) {
                throw BusinessException.notFound("建筑物不存在");
            }

            return getShopStatistics(null, buildingId);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("获取建筑物铺位统计失败, buildingId: {}", buildingId, e);
            throw BusinessException.systemError("获取统计信息失败");
        }
    }

    @Override
    public Map<String, Object> getFloorShopStatistics(Long floorId) {
        try {
            if (floorId == null) {
                throw BusinessException.badRequest("楼层ID不能为空");
            }

            AssetFloor floor = assetFloorMapper.selectById(floorId);
            if (floor == null || floor.getDeleted() == 1) {
                throw BusinessException.notFound("楼层不存在");
            }

            return getShopStatistics(floorId, null);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("获取楼层铺位统计失败, floorId: {}", floorId, e);
            throw BusinessException.systemError("获取统计信息失败");
        }
    }

    @Override
    public List<AssetShop> getShopsByOrgId(Long orgId) {
        try {
            if (orgId == null) {
                // 如果没有指定组织ID，返回所有铺位
                return getAllShops();
            }
            return assetShopMapper.selectShopsByOrgId(orgId);
        } catch (Exception e) {
            log.error("根据组织ID获取铺位列表失败, orgId: {}", orgId, e);
            throw BusinessException.systemError("获取铺位列表失败");
        }
    }

    @Override
    public int updateNullDeptId(Long deptId) {
        LambdaUpdateWrapper<AssetShop> wrapper = new LambdaUpdateWrapper<>();
        wrapper.set(AssetShop::getDeptId, deptId)
               .isNull(AssetShop::getDeptId)
               .eq(AssetShop::getDeleted, 0);
        return assetShopMapper.update(null, wrapper);
    }

    /**
     * 验证状态值是否有效
     */
    private boolean isValidStatus(String status) {
        return "AVAILABLE".equals(status) || "RENTED".equals(status) ||
               "MAINTENANCE".equals(status) || "RESERVED".equals(status);
    }
}
