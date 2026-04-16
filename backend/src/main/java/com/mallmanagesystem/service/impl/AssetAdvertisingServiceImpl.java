package com.mallmanagesystem.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.mallmanagesystem.common.BusinessException;
import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.entity.AssetAdvertising;
import com.mallmanagesystem.entity.AssetBuilding;
import com.mallmanagesystem.entity.AssetFloor;
import com.mallmanagesystem.mapper.AssetAdvertisingMapper;
import com.mallmanagesystem.mapper.AssetBuildingMapper;
import com.mallmanagesystem.mapper.AssetFloorMapper;
import com.mallmanagesystem.service.IAssetAdvertisingService;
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
 * 广告位Service实现类
 *
 * @author system
 * @version 1.0.0
 * @since 2025-01-21
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AssetAdvertisingServiceImpl extends ServiceImpl<AssetAdvertisingMapper, AssetAdvertising> implements IAssetAdvertisingService {

    private final AssetAdvertisingMapper assetAdvertisingMapper;
    private final AssetBuildingMapper assetBuildingMapper;
    private final AssetFloorMapper assetFloorMapper;
    private final ICodeRuleService codeRuleService;

    @Override
    public PageResult<AssetAdvertising> getPage(Integer page, Integer size, String keyword, String status) {
        try {
            LambdaQueryWrapper<AssetAdvertising> queryWrapper = new LambdaQueryWrapper<>();
            queryWrapper.eq(AssetAdvertising::getDeleted, 0);

            if (StringUtils.hasText(keyword)) {
                queryWrapper.and(wrapper -> wrapper
                    .like(AssetAdvertising::getAdvertisingName, keyword)
                    .or()
                    .like(AssetAdvertising::getAdvertisingCode, keyword)
                );
            }

            if (StringUtils.hasText(status)) {
                queryWrapper.eq(AssetAdvertising::getStatus, status);
            }

            queryWrapper.orderByAsc(AssetAdvertising::getSortOrder)
                      .orderByDesc(AssetAdvertising::getCreateTime);

            IPage<AssetAdvertising> pageInfo = new Page<>(page, size);
            pageInfo = this.page(pageInfo, queryWrapper);

            return PageResult.of(pageInfo.getRecords(), pageInfo.getTotal(), page, size);
        } catch (Exception e) {
            log.error("分页查询广告位列表失败", e);
            throw BusinessException.systemError("查询广告位列表失败");
        }
    }

    @Override
    public List<AssetAdvertising> getAll() {
        try {
            LambdaQueryWrapper<AssetAdvertising> queryWrapper = new LambdaQueryWrapper<>();
            queryWrapper.eq(AssetAdvertising::getDeleted, 0)
                      .orderByAsc(AssetAdvertising::getSortOrder)
                      .orderByDesc(AssetAdvertising::getCreateTime);

            return this.list(queryWrapper);
        } catch (Exception e) {
            log.error("获取所有广告位列表失败", e);
            throw BusinessException.systemError("获取广告位列表失败");
        }
    }

    @Override
    public AssetAdvertising getById(Long id) {
        try {
            if (id == null) {
                throw BusinessException.badRequest("广告位ID不能为空");
            }

            AssetAdvertising advertising = super.getById(id);
            if (advertising == null || advertising.getDeleted() == 1) {
                throw BusinessException.notFound("广告位不存在");
            }

            return advertising;
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("根据ID获取广告位详情失败, id: {}", id, e);
            throw BusinessException.systemError("获取广告位详情失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean create(AssetAdvertising advertising) {
        try {
            if (advertising == null) {
                throw BusinessException.badRequest("广告位信息不能为空");
            }

            if (!StringUtils.hasText(advertising.getAdvertisingName())) {
                throw BusinessException.badRequest("广告位名称不能为空");
            }
            if (advertising.getBuildingId() == null) {
                throw BusinessException.badRequest("建筑物ID不能为空");
            }

            AssetBuilding building = assetBuildingMapper.selectById(advertising.getBuildingId());
            if (building == null || building.getDeleted() == 1) {
                throw BusinessException.notFound("建筑物不存在");
            }

            if (advertising.getFloorId() != null) {
                AssetFloor floor = assetFloorMapper.selectById(advertising.getFloorId());
                if (floor == null || floor.getDeleted() == 1) {
                    throw BusinessException.notFound("楼层不存在");
                }
                if (!Objects.equals(floor.getBuildingId(), advertising.getBuildingId())) {
                    throw BusinessException.badRequest("楼层不属于该建筑物");
                }
                // 自动生成编码（如果未提供）
                if (!StringUtils.hasText(advertising.getAdvertisingCode())) {
                    String floorCode = floor.getFloorCode();
                    if (floorCode != null && !floorCode.isEmpty()) {
                        String generatedCode = codeRuleService.generateNextCode("ADVERTISING", floorCode);
                        advertising.setAdvertisingCode(generatedCode);
                        log.info("自动生成广告位编码: {}", generatedCode);
                    } else {
                        throw BusinessException.badRequest("楼层编码为空，无法自动生成广告位编码");
                    }
                }
                // 校验资产面积不超过楼层剩余可租面积
                BigDecimal existingAssetArea = BigDecimal.ZERO;
                LambdaQueryWrapper<AssetAdvertising> queryWrapper = new LambdaQueryWrapper<>();
                queryWrapper.eq(AssetAdvertising::getFloorId, advertising.getFloorId())
                            .eq(AssetAdvertising::getDeleted, 0);
                List<AssetAdvertising> existingList = assetAdvertisingMapper.selectList(queryWrapper);
                for (AssetAdvertising existing : existingList) {
                    if (existing.getArea() != null) {
                        existingAssetArea = existingAssetArea.add(existing.getArea());
                    }
                }
                BigDecimal floorRentableArea = floor.getRentableArea() != null ? floor.getRentableArea() : BigDecimal.ZERO;
                BigDecimal remainingRentableArea = floorRentableArea.subtract(existingAssetArea);
                if (advertising.getArea() != null && advertising.getArea().compareTo(remainingRentableArea) > 0) {
                    throw BusinessException.badRequest("资产面积不能超过楼层剩余可租面积，楼层剩余可租面积：" + remainingRentableArea + " 平方米");
                }
            }

            if (checkCodeExists(advertising.getAdvertisingCode(), null)) {
                throw BusinessException.badRequest("广告位编码已存在");
            }

            // 继承所属建筑物的组织ID
            if (advertising.getOrgId() == null) {
                if (building != null && building.getOrgId() != null) {
                    advertising.setOrgId(building.getOrgId());
                }
            }

            if (!StringUtils.hasText(advertising.getStatus())) {
                advertising.setStatus("AVAILABLE");
            }
            if (advertising.getSortOrder() == null) {
                advertising.setSortOrder(0);
            }
            if (!StringUtils.hasText(advertising.getAdvertisingType())) {
                advertising.setAdvertisingType("INDOOR");
            }
            if (!StringUtils.hasText(advertising.getDisplayType())) {
                advertising.setDisplayType("STATIC");
            }
            if (advertising.getArea() == null) {
                advertising.setArea(BigDecimal.ZERO);
            }

            return this.save(advertising);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("创建广告位失败", e);
            throw BusinessException.systemError("创建广告位失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean update(AssetAdvertising advertising) {
        try {
            if (advertising == null || advertising.getId() == null) {
                throw BusinessException.badRequest("广告位ID不能为空");
            }

            AssetAdvertising existing = getById(advertising.getId());
            if (existing == null) {
                throw BusinessException.notFound("广告位不存在");
            }

            if (!StringUtils.hasText(advertising.getAdvertisingName())) {
                throw BusinessException.badRequest("广告位名称不能为空");
            }
            if (!StringUtils.hasText(advertising.getAdvertisingCode())) {
                throw BusinessException.badRequest("广告位编码不能为空");
            }

            if (advertising.getBuildingId() != null && !Objects.equals(existing.getBuildingId(), advertising.getBuildingId())) {
                AssetBuilding building = assetBuildingMapper.selectById(advertising.getBuildingId());
                if (building == null || building.getDeleted() == 1) {
                    throw BusinessException.notFound("建筑物不存在");
                }
            }

            if (advertising.getFloorId() != null && !Objects.equals(existing.getFloorId(), advertising.getFloorId())) {
                AssetFloor floor = assetFloorMapper.selectById(advertising.getFloorId());
                if (floor == null || floor.getDeleted() == 1) {
                    throw BusinessException.notFound("楼层不存在");
                }
                Long buildingId = advertising.getBuildingId() != null ? advertising.getBuildingId() : existing.getBuildingId();
                if (!Objects.equals(floor.getBuildingId(), buildingId)) {
                    throw BusinessException.badRequest("楼层不属于该建筑物");
                }
            }

            // 校验资产面积不超过楼层剩余可租面积（编辑时排除自身）
            if (advertising.getArea() != null) {
                Long checkFloorId = advertising.getFloorId() != null ? advertising.getFloorId() : existing.getFloorId();
                if (checkFloorId != null) {
                    AssetFloor floorForCheck = assetFloorMapper.selectById(checkFloorId);
                    if (floorForCheck != null) {
                        LambdaQueryWrapper<AssetAdvertising> areaQueryWrapper = new LambdaQueryWrapper<>();
                        areaQueryWrapper.eq(AssetAdvertising::getFloorId, checkFloorId)
                                    .eq(AssetAdvertising::getDeleted, 0)
                                    .ne(AssetAdvertising::getId, advertising.getId());
                        List<AssetAdvertising> otherList = assetAdvertisingMapper.selectList(areaQueryWrapper);
                        BigDecimal otherArea = otherList.stream()
                            .filter(a -> a.getArea() != null)
                            .map(AssetAdvertising::getArea)
                            .reduce(BigDecimal.ZERO, BigDecimal::add);
                        BigDecimal floorRentableArea = floorForCheck.getRentableArea() != null ? floorForCheck.getRentableArea() : BigDecimal.ZERO;
                        BigDecimal remainingRentableArea = floorRentableArea.subtract(otherArea);
                        if (advertising.getArea().compareTo(remainingRentableArea) > 0) {
                            throw BusinessException.badRequest("资产面积不能超过楼层剩余可租面积，楼层剩余可租面积：" + remainingRentableArea + " 平方米");
                        }
                    }
                }
            }

            if (!Objects.equals(existing.getAdvertisingCode(), advertising.getAdvertisingCode()) &&
                checkCodeExists(advertising.getAdvertisingCode(), advertising.getId())) {
                throw BusinessException.badRequest("广告位编码已存在");
            }

            advertising.setCreateBy(existing.getCreateBy());
            advertising.setCreateTime(existing.getCreateTime());

            return this.updateById(advertising);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("更新广告位失败", e);
            throw BusinessException.systemError("更新广告位失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean delete(Long id) {
        try {
            if (id == null) {
                throw BusinessException.badRequest("广告位ID不能为空");
            }

            AssetAdvertising advertising = getById(id);
            if (advertising == null) {
                throw BusinessException.notFound("广告位不存在");
            }

            // 逻辑删除（使用removeById，MyBatis-Plus会自动处理逻辑删除字段）
            return this.removeById(id);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("删除广告位失败, id: {}", id, e);
            throw BusinessException.systemError("删除广告位失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deleteBatch(List<Long> ids) {
        try {
            if (ids == null || ids.isEmpty()) {
                throw BusinessException.badRequest("广告位ID列表不能为空");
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
            log.error("批量删除广告位失败", e);
            throw BusinessException.systemError("批量删除广告位失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean updateStatus(Long id, String status) {
        try {
            if (id == null) {
                throw BusinessException.badRequest("广告位ID不能为空");
            }
            if (!StringUtils.hasText(status)) {
                throw BusinessException.badRequest("状态值不能为空");
            }

            if (!isValidStatus(status)) {
                throw BusinessException.badRequest("状态值无效");
            }

            AssetAdvertising advertising = getById(id);
            if (advertising == null) {
                throw BusinessException.notFound("广告位不存在");
            }

            advertising.setStatus(status);
            advertising.setUpdateTime(LocalDateTime.now());
            return this.updateById(advertising);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("更新广告位状态失败, id: {}, status: {}", id, status, e);
            throw BusinessException.systemError("更新广告位状态失败");
        }
    }

    @Override
    public boolean checkCodeExists(String advertisingCode, Long excludeId) {
        try {
            if (!StringUtils.hasText(advertisingCode)) {
                return false;
            }

            LambdaQueryWrapper<AssetAdvertising> queryWrapper = new LambdaQueryWrapper<>();
            queryWrapper.eq(AssetAdvertising::getAdvertisingCode, advertisingCode)
                      .eq(AssetAdvertising::getDeleted, 0);
            if (excludeId != null) {
                queryWrapper.ne(AssetAdvertising::getId, excludeId);
            }

            return this.count(queryWrapper) > 0;
        } catch (Exception e) {
            log.error("检查广告位编码是否存在失败", e);
            return false;
        }
    }

    @Override
    public List<AssetAdvertising> getByFloorId(Long floorId) {
        try {
            if (floorId == null) {
                throw BusinessException.badRequest("楼层ID不能为空");
            }

            LambdaQueryWrapper<AssetAdvertising> queryWrapper = new LambdaQueryWrapper<>();
            queryWrapper.eq(AssetAdvertising::getFloorId, floorId)
                      .eq(AssetAdvertising::getDeleted, 0)
                      .orderByAsc(AssetAdvertising::getSortOrder);

            return this.list(queryWrapper);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("根据楼层ID获取广告位列表失败, floorId: {}", floorId, e);
            throw BusinessException.systemError("获取广告位列表失败");
        }
    }

    @Override
    public List<AssetAdvertising> getByBuildingId(Long buildingId) {
        try {
            if (buildingId == null) {
                throw BusinessException.badRequest("建筑物ID不能为空");
            }

            LambdaQueryWrapper<AssetAdvertising> queryWrapper = new LambdaQueryWrapper<>();
            queryWrapper.eq(AssetAdvertising::getBuildingId, buildingId)
                      .eq(AssetAdvertising::getDeleted, 0)
                      .orderByAsc(AssetAdvertising::getSortOrder);

            return this.list(queryWrapper);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("根据建筑物ID获取广告位列表失败, buildingId: {}", buildingId, e);
            throw BusinessException.systemError("获取广告位列表失败");
        }
    }

    @Override
    public Map<String, Object> getStatistics(Long floorId, Long buildingId) {
        try {
            Map<String, Object> statistics = new HashMap<>();

            LambdaQueryWrapper<AssetAdvertising> queryWrapper = new LambdaQueryWrapper<>();
            queryWrapper.eq(AssetAdvertising::getDeleted, 0);

            if (floorId != null) {
                queryWrapper.eq(AssetAdvertising::getFloorId, floorId);
            }
            if (buildingId != null) {
                queryWrapper.eq(AssetAdvertising::getBuildingId, buildingId);
            }

            List<AssetAdvertising> list = this.list(queryWrapper);

            statistics.put("total", list.size());
            statistics.put("available", list.stream().filter(a -> "AVAILABLE".equals(a.getStatus())).count());
            statistics.put("rented", list.stream().filter(a -> "RENTED".equals(a.getStatus())).count());
            statistics.put("maintenance", list.stream().filter(a -> "MAINTENANCE".equals(a.getStatus())).count());
            statistics.put("reserved", list.stream().filter(a -> "RESERVED".equals(a.getStatus())).count());

            BigDecimal totalArea = list.stream()
                    .filter(a -> a.getArea() != null)
                    .map(AssetAdvertising::getArea)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            statistics.put("totalArea", totalArea);

            return statistics;
        } catch (Exception e) {
            log.error("获取广告位统计信息失败", e);
            throw BusinessException.systemError("获取统计信息失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean updatePosition(Long id, String positionJson) {
        try {
            if (id == null) {
                throw BusinessException.badRequest("广告位ID不能为空");
            }
            if (!StringUtils.hasText(positionJson)) {
                throw BusinessException.badRequest("位置信息不能为空");
            }

            AssetAdvertising advertising = getById(id);
            if (advertising == null) {
                throw BusinessException.notFound("广告位不存在");
            }

            advertising.setPosition(positionJson);
            advertising.setUpdateTime(LocalDateTime.now());
            return this.updateById(advertising);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("更新广告位坐标失败, id: {}", id, e);
            throw BusinessException.systemError("更新广告位坐标失败");
        }
    }

    @Override
    public int updateNullDeptId(Long deptId) {
        LambdaUpdateWrapper<AssetAdvertising> wrapper = new LambdaUpdateWrapper<>();
        wrapper.set(AssetAdvertising::getDeptId, deptId)
               .isNull(AssetAdvertising::getDeptId)
               .eq(AssetAdvertising::getDeleted, 0);
        return assetAdvertisingMapper.update(null, wrapper);
    }

    private boolean isValidStatus(String status) {
        return "AVAILABLE".equals(status) || "RENTED".equals(status) ||
               "MAINTENANCE".equals(status) || "RESERVED".equals(status);
    }
}
