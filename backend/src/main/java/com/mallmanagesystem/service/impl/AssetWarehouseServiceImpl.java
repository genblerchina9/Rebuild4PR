package com.mallmanagesystem.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.mallmanagesystem.common.BusinessException;
import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.entity.AssetWarehouse;
import com.mallmanagesystem.entity.AssetBuilding;
import com.mallmanagesystem.entity.AssetFloor;
import com.mallmanagesystem.mapper.AssetWarehouseMapper;
import com.mallmanagesystem.mapper.AssetBuildingMapper;
import com.mallmanagesystem.mapper.AssetFloorMapper;
import com.mallmanagesystem.service.IAssetWarehouseService;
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
 * 仓库Service实现类
 *
 * @author system
 * @version 1.0.0
 * @since 2025-01-21
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AssetWarehouseServiceImpl extends ServiceImpl<AssetWarehouseMapper, AssetWarehouse> implements IAssetWarehouseService {

    private final AssetWarehouseMapper assetWarehouseMapper;
    private final AssetBuildingMapper assetBuildingMapper;
    private final AssetFloorMapper assetFloorMapper;
    private final ICodeRuleService codeRuleService;

    @Override
    public PageResult<AssetWarehouse> getPage(Integer page, Integer size, String keyword, String status) {
        try {
            LambdaQueryWrapper<AssetWarehouse> queryWrapper = new LambdaQueryWrapper<>();
            queryWrapper.eq(AssetWarehouse::getDeleted, 0);

            if (StringUtils.hasText(keyword)) {
                queryWrapper.and(wrapper -> wrapper
                    .like(AssetWarehouse::getWarehouseName, keyword)
                    .or()
                    .like(AssetWarehouse::getWarehouseCode, keyword)
                );
            }

            if (StringUtils.hasText(status)) {
                queryWrapper.eq(AssetWarehouse::getStatus, status);
            }

            queryWrapper.orderByAsc(AssetWarehouse::getSortOrder)
                      .orderByDesc(AssetWarehouse::getCreateTime);

            IPage<AssetWarehouse> pageInfo = new Page<>(page, size);
            pageInfo = this.page(pageInfo, queryWrapper);

            for (AssetWarehouse wh : pageInfo.getRecords()) {
                if (wh.getBuildingId() != null) {
                    AssetBuilding building = assetBuildingMapper.selectById(wh.getBuildingId());
                    if (building != null) wh.setBuildingName(building.getBuildingName());
                }
                if (wh.getFloorId() != null) {
                    AssetFloor floor = assetFloorMapper.selectById(wh.getFloorId());
                    if (floor != null) wh.setFloorName(floor.getFloorName());
                }
            }

            return PageResult.of(pageInfo.getRecords(), pageInfo.getTotal(), page, size);
        } catch (Exception e) {
            log.error("分页查询仓库列表失败", e);
            throw BusinessException.systemError("查询仓库列表失败");
        }
    }

    @Override
    public List<AssetWarehouse> getAll() {
        try {
            LambdaQueryWrapper<AssetWarehouse> queryWrapper = new LambdaQueryWrapper<>();
            queryWrapper.eq(AssetWarehouse::getDeleted, 0)
                      .orderByAsc(AssetWarehouse::getSortOrder)
                      .orderByDesc(AssetWarehouse::getCreateTime);

            return this.list(queryWrapper);
        } catch (Exception e) {
            log.error("获取所有仓库列表失败", e);
            throw BusinessException.systemError("获取仓库列表失败");
        }
    }

    @Override
    public AssetWarehouse getById(Long id) {
        try {
            if (id == null) {
                throw BusinessException.badRequest("仓库ID不能为空");
            }

            AssetWarehouse warehouse = super.getById(id);
            if (warehouse == null || warehouse.getDeleted() == 1) {
                throw BusinessException.notFound("仓库不存在");
            }

            return warehouse;
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("根据ID获取仓库详情失败, id: {}", id, e);
            throw BusinessException.systemError("获取仓库详情失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean create(AssetWarehouse warehouse) {
        try {
            if (warehouse == null) {
                throw BusinessException.badRequest("仓库信息不能为空");
            }

            if (!StringUtils.hasText(warehouse.getWarehouseName())) {
                throw BusinessException.badRequest("仓库名称不能为空");
            }
            if (warehouse.getBuildingId() == null) {
                throw BusinessException.badRequest("建筑物ID不能为空");
            }

            AssetBuilding building = assetBuildingMapper.selectById(warehouse.getBuildingId());
            if (building == null || building.getDeleted() == 1) {
                throw BusinessException.notFound("建筑物不存在");
            }

            if (warehouse.getFloorId() != null) {
                AssetFloor floor = assetFloorMapper.selectById(warehouse.getFloorId());
                if (floor == null || floor.getDeleted() == 1) {
                    throw BusinessException.notFound("楼层不存在");
                }
                if (!Objects.equals(floor.getBuildingId(), warehouse.getBuildingId())) {
                    throw BusinessException.badRequest("楼层不属于该建筑物");
                }
                // 自动生成编码（如果未提供）
                if (!StringUtils.hasText(warehouse.getWarehouseCode())) {
                    String floorCode = floor.getFloorCode();
                    if (floorCode != null && !floorCode.isEmpty()) {
                        String generatedCode = codeRuleService.generateNextCode("WAREHOUSE", floorCode);
                        warehouse.setWarehouseCode(generatedCode);
                        log.info("自动生成仓库编码: {}", generatedCode);
                    } else {
                        throw BusinessException.badRequest("楼层编码为空，无法自动生成仓库编码");
                    }
                }
                // 校验资产面积不超过楼层剩余可租面积
                BigDecimal existingAssetArea = BigDecimal.ZERO;
                LambdaQueryWrapper<AssetWarehouse> queryWrapper = new LambdaQueryWrapper<>();
                queryWrapper.eq(AssetWarehouse::getFloorId, warehouse.getFloorId())
                            .eq(AssetWarehouse::getDeleted, 0);
                List<AssetWarehouse> existingList = assetWarehouseMapper.selectList(queryWrapper);
                for (AssetWarehouse existing : existingList) {
                    if (existing.getTotalArea() != null) {
                        existingAssetArea = existingAssetArea.add(existing.getTotalArea());
                    }
                }
                BigDecimal floorRentableArea = floor.getRentableArea() != null ? floor.getRentableArea() : BigDecimal.ZERO;
                BigDecimal remainingRentableArea = floorRentableArea.subtract(existingAssetArea);
                if (warehouse.getTotalArea() != null && warehouse.getTotalArea().compareTo(remainingRentableArea) > 0) {
                    throw BusinessException.badRequest("资产面积不能超过楼层剩余可租面积，楼层剩余可租面积：" + remainingRentableArea + " 平方米");
                }
            }

            if (checkCodeExists(warehouse.getWarehouseCode(), null)) {
                throw BusinessException.badRequest("仓库编码已存在");
            }

            if (!StringUtils.hasText(warehouse.getStatus())) {
                warehouse.setStatus("AVAILABLE");
            }
            if (warehouse.getSortOrder() == null) {
                warehouse.setSortOrder(0);
            }
            if (!StringUtils.hasText(warehouse.getStorageType())) {
                warehouse.setStorageType("NORMAL");
            }
            if (warehouse.getTotalArea() == null) {
                warehouse.setTotalArea(BigDecimal.ZERO);
            }
            if (warehouse.getRentableArea() == null) {
                warehouse.setRentableArea(BigDecimal.ZERO);
            }
            if (warehouse.getHasVentilation() == null) {
                warehouse.setHasVentilation(0);
            }
            if (warehouse.getHasFireProtection() == null) {
                warehouse.setHasFireProtection(1);
            }

            return this.save(warehouse);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("创建仓库失败", e);
            throw BusinessException.systemError("创建仓库失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean update(AssetWarehouse warehouse) {
        try {
            if (warehouse == null || warehouse.getId() == null) {
                throw BusinessException.badRequest("仓库ID不能为空");
            }

            AssetWarehouse existing = getById(warehouse.getId());
            if (existing == null) {
                throw BusinessException.notFound("仓库不存在");
            }

            if (!StringUtils.hasText(warehouse.getWarehouseName())) {
                throw BusinessException.badRequest("仓库名称不能为空");
            }
            if (!StringUtils.hasText(warehouse.getWarehouseCode())) {
                throw BusinessException.badRequest("仓库编码不能为空");
            }

            if (warehouse.getBuildingId() != null && !Objects.equals(existing.getBuildingId(), warehouse.getBuildingId())) {
                AssetBuilding building = assetBuildingMapper.selectById(warehouse.getBuildingId());
                if (building == null || building.getDeleted() == 1) {
                    throw BusinessException.notFound("建筑物不存在");
                }
            }

            if (warehouse.getFloorId() != null && !Objects.equals(existing.getFloorId(), warehouse.getFloorId())) {
                AssetFloor floor = assetFloorMapper.selectById(warehouse.getFloorId());
                if (floor == null || floor.getDeleted() == 1) {
                    throw BusinessException.notFound("楼层不存在");
                }
                Long buildingId = warehouse.getBuildingId() != null ? warehouse.getBuildingId() : existing.getBuildingId();
                if (!Objects.equals(floor.getBuildingId(), buildingId)) {
                    throw BusinessException.badRequest("楼层不属于该建筑物");
                }
            }

            // 校验资产面积不超过楼层剩余可租面积（编辑时排除自身）
            if (warehouse.getTotalArea() != null) {
                Long checkFloorId = warehouse.getFloorId() != null ? warehouse.getFloorId() : existing.getFloorId();
                if (checkFloorId != null) {
                    AssetFloor floorForCheck = assetFloorMapper.selectById(checkFloorId);
                    if (floorForCheck != null) {
                        LambdaQueryWrapper<AssetWarehouse> areaQueryWrapper = new LambdaQueryWrapper<>();
                        areaQueryWrapper.eq(AssetWarehouse::getFloorId, checkFloorId)
                                    .eq(AssetWarehouse::getDeleted, 0)
                                    .ne(AssetWarehouse::getId, warehouse.getId());
                        List<AssetWarehouse> otherList = assetWarehouseMapper.selectList(areaQueryWrapper);
                        BigDecimal otherArea = otherList.stream()
                            .filter(w -> w.getTotalArea() != null)
                            .map(AssetWarehouse::getTotalArea)
                            .reduce(BigDecimal.ZERO, BigDecimal::add);
                        BigDecimal floorRentableArea = floorForCheck.getRentableArea() != null ? floorForCheck.getRentableArea() : BigDecimal.ZERO;
                        BigDecimal remainingRentableArea = floorRentableArea.subtract(otherArea);
                        if (warehouse.getTotalArea().compareTo(remainingRentableArea) > 0) {
                            throw BusinessException.badRequest("资产面积不能超过楼层剩余可租面积，楼层剩余可租面积：" + remainingRentableArea + " 平方米");
                        }
                    }
                }
            }

            if (!Objects.equals(existing.getWarehouseCode(), warehouse.getWarehouseCode()) &&
                checkCodeExists(warehouse.getWarehouseCode(), warehouse.getId())) {
                throw BusinessException.badRequest("仓库编码已存在");
            }

            warehouse.setCreateBy(existing.getCreateBy());
            warehouse.setCreateTime(existing.getCreateTime());

            return this.updateById(warehouse);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("更新仓库失败", e);
            throw BusinessException.systemError("更新仓库失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean delete(Long id) {
        try {
            if (id == null) {
                throw BusinessException.badRequest("仓库ID不能为空");
            }

            AssetWarehouse warehouse = getById(id);
            if (warehouse == null) {
                throw BusinessException.notFound("仓库不存在");
            }

            // 逻辑删除（使用removeById，MyBatis-Plus会自动处理逻辑删除字段）
            return this.removeById(id);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("删除仓库失败, id: {}", id, e);
            throw BusinessException.systemError("删除仓库失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deleteBatch(List<Long> ids) {
        try {
            if (ids == null || ids.isEmpty()) {
                throw BusinessException.badRequest("仓库ID列表不能为空");
            }

            boolean result = true;
            for (Long id : ids) {
                if (!delete(id)) {
                    result = false;
                }
            }
            return result;
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("批量删除仓库失败", e);
            throw BusinessException.systemError("批量删除仓库失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean updateStatus(Long id, String status) {
        try {
            if (id == null) {
                throw BusinessException.badRequest("仓库ID不能为空");
            }
            if (!StringUtils.hasText(status)) {
                throw BusinessException.badRequest("状态值不能为空");
            }

            if (!isValidStatus(status)) {
                throw BusinessException.badRequest("状态值无效");
            }

            AssetWarehouse warehouse = getById(id);
            if (warehouse == null) {
                throw BusinessException.notFound("仓库不存在");
            }

            warehouse.setStatus(status);
            warehouse.setUpdateTime(LocalDateTime.now());
            return this.updateById(warehouse);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("更新仓库状态失败, id: {}, status: {}", id, status, e);
            throw BusinessException.systemError("更新仓库状态失败");
        }
    }

    @Override
    public boolean checkCodeExists(String warehouseCode, Long excludeId) {
        try {
            if (!StringUtils.hasText(warehouseCode)) {
                return false;
            }

            LambdaQueryWrapper<AssetWarehouse> queryWrapper = new LambdaQueryWrapper<>();
            queryWrapper.eq(AssetWarehouse::getWarehouseCode, warehouseCode)
                      .eq(AssetWarehouse::getDeleted, 0);
            if (excludeId != null) {
                queryWrapper.ne(AssetWarehouse::getId, excludeId);
            }

            return this.count(queryWrapper) > 0;
        } catch (Exception e) {
            log.error("检查仓库编码是否存在失败", e);
            return false;
        }
    }

    @Override
    public List<AssetWarehouse> getByFloorId(Long floorId) {
        try {
            if (floorId == null) {
                throw BusinessException.badRequest("楼层ID不能为空");
            }

            LambdaQueryWrapper<AssetWarehouse> queryWrapper = new LambdaQueryWrapper<>();
            queryWrapper.eq(AssetWarehouse::getFloorId, floorId)
                      .eq(AssetWarehouse::getDeleted, 0)
                      .orderByAsc(AssetWarehouse::getSortOrder);

            return this.list(queryWrapper);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("根据楼层ID获取仓库列表失败, floorId: {}", floorId, e);
            throw BusinessException.systemError("获取仓库列表失败");
        }
    }

    @Override
    public List<AssetWarehouse> getByBuildingId(Long buildingId) {
        try {
            if (buildingId == null) {
                throw BusinessException.badRequest("建筑物ID不能为空");
            }

            LambdaQueryWrapper<AssetWarehouse> queryWrapper = new LambdaQueryWrapper<>();
            queryWrapper.eq(AssetWarehouse::getBuildingId, buildingId)
                      .eq(AssetWarehouse::getDeleted, 0)
                      .orderByAsc(AssetWarehouse::getSortOrder);

            return this.list(queryWrapper);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("根据建筑物ID获取仓库列表失败, buildingId: {}", buildingId, e);
            throw BusinessException.systemError("获取仓库列表失败");
        }
    }

    @Override
    public Map<String, Object> getStatistics(Long floorId, Long buildingId) {
        try {
            Map<String, Object> statistics = new HashMap<>();

            LambdaQueryWrapper<AssetWarehouse> queryWrapper = new LambdaQueryWrapper<>();
            queryWrapper.eq(AssetWarehouse::getDeleted, 0);

            if (floorId != null) {
                queryWrapper.eq(AssetWarehouse::getFloorId, floorId);
            }
            if (buildingId != null) {
                queryWrapper.eq(AssetWarehouse::getBuildingId, buildingId);
            }

            List<AssetWarehouse> list = this.list(queryWrapper);

            statistics.put("total", list.size());
            statistics.put("available", list.stream().filter(w -> "AVAILABLE".equals(w.getStatus())).count());
            statistics.put("rented", list.stream().filter(w -> "RENTED".equals(w.getStatus())).count());
            statistics.put("maintenance", list.stream().filter(w -> "MAINTENANCE".equals(w.getStatus())).count());

            BigDecimal totalArea = list.stream()
                    .filter(w -> w.getTotalArea() != null)
                    .map(AssetWarehouse::getTotalArea)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            statistics.put("totalArea", totalArea);

            BigDecimal rentableArea = list.stream()
                    .filter(w -> w.getRentableArea() != null)
                    .map(AssetWarehouse::getRentableArea)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            statistics.put("rentableArea", rentableArea);

            return statistics;
        } catch (Exception e) {
            log.error("获取仓库统计信息失败", e);
            throw BusinessException.systemError("获取统计信息失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean updatePosition(Long id, String positionJson) {
        try {
            if (id == null) {
                throw BusinessException.badRequest("仓库ID不能为空");
            }
            if (!StringUtils.hasText(positionJson)) {
                throw BusinessException.badRequest("位置信息不能为空");
            }

            AssetWarehouse warehouse = getById(id);
            if (warehouse == null) {
                throw BusinessException.notFound("仓库不存在");
            }

            warehouse.setPosition(positionJson);
            warehouse.setUpdateTime(LocalDateTime.now());
            return this.updateById(warehouse);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("更新仓库坐标失败, id: {}", id, e);
            throw BusinessException.systemError("更新仓库坐标失败");
        }
    }

    @Override
    public int updateNullDeptId(Long deptId) {
        LambdaUpdateWrapper<AssetWarehouse> wrapper = new LambdaUpdateWrapper<>();
        wrapper.set(AssetWarehouse::getDeptId, deptId)
               .isNull(AssetWarehouse::getDeptId)
               .eq(AssetWarehouse::getDeleted, 0);
        return assetWarehouseMapper.update(null, wrapper);
    }

    private boolean isValidStatus(String status) {
        return "AVAILABLE".equals(status) || "RENTED".equals(status) || "MAINTENANCE".equals(status);
    }
}
