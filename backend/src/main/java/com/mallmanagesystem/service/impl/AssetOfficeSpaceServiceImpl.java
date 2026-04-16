package com.mallmanagesystem.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.mallmanagesystem.common.BusinessException;
import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.entity.AssetOfficeSpace;
import com.mallmanagesystem.entity.AssetBuilding;
import com.mallmanagesystem.entity.AssetFloor;
import com.mallmanagesystem.mapper.AssetOfficeSpaceMapper;
import com.mallmanagesystem.mapper.AssetBuildingMapper;
import com.mallmanagesystem.mapper.AssetFloorMapper;
import com.mallmanagesystem.service.IAssetOfficeSpaceService;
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
 * 写字间Service实现类
 *
 * @author system
 * @version 1.0.0
 * @since 2026-04-13
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AssetOfficeSpaceServiceImpl extends ServiceImpl<AssetOfficeSpaceMapper, AssetOfficeSpace> implements IAssetOfficeSpaceService {

    private final AssetOfficeSpaceMapper assetOfficeSpaceMapper;
    private final AssetBuildingMapper assetBuildingMapper;
    private final AssetFloorMapper assetFloorMapper;
    private final ICodeRuleService codeRuleService;

    @Override
    public PageResult<AssetOfficeSpace> getPage(Integer page, Integer size, String keyword, String status) {
        try {
            LambdaQueryWrapper<AssetOfficeSpace> queryWrapper = new LambdaQueryWrapper<>();
            queryWrapper.eq(AssetOfficeSpace::getDeleted, 0);

            if (StringUtils.hasText(keyword)) {
                queryWrapper.and(wrapper -> wrapper
                    .like(AssetOfficeSpace::getOfficeName, keyword)
                    .or()
                    .like(AssetOfficeSpace::getOfficeCode, keyword)
                );
            }

            if (StringUtils.hasText(status)) {
                queryWrapper.eq(AssetOfficeSpace::getStatus, status);
            }

            queryWrapper.orderByAsc(AssetOfficeSpace::getSortOrder)
                      .orderByDesc(AssetOfficeSpace::getCreateTime);

            IPage<AssetOfficeSpace> pageInfo = new Page<>(page, size);
            pageInfo = this.page(pageInfo, queryWrapper);

            for (AssetOfficeSpace os : pageInfo.getRecords()) {
                if (os.getBuildingId() != null) {
                    AssetBuilding building = assetBuildingMapper.selectById(os.getBuildingId());
                    if (building != null) os.setBuildingName(building.getBuildingName());
                }
                if (os.getFloorId() != null) {
                    AssetFloor floor = assetFloorMapper.selectById(os.getFloorId());
                    if (floor != null) os.setFloorName(floor.getFloorName());
                }
            }

            return PageResult.of(pageInfo.getRecords(), pageInfo.getTotal(), page, size);
        } catch (Exception e) {
            log.error("分页查询写字间列表失败", e);
            throw BusinessException.systemError("查询写字间列表失败");
        }
    }

    @Override
    public List<AssetOfficeSpace> getAll() {
        try {
            LambdaQueryWrapper<AssetOfficeSpace> queryWrapper = new LambdaQueryWrapper<>();
            queryWrapper.eq(AssetOfficeSpace::getDeleted, 0)
                      .orderByAsc(AssetOfficeSpace::getSortOrder)
                      .orderByDesc(AssetOfficeSpace::getCreateTime);

            return this.list(queryWrapper);
        } catch (Exception e) {
            log.error("获取所有写字间列表失败", e);
            throw BusinessException.systemError("获取写字间列表失败");
        }
    }

    @Override
    public AssetOfficeSpace getById(Long id) {
        try {
            if (id == null) {
                throw BusinessException.badRequest("写字间ID不能为空");
            }

            AssetOfficeSpace officeSpace = super.getById(id);
            if (officeSpace == null || officeSpace.getDeleted() == 1) {
                throw BusinessException.notFound("写字间不存在");
            }

            return officeSpace;
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("根据ID获取写字间详情失败, id: {}", id, e);
            throw BusinessException.systemError("获取写字间详情失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean create(AssetOfficeSpace officeSpace) {
        try {
            if (officeSpace == null) {
                throw BusinessException.badRequest("写字间信息不能为空");
            }

            if (!StringUtils.hasText(officeSpace.getOfficeName())) {
                throw BusinessException.badRequest("写字间名称不能为空");
            }
            if (officeSpace.getBuildingId() == null) {
                throw BusinessException.badRequest("建筑物ID不能为空");
            }

            AssetBuilding building = assetBuildingMapper.selectById(officeSpace.getBuildingId());
            if (building == null || building.getDeleted() == 1) {
                throw BusinessException.notFound("建筑物不存在");
            }

            if (officeSpace.getFloorId() != null) {
                AssetFloor floor = assetFloorMapper.selectById(officeSpace.getFloorId());
                if (floor == null || floor.getDeleted() == 1) {
                    throw BusinessException.notFound("楼层不存在");
                }
                if (!Objects.equals(floor.getBuildingId(), officeSpace.getBuildingId())) {
                    throw BusinessException.badRequest("楼层不属于该建筑物");
                }
                // 自动生成编码（如果未提供）
                if (!StringUtils.hasText(officeSpace.getOfficeCode())) {
                    String floorCode = floor.getFloorCode();
                    if (floorCode != null && !floorCode.isEmpty()) {
                        String generatedCode = codeRuleService.generateNextCode("OFFICE_SPACE", floorCode);
                        officeSpace.setOfficeCode(generatedCode);
                        log.info("自动生成写字间编码: {}", generatedCode);
                    } else {
                        throw BusinessException.badRequest("楼层编码为空，无法自动生成写字间编码");
                    }
                }
            }

            if (checkCodeExists(officeSpace.getOfficeCode(), null)) {
                throw BusinessException.badRequest("写字间编码已存在");
            }

            if (!StringUtils.hasText(officeSpace.getStatus())) {
                officeSpace.setStatus("AVAILABLE");
            }
            if (officeSpace.getSortOrder() == null) {
                officeSpace.setSortOrder(0);
            }
            if (!StringUtils.hasText(officeSpace.getOfficeType())) {
                officeSpace.setOfficeType("STANDARD");
            }
            if (officeSpace.getArea() == null) {
                officeSpace.setArea(BigDecimal.ZERO);
            }
            if (officeSpace.getRentableArea() == null) {
                officeSpace.setRentableArea(BigDecimal.ZERO);
            }

            return this.save(officeSpace);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("创建写字间失败", e);
            throw BusinessException.systemError("创建写字间失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean update(AssetOfficeSpace officeSpace) {
        try {
            if (officeSpace == null || officeSpace.getId() == null) {
                throw BusinessException.badRequest("写字间ID不能为空");
            }

            AssetOfficeSpace existing = getById(officeSpace.getId());
            if (existing == null) {
                throw BusinessException.notFound("写字间不存在");
            }

            if (!StringUtils.hasText(officeSpace.getOfficeName())) {
                throw BusinessException.badRequest("写字间名称不能为空");
            }
            if (!StringUtils.hasText(officeSpace.getOfficeCode())) {
                throw BusinessException.badRequest("写字间编码不能为空");
            }

            if (officeSpace.getBuildingId() != null && !Objects.equals(existing.getBuildingId(), officeSpace.getBuildingId())) {
                AssetBuilding building = assetBuildingMapper.selectById(officeSpace.getBuildingId());
                if (building == null || building.getDeleted() == 1) {
                    throw BusinessException.notFound("建筑物不存在");
                }
            }

            if (officeSpace.getFloorId() != null && !Objects.equals(existing.getFloorId(), officeSpace.getFloorId())) {
                AssetFloor floor = assetFloorMapper.selectById(officeSpace.getFloorId());
                if (floor == null || floor.getDeleted() == 1) {
                    throw BusinessException.notFound("楼层不存在");
                }
                Long buildingId = officeSpace.getBuildingId() != null ? officeSpace.getBuildingId() : existing.getBuildingId();
                if (!Objects.equals(floor.getBuildingId(), buildingId)) {
                    throw BusinessException.badRequest("楼层不属于该建筑物");
                }
            }

            if (!Objects.equals(existing.getOfficeCode(), officeSpace.getOfficeCode()) &&
                checkCodeExists(officeSpace.getOfficeCode(), officeSpace.getId())) {
                throw BusinessException.badRequest("写字间编码已存在");
            }

            officeSpace.setCreateBy(existing.getCreateBy());
            officeSpace.setCreateTime(existing.getCreateTime());

            return this.updateById(officeSpace);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("更新写字间失败", e);
            throw BusinessException.systemError("更新写字间失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean delete(Long id) {
        try {
            if (id == null) {
                throw BusinessException.badRequest("写字间ID不能为空");
            }

            AssetOfficeSpace officeSpace = getById(id);
            if (officeSpace == null) {
                throw BusinessException.notFound("写字间不存在");
            }

            return this.removeById(id);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("删除写字间失败, id: {}", id, e);
            throw BusinessException.systemError("删除写字间失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deleteBatch(List<Long> ids) {
        try {
            if (ids == null || ids.isEmpty()) {
                throw BusinessException.badRequest("写字间ID列表不能为空");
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
            log.error("批量删除写字间失败", e);
            throw BusinessException.systemError("批量删除写字间失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean updateStatus(Long id, String status) {
        try {
            if (id == null) {
                throw BusinessException.badRequest("写字间ID不能为空");
            }
            if (!StringUtils.hasText(status)) {
                throw BusinessException.badRequest("状态值不能为空");
            }

            if (!isValidStatus(status)) {
                throw BusinessException.badRequest("状态值无效");
            }

            AssetOfficeSpace officeSpace = getById(id);
            if (officeSpace == null) {
                throw BusinessException.notFound("写字间不存在");
            }

            officeSpace.setStatus(status);
            officeSpace.setUpdateTime(LocalDateTime.now());
            return this.updateById(officeSpace);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("更新写字间状态失败, id: {}, status: {}", id, status, e);
            throw BusinessException.systemError("更新写字间状态失败");
        }
    }

    @Override
    public boolean checkCodeExists(String officeCode, Long excludeId) {
        try {
            if (!StringUtils.hasText(officeCode)) {
                return false;
            }

            LambdaQueryWrapper<AssetOfficeSpace> queryWrapper = new LambdaQueryWrapper<>();
            queryWrapper.eq(AssetOfficeSpace::getOfficeCode, officeCode)
                      .eq(AssetOfficeSpace::getDeleted, 0);
            if (excludeId != null) {
                queryWrapper.ne(AssetOfficeSpace::getId, excludeId);
            }

            return this.count(queryWrapper) > 0;
        } catch (Exception e) {
            log.error("检查写字间编码是否存在失败", e);
            return false;
        }
    }

    @Override
    public List<AssetOfficeSpace> getByFloorId(Long floorId) {
        try {
            if (floorId == null) {
                throw BusinessException.badRequest("楼层ID不能为空");
            }

            LambdaQueryWrapper<AssetOfficeSpace> queryWrapper = new LambdaQueryWrapper<>();
            queryWrapper.eq(AssetOfficeSpace::getFloorId, floorId)
                      .eq(AssetOfficeSpace::getDeleted, 0)
                      .orderByAsc(AssetOfficeSpace::getSortOrder);

            return this.list(queryWrapper);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("根据楼层ID获取写字间列表失败, floorId: {}", floorId, e);
            throw BusinessException.systemError("获取写字间列表失败");
        }
    }

    @Override
    public List<AssetOfficeSpace> getByBuildingId(Long buildingId) {
        try {
            if (buildingId == null) {
                throw BusinessException.badRequest("建筑物ID不能为空");
            }

            LambdaQueryWrapper<AssetOfficeSpace> queryWrapper = new LambdaQueryWrapper<>();
            queryWrapper.eq(AssetOfficeSpace::getBuildingId, buildingId)
                      .eq(AssetOfficeSpace::getDeleted, 0)
                      .orderByAsc(AssetOfficeSpace::getSortOrder);

            return this.list(queryWrapper);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("根据建筑物ID获取写字间列表失败, buildingId: {}", buildingId, e);
            throw BusinessException.systemError("获取写字间列表失败");
        }
    }

    @Override
    public Map<String, Object> getStatistics(Long floorId, Long buildingId) {
        try {
            Map<String, Object> statistics = new HashMap<>();

            LambdaQueryWrapper<AssetOfficeSpace> queryWrapper = new LambdaQueryWrapper<>();
            queryWrapper.eq(AssetOfficeSpace::getDeleted, 0);

            if (floorId != null) {
                queryWrapper.eq(AssetOfficeSpace::getFloorId, floorId);
            }
            if (buildingId != null) {
                queryWrapper.eq(AssetOfficeSpace::getBuildingId, buildingId);
            }

            List<AssetOfficeSpace> list = this.list(queryWrapper);

            statistics.put("total", list.size());
            statistics.put("available", list.stream().filter(o -> "AVAILABLE".equals(o.getStatus())).count());
            statistics.put("rented", list.stream().filter(o -> "RENTED".equals(o.getStatus())).count());
            statistics.put("maintenance", list.stream().filter(o -> "MAINTENANCE".equals(o.getStatus())).count());
            statistics.put("reserved", list.stream().filter(o -> "RESERVED".equals(o.getStatus())).count());

            BigDecimal totalArea = list.stream()
                    .filter(o -> o.getArea() != null)
                    .map(AssetOfficeSpace::getArea)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            statistics.put("totalArea", totalArea);

            BigDecimal rentableArea = list.stream()
                    .filter(o -> o.getRentableArea() != null)
                    .map(AssetOfficeSpace::getRentableArea)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            statistics.put("rentableArea", rentableArea);

            return statistics;
        } catch (Exception e) {
            log.error("获取写字间统计信息失败", e);
            throw BusinessException.systemError("获取统计信息失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean updatePosition(Long id, String positionJson) {
        try {
            if (id == null) {
                throw BusinessException.badRequest("写字间ID不能为空");
            }
            if (!StringUtils.hasText(positionJson)) {
                throw BusinessException.badRequest("位置信息不能为空");
            }

            AssetOfficeSpace officeSpace = getById(id);
            if (officeSpace == null) {
                throw BusinessException.notFound("写字间不存在");
            }

            officeSpace.setPosition(positionJson);
            officeSpace.setUpdateTime(LocalDateTime.now());
            return this.updateById(officeSpace);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("更新写字间坐标失败, id: {}", id, e);
            throw BusinessException.systemError("更新写字间坐标失败");
        }
    }

    @Override
    public int updateNullDeptId(Long deptId) {
        LambdaUpdateWrapper<AssetOfficeSpace> wrapper = new LambdaUpdateWrapper<>();
        wrapper.set(AssetOfficeSpace::getDeptId, deptId)
               .isNull(AssetOfficeSpace::getDeptId)
               .eq(AssetOfficeSpace::getDeleted, 0);
        return assetOfficeSpaceMapper.update(null, wrapper);
    }

    private boolean isValidStatus(String status) {
        return "AVAILABLE".equals(status) || "RENTED".equals(status) || "MAINTENANCE".equals(status) || "RESERVED".equals(status);
    }
}
