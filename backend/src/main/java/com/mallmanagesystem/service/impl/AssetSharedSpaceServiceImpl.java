package com.mallmanagesystem.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.mallmanagesystem.common.BusinessException;
import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.entity.AssetSharedSpace;
import com.mallmanagesystem.entity.AssetBuilding;
import com.mallmanagesystem.entity.AssetFloor;
import com.mallmanagesystem.mapper.AssetSharedSpaceMapper;
import com.mallmanagesystem.mapper.AssetBuildingMapper;
import com.mallmanagesystem.mapper.AssetFloorMapper;
import com.mallmanagesystem.service.IAssetSharedSpaceService;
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
 * 共享空间Service实现类
 *
 * @author system
 * @version 1.0.0
 * @since 2025-01-21
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AssetSharedSpaceServiceImpl extends ServiceImpl<AssetSharedSpaceMapper, AssetSharedSpace> implements IAssetSharedSpaceService {

    private final AssetSharedSpaceMapper assetSharedSpaceMapper;
    private final AssetBuildingMapper assetBuildingMapper;
    private final AssetFloorMapper assetFloorMapper;
    private final ICodeRuleService codeRuleService;

    @Override
    public PageResult<AssetSharedSpace> getPage(Integer page, Integer size, String keyword, String status) {
        try {
            LambdaQueryWrapper<AssetSharedSpace> queryWrapper = new LambdaQueryWrapper<>();
            queryWrapper.eq(AssetSharedSpace::getDeleted, 0);

            if (StringUtils.hasText(keyword)) {
                queryWrapper.and(wrapper -> wrapper
                    .like(AssetSharedSpace::getSpaceName, keyword)
                    .or()
                    .like(AssetSharedSpace::getSpaceCode, keyword)
                );
            }

            if (StringUtils.hasText(status)) {
                queryWrapper.eq(AssetSharedSpace::getStatus, status);
            }

            queryWrapper.orderByAsc(AssetSharedSpace::getSortOrder)
                      .orderByDesc(AssetSharedSpace::getCreateTime);

            IPage<AssetSharedSpace> pageInfo = new Page<>(page, size);
            pageInfo = this.page(pageInfo, queryWrapper);

            for (AssetSharedSpace space : pageInfo.getRecords()) {
                if (space.getBuildingId() != null) {
                    AssetBuilding building = assetBuildingMapper.selectById(space.getBuildingId());
                    if (building != null) space.setBuildingName(building.getBuildingName());
                }
                if (space.getFloorId() != null) {
                    AssetFloor floor = assetFloorMapper.selectById(space.getFloorId());
                    if (floor != null) space.setFloorName(floor.getFloorName());
                }
            }

            return PageResult.of(pageInfo.getRecords(), pageInfo.getTotal(), page, size);
        } catch (Exception e) {
            log.error("分页查询共享空间列表失败", e);
            throw BusinessException.systemError("查询共享空间列表失败");
        }
    }

    @Override
    public List<AssetSharedSpace> getAll() {
        try {
            LambdaQueryWrapper<AssetSharedSpace> queryWrapper = new LambdaQueryWrapper<>();
            queryWrapper.eq(AssetSharedSpace::getDeleted, 0)
                      .orderByAsc(AssetSharedSpace::getSortOrder)
                      .orderByDesc(AssetSharedSpace::getCreateTime);

            return this.list(queryWrapper);
        } catch (Exception e) {
            log.error("获取所有共享空间列表失败", e);
            throw BusinessException.systemError("获取共享空间列表失败");
        }
    }

    @Override
    public AssetSharedSpace getById(Long id) {
        try {
            if (id == null) {
                throw BusinessException.badRequest("共享空间ID不能为空");
            }

            AssetSharedSpace sharedSpace = super.getById(id);
            if (sharedSpace == null || sharedSpace.getDeleted() == 1) {
                throw BusinessException.notFound("共享空间不存在");
            }

            return sharedSpace;
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("根据ID获取共享空间详情失败, id: {}", id, e);
            throw BusinessException.systemError("获取共享空间详情失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean create(AssetSharedSpace sharedSpace) {
        try {
            if (sharedSpace == null) {
                throw BusinessException.badRequest("共享空间信息不能为空");
            }

            if (!StringUtils.hasText(sharedSpace.getSpaceName())) {
                throw BusinessException.badRequest("空间名称不能为空");
            }
            if (sharedSpace.getBuildingId() == null) {
                throw BusinessException.badRequest("建筑物ID不能为空");
            }

            AssetBuilding building = assetBuildingMapper.selectById(sharedSpace.getBuildingId());
            if (building == null || building.getDeleted() == 1) {
                throw BusinessException.notFound("建筑物不存在");
            }

            if (sharedSpace.getFloorId() != null) {
                AssetFloor floor = assetFloorMapper.selectById(sharedSpace.getFloorId());
                if (floor == null || floor.getDeleted() == 1) {
                    throw BusinessException.notFound("楼层不存在");
                }
                if (!Objects.equals(floor.getBuildingId(), sharedSpace.getBuildingId())) {
                    throw BusinessException.badRequest("楼层不属于该建筑物");
                }
                // 自动生成编码（如果未提供）
                if (!StringUtils.hasText(sharedSpace.getSpaceCode())) {
                    String floorCode = floor.getFloorCode();
                    if (floorCode != null && !floorCode.isEmpty()) {
                        String generatedCode = codeRuleService.generateNextCode("SHARED_SPACE", floorCode);
                        sharedSpace.setSpaceCode(generatedCode);
                        log.info("自动生成共享空间编码: {}", generatedCode);
                    } else {
                        throw BusinessException.badRequest("楼层编码为空，无法自动生成空间编码");
                    }
                }
                // 校验资产面积不超过楼层剩余可租面积
                BigDecimal existingAssetArea = BigDecimal.ZERO;
                LambdaQueryWrapper<AssetSharedSpace> queryWrapper = new LambdaQueryWrapper<>();
                queryWrapper.eq(AssetSharedSpace::getFloorId, sharedSpace.getFloorId())
                            .eq(AssetSharedSpace::getDeleted, 0);
                List<AssetSharedSpace> existingList = assetSharedSpaceMapper.selectList(queryWrapper);
                for (AssetSharedSpace existing : existingList) {
                    if (existing.getArea() != null) {
                        existingAssetArea = existingAssetArea.add(existing.getArea());
                    }
                }
                BigDecimal floorRentableArea = floor.getRentableArea() != null ? floor.getRentableArea() : BigDecimal.ZERO;
                BigDecimal remainingRentableArea = floorRentableArea.subtract(existingAssetArea);
                if (sharedSpace.getArea() != null && sharedSpace.getArea().compareTo(remainingRentableArea) > 0) {
                    throw BusinessException.badRequest("资产面积不能超过楼层剩余可租面积，楼层剩余可租面积：" + remainingRentableArea + " 平方米");
                }
            }

            if (checkCodeExists(sharedSpace.getSpaceCode(), null)) {
                throw BusinessException.badRequest("空间编码已存在");
            }

            // 继承所属建筑物的组织ID
            if (sharedSpace.getOrgId() == null) {
                if (building != null && building.getOrgId() != null) {
                    sharedSpace.setOrgId(building.getOrgId());
                }
            }

            if (!StringUtils.hasText(sharedSpace.getStatus())) {
                sharedSpace.setStatus("AVAILABLE");
            }
            if (sharedSpace.getSortOrder() == null) {
                sharedSpace.setSortOrder(0);
            }
            if (!StringUtils.hasText(sharedSpace.getSpaceType())) {
                sharedSpace.setSpaceType("ACTIVITY");
            }
            if (sharedSpace.getArea() == null) {
                sharedSpace.setArea(BigDecimal.ZERO);
            }
            if (sharedSpace.getCapacity() == null) {
                sharedSpace.setCapacity(0);
            }

            return this.save(sharedSpace);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("创建共享空间失败", e);
            throw BusinessException.systemError("创建共享空间失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean update(AssetSharedSpace sharedSpace) {
        try {
            if (sharedSpace == null || sharedSpace.getId() == null) {
                throw BusinessException.badRequest("共享空间ID不能为空");
            }

            AssetSharedSpace existing = getById(sharedSpace.getId());
            if (existing == null) {
                throw BusinessException.notFound("共享空间不存在");
            }

            if (!StringUtils.hasText(sharedSpace.getSpaceName())) {
                throw BusinessException.badRequest("空间名称不能为空");
            }
            if (!StringUtils.hasText(sharedSpace.getSpaceCode())) {
                throw BusinessException.badRequest("空间编码不能为空");
            }

            if (sharedSpace.getBuildingId() != null && !Objects.equals(existing.getBuildingId(), sharedSpace.getBuildingId())) {
                AssetBuilding building = assetBuildingMapper.selectById(sharedSpace.getBuildingId());
                if (building == null || building.getDeleted() == 1) {
                    throw BusinessException.notFound("建筑物不存在");
                }
            }

            if (sharedSpace.getFloorId() != null && !Objects.equals(existing.getFloorId(), sharedSpace.getFloorId())) {
                AssetFloor floor = assetFloorMapper.selectById(sharedSpace.getFloorId());
                if (floor == null || floor.getDeleted() == 1) {
                    throw BusinessException.notFound("楼层不存在");
                }
                Long buildingId = sharedSpace.getBuildingId() != null ? sharedSpace.getBuildingId() : existing.getBuildingId();
                if (!Objects.equals(floor.getBuildingId(), buildingId)) {
                    throw BusinessException.badRequest("楼层不属于该建筑物");
                }
            }

            // 校验资产面积不超过楼层剩余可租面积（编辑时排除自身）
            if (sharedSpace.getArea() != null) {
                Long checkFloorId = sharedSpace.getFloorId() != null ? sharedSpace.getFloorId() : existing.getFloorId();
                if (checkFloorId != null) {
                    AssetFloor floorForCheck = assetFloorMapper.selectById(checkFloorId);
                    if (floorForCheck != null) {
                        LambdaQueryWrapper<AssetSharedSpace> areaQueryWrapper = new LambdaQueryWrapper<>();
                        areaQueryWrapper.eq(AssetSharedSpace::getFloorId, checkFloorId)
                                    .eq(AssetSharedSpace::getDeleted, 0)
                                    .ne(AssetSharedSpace::getId, sharedSpace.getId());
                        List<AssetSharedSpace> otherList = assetSharedSpaceMapper.selectList(areaQueryWrapper);
                        BigDecimal otherArea = otherList.stream()
                            .filter(s -> s.getArea() != null)
                            .map(AssetSharedSpace::getArea)
                            .reduce(BigDecimal.ZERO, BigDecimal::add);
                        BigDecimal floorRentableArea = floorForCheck.getRentableArea() != null ? floorForCheck.getRentableArea() : BigDecimal.ZERO;
                        BigDecimal remainingRentableArea = floorRentableArea.subtract(otherArea);
                        if (sharedSpace.getArea().compareTo(remainingRentableArea) > 0) {
                            throw BusinessException.badRequest("资产面积不能超过楼层剩余可租面积，楼层剩余可租面积：" + remainingRentableArea + " 平方米");
                        }
                    }
                }
            }

            if (!Objects.equals(existing.getSpaceCode(), sharedSpace.getSpaceCode()) &&
                checkCodeExists(sharedSpace.getSpaceCode(), sharedSpace.getId())) {
                throw BusinessException.badRequest("空间编码已存在");
            }

            sharedSpace.setCreateBy(existing.getCreateBy());
            sharedSpace.setCreateTime(existing.getCreateTime());

            return this.updateById(sharedSpace);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("更新共享空间失败", e);
            throw BusinessException.systemError("更新共享空间失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean delete(Long id) {
        try {
            if (id == null) {
                throw BusinessException.badRequest("共享空间ID不能为空");
            }

            AssetSharedSpace sharedSpace = getById(id);
            if (sharedSpace == null) {
                throw BusinessException.notFound("共享空间不存在");
            }

            // 逻辑删除（使用removeById，MyBatis-Plus会自动处理逻辑删除字段）
            return this.removeById(id);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("删除共享空间失败, id: {}", id, e);
            throw BusinessException.systemError("删除共享空间失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deleteBatch(List<Long> ids) {
        try {
            if (ids == null || ids.isEmpty()) {
                throw BusinessException.badRequest("共享空间ID列表不能为空");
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
            log.error("批量删除共享空间失败", e);
            throw BusinessException.systemError("批量删除共享空间失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean updateStatus(Long id, String status) {
        try {
            if (id == null) {
                throw BusinessException.badRequest("共享空间ID不能为空");
            }
            if (!StringUtils.hasText(status)) {
                throw BusinessException.badRequest("状态值不能为空");
            }

            if (!isValidStatus(status)) {
                throw BusinessException.badRequest("状态值无效");
            }

            AssetSharedSpace sharedSpace = getById(id);
            if (sharedSpace == null) {
                throw BusinessException.notFound("共享空间不存在");
            }

            sharedSpace.setStatus(status);
            sharedSpace.setUpdateTime(LocalDateTime.now());
            return this.updateById(sharedSpace);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("更新共享空间状态失败, id: {}, status: {}", id, status, e);
            throw BusinessException.systemError("更新共享空间状态失败");
        }
    }

    @Override
    public boolean checkCodeExists(String spaceCode, Long excludeId) {
        try {
            if (!StringUtils.hasText(spaceCode)) {
                return false;
            }

            LambdaQueryWrapper<AssetSharedSpace> queryWrapper = new LambdaQueryWrapper<>();
            queryWrapper.eq(AssetSharedSpace::getSpaceCode, spaceCode)
                      .eq(AssetSharedSpace::getDeleted, 0);
            if (excludeId != null) {
                queryWrapper.ne(AssetSharedSpace::getId, excludeId);
            }

            return this.count(queryWrapper) > 0;
        } catch (Exception e) {
            log.error("检查空间编码是否存在失败", e);
            return false;
        }
    }

    @Override
    public List<AssetSharedSpace> getByFloorId(Long floorId) {
        try {
            if (floorId == null) {
                throw BusinessException.badRequest("楼层ID不能为空");
            }

            LambdaQueryWrapper<AssetSharedSpace> queryWrapper = new LambdaQueryWrapper<>();
            queryWrapper.eq(AssetSharedSpace::getFloorId, floorId)
                      .eq(AssetSharedSpace::getDeleted, 0)
                      .orderByAsc(AssetSharedSpace::getSortOrder);

            return this.list(queryWrapper);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("根据楼层ID获取共享空间列表失败, floorId: {}", floorId, e);
            throw BusinessException.systemError("获取共享空间列表失败");
        }
    }

    @Override
    public List<AssetSharedSpace> getByBuildingId(Long buildingId) {
        try {
            if (buildingId == null) {
                throw BusinessException.badRequest("建筑物ID不能为空");
            }

            LambdaQueryWrapper<AssetSharedSpace> queryWrapper = new LambdaQueryWrapper<>();
            queryWrapper.eq(AssetSharedSpace::getBuildingId, buildingId)
                      .eq(AssetSharedSpace::getDeleted, 0)
                      .orderByAsc(AssetSharedSpace::getSortOrder);

            return this.list(queryWrapper);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("根据建筑物ID获取共享空间列表失败, buildingId: {}", buildingId, e);
            throw BusinessException.systemError("获取共享空间列表失败");
        }
    }

    @Override
    public Map<String, Object> getStatistics(Long floorId, Long buildingId) {
        try {
            Map<String, Object> statistics = new HashMap<>();

            LambdaQueryWrapper<AssetSharedSpace> queryWrapper = new LambdaQueryWrapper<>();
            queryWrapper.eq(AssetSharedSpace::getDeleted, 0);

            if (floorId != null) {
                queryWrapper.eq(AssetSharedSpace::getFloorId, floorId);
            }
            if (buildingId != null) {
                queryWrapper.eq(AssetSharedSpace::getBuildingId, buildingId);
            }

            List<AssetSharedSpace> list = this.list(queryWrapper);

            statistics.put("total", list.size());
            statistics.put("available", list.stream().filter(s -> "AVAILABLE".equals(s.getStatus())).count());
            statistics.put("reserved", list.stream().filter(s -> "RESERVED".equals(s.getStatus())).count());
            statistics.put("maintenance", list.stream().filter(s -> "MAINTENANCE".equals(s.getStatus())).count());

            BigDecimal totalArea = list.stream()
                    .filter(s -> s.getArea() != null)
                    .map(AssetSharedSpace::getArea)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            statistics.put("totalArea", totalArea);

            int totalCapacity = list.stream()
                    .filter(s -> s.getCapacity() != null)
                    .mapToInt(AssetSharedSpace::getCapacity)
                    .sum();
            statistics.put("totalCapacity", totalCapacity);

            return statistics;
        } catch (Exception e) {
            log.error("获取共享空间统计信息失败", e);
            throw BusinessException.systemError("获取统计信息失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean updatePosition(Long id, String positionJson) {
        try {
            if (id == null) {
                throw BusinessException.badRequest("共享空间ID不能为空");
            }
            if (!StringUtils.hasText(positionJson)) {
                throw BusinessException.badRequest("位置信息不能为空");
            }

            AssetSharedSpace sharedSpace = getById(id);
            if (sharedSpace == null) {
                throw BusinessException.notFound("共享空间不存在");
            }

            sharedSpace.setPosition(positionJson);
            sharedSpace.setUpdateTime(LocalDateTime.now());
            return this.updateById(sharedSpace);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("更新共享空间坐标失败, id: {}", id, e);
            throw BusinessException.systemError("更新共享空间坐标失败");
        }
    }

    @Override
    public int updateNullDeptId(Long deptId) {
        LambdaUpdateWrapper<AssetSharedSpace> wrapper = new LambdaUpdateWrapper<>();
        wrapper.set(AssetSharedSpace::getDeptId, deptId)
               .isNull(AssetSharedSpace::getDeptId)
               .eq(AssetSharedSpace::getDeleted, 0);
        return assetSharedSpaceMapper.update(null, wrapper);
    }

    private boolean isValidStatus(String status) {
        return "AVAILABLE".equals(status) || "RESERVED".equals(status) || "MAINTENANCE".equals(status);
    }
}
