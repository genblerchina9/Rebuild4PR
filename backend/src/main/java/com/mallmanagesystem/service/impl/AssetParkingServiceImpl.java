package com.mallmanagesystem.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.mallmanagesystem.common.BusinessException;
import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.entity.AssetParking;
import com.mallmanagesystem.entity.AssetBuilding;
import com.mallmanagesystem.entity.AssetFloor;
import com.mallmanagesystem.mapper.AssetParkingMapper;
import com.mallmanagesystem.mapper.AssetBuildingMapper;
import com.mallmanagesystem.mapper.AssetFloorMapper;
import com.mallmanagesystem.service.IAssetParkingService;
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

/**
 * 车位Service实现类
 *
 * @author system
 * @version 1.0.0
 * @since 2025-01-21
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AssetParkingServiceImpl extends ServiceImpl<AssetParkingMapper, AssetParking> implements IAssetParkingService {

    private final AssetParkingMapper assetParkingMapper;
    private final AssetBuildingMapper assetBuildingMapper;
    private final AssetFloorMapper assetFloorMapper;
    private final ICodeRuleService codeRuleService;

    @Override
    public PageResult<AssetParking> getPage(Integer page, Integer size, String keyword, String status) {
        try {
            LambdaQueryWrapper<AssetParking> queryWrapper = new LambdaQueryWrapper<>();
            queryWrapper.eq(AssetParking::getDeleted, 0);

            if (StringUtils.hasText(keyword)) {
                queryWrapper.and(wrapper -> wrapper
                    .like(AssetParking::getParkingName, keyword)
                    .or()
                    .like(AssetParking::getParkingCode, keyword)
                );
            }

            if (StringUtils.hasText(status)) {
                queryWrapper.eq(AssetParking::getStatus, status);
            }

            queryWrapper.orderByAsc(AssetParking::getSortOrder)
                      .orderByDesc(AssetParking::getCreateTime);

            IPage<AssetParking> pageInfo = new Page<>(page, size);
            pageInfo = this.page(pageInfo, queryWrapper);

            return PageResult.of(pageInfo.getRecords(), pageInfo.getTotal(), page, size);
        } catch (Exception e) {
            log.error("分页查询车位列表失败", e);
            throw BusinessException.systemError("查询车位列表失败");
        }
    }

    @Override
    public List<AssetParking> getAll() {
        try {
            LambdaQueryWrapper<AssetParking> queryWrapper = new LambdaQueryWrapper<>();
            queryWrapper.eq(AssetParking::getDeleted, 0)
                      .orderByAsc(AssetParking::getSortOrder)
                      .orderByDesc(AssetParking::getCreateTime);

            return this.list(queryWrapper);
        } catch (Exception e) {
            log.error("获取所有车位列表失败", e);
            throw BusinessException.systemError("获取车位列表失败");
        }
    }

    @Override
    public AssetParking getById(Long id) {
        try {
            if (id == null) {
                throw BusinessException.badRequest("车位ID不能为空");
            }

            AssetParking parking = super.getById(id);
            if (parking == null || parking.getDeleted() == 1) {
                throw BusinessException.notFound("车位不存在");
            }

            return parking;
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("根据ID获取车位详情失败, id: {}", id, e);
            throw BusinessException.systemError("获取车位详情失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean create(AssetParking parking) {
        try {
            if (parking == null) {
                throw BusinessException.badRequest("车位信息不能为空");
            }

            if (parking.getBuildingId() == null) {
                throw BusinessException.badRequest("建筑物ID不能为空");
            }

            AssetBuilding building = assetBuildingMapper.selectById(parking.getBuildingId());
            if (building == null || building.getDeleted() == 1) {
                throw BusinessException.notFound("建筑物不存在");
            }

            if (parking.getFloorId() != null) {
                AssetFloor floor = assetFloorMapper.selectById(parking.getFloorId());
                if (floor == null || floor.getDeleted() == 1) {
                    throw BusinessException.notFound("楼层不存在");
                }
                if (!Objects.equals(floor.getBuildingId(), parking.getBuildingId())) {
                    throw BusinessException.badRequest("楼层不属于该建筑物");
                }
                // 自动生成编码（如果未提供）
                if (!StringUtils.hasText(parking.getParkingCode())) {
                    String floorCode = floor.getFloorCode();
                    if (floorCode != null && !floorCode.isEmpty()) {
                        String generatedCode = codeRuleService.generateNextCode("PARKING", floorCode);
                        parking.setParkingCode(generatedCode);
                        log.info("自动生成车位编码: {}", generatedCode);
                    } else {
                        throw BusinessException.badRequest("楼层编码为空，无法自动生成车位编码");
                    }
                }
            }

            if (checkCodeExists(parking.getParkingCode(), null)) {
                throw BusinessException.badRequest("车位编码已存在");
            }

            if (!StringUtils.hasText(parking.getStatus())) {
                parking.setStatus("AVAILABLE");
            }
            if (parking.getSortOrder() == null) {
                parking.setSortOrder(0);
            }
            if (!StringUtils.hasText(parking.getParkingType())) {
                parking.setParkingType("NORMAL");
            }
            if (parking.getMonthlyFee() == null) {
                parking.setMonthlyFee(BigDecimal.ZERO);
            }

            return this.save(parking);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("创建车位失败", e);
            throw BusinessException.systemError("创建车位失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean update(AssetParking parking) {
        try {
            if (parking == null || parking.getId() == null) {
                throw BusinessException.badRequest("车位ID不能为空");
            }

            AssetParking existing = getById(parking.getId());
            if (existing == null) {
                throw BusinessException.notFound("车位不存在");
            }

            if (!StringUtils.hasText(parking.getParkingCode())) {
                throw BusinessException.badRequest("车位编码不能为空");
            }

            if (parking.getBuildingId() != null && !Objects.equals(existing.getBuildingId(), parking.getBuildingId())) {
                AssetBuilding building = assetBuildingMapper.selectById(parking.getBuildingId());
                if (building == null || building.getDeleted() == 1) {
                    throw BusinessException.notFound("建筑物不存在");
                }
            }

            if (parking.getFloorId() != null && !Objects.equals(existing.getFloorId(), parking.getFloorId())) {
                AssetFloor floor = assetFloorMapper.selectById(parking.getFloorId());
                if (floor == null || floor.getDeleted() == 1) {
                    throw BusinessException.notFound("楼层不存在");
                }
                Long buildingId = parking.getBuildingId() != null ? parking.getBuildingId() : existing.getBuildingId();
                if (!Objects.equals(floor.getBuildingId(), buildingId)) {
                    throw BusinessException.badRequest("楼层不属于该建筑物");
                }
            }

            if (!Objects.equals(existing.getParkingCode(), parking.getParkingCode()) &&
                checkCodeExists(parking.getParkingCode(), parking.getId())) {
                throw BusinessException.badRequest("车位编码已存在");
            }

            parking.setCreateBy(existing.getCreateBy());
            parking.setCreateTime(existing.getCreateTime());

            return this.updateById(parking);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("更新车位失败", e);
            throw BusinessException.systemError("更新车位失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean delete(Long id) {
        try {
            if (id == null) {
                throw BusinessException.badRequest("车位ID不能为空");
            }

            AssetParking parking = getById(id);
            if (parking == null) {
                throw BusinessException.notFound("车位不存在");
            }

            return this.removeById(id);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("删除车位失败, id: {}", id, e);
            throw BusinessException.systemError("删除车位失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deleteBatch(List<Long> ids) {
        try {
            if (ids == null || ids.isEmpty()) {
                throw BusinessException.badRequest("车位ID列表不能为空");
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
            log.error("批量删除车位失败", e);
            throw BusinessException.systemError("批量删除车位失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean updateStatus(Long id, String status) {
        try {
            if (id == null) {
                throw BusinessException.badRequest("车位ID不能为空");
            }
            if (!StringUtils.hasText(status)) {
                throw BusinessException.badRequest("状态值不能为空");
            }

            if (!isValidStatus(status)) {
                throw BusinessException.badRequest("状态值无效");
            }

            AssetParking parking = getById(id);
            if (parking == null) {
                throw BusinessException.notFound("车位不存在");
            }

            parking.setStatus(status);
            parking.setUpdateTime(LocalDateTime.now());
            return this.updateById(parking);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("更新车位状态失败, id: {}, status: {}", id, status, e);
            throw BusinessException.systemError("更新车位状态失败");
        }
    }

    @Override
    public boolean checkCodeExists(String parkingCode, Long excludeId) {
        try {
            if (!StringUtils.hasText(parkingCode)) {
                return false;
            }

            LambdaQueryWrapper<AssetParking> queryWrapper = new LambdaQueryWrapper<>();
            queryWrapper.eq(AssetParking::getParkingCode, parkingCode)
                      .eq(AssetParking::getDeleted, 0);
            if (excludeId != null) {
                queryWrapper.ne(AssetParking::getId, excludeId);
            }

            return this.count(queryWrapper) > 0;
        } catch (Exception e) {
            log.error("检查车位编码是否存在失败", e);
            return false;
        }
    }

    @Override
    public List<AssetParking> getByFloorId(Long floorId) {
        try {
            if (floorId == null) {
                throw BusinessException.badRequest("楼层ID不能为空");
            }

            LambdaQueryWrapper<AssetParking> queryWrapper = new LambdaQueryWrapper<>();
            queryWrapper.eq(AssetParking::getFloorId, floorId)
                      .eq(AssetParking::getDeleted, 0)
                      .orderByAsc(AssetParking::getSortOrder);

            return this.list(queryWrapper);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("根据楼层ID获取车位列表失败, floorId: {}", floorId, e);
            throw BusinessException.systemError("获取车位列表失败");
        }
    }

    @Override
    public List<AssetParking> getByBuildingId(Long buildingId) {
        try {
            if (buildingId == null) {
                throw BusinessException.badRequest("建筑物ID不能为空");
            }

            LambdaQueryWrapper<AssetParking> queryWrapper = new LambdaQueryWrapper<>();
            queryWrapper.eq(AssetParking::getBuildingId, buildingId)
                      .eq(AssetParking::getDeleted, 0)
                      .orderByAsc(AssetParking::getSortOrder);

            return this.list(queryWrapper);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("根据建筑物ID获取车位列表失败, buildingId: {}", buildingId, e);
            throw BusinessException.systemError("获取车位列表失败");
        }
    }

    @Override
    public Map<String, Object> getStatistics(Long floorId, Long buildingId) {
        try {
            Map<String, Object> statistics = new HashMap<>();

            LambdaQueryWrapper<AssetParking> queryWrapper = new LambdaQueryWrapper<>();
            queryWrapper.eq(AssetParking::getDeleted, 0);

            if (floorId != null) {
                queryWrapper.eq(AssetParking::getFloorId, floorId);
            }
            if (buildingId != null) {
                queryWrapper.eq(AssetParking::getBuildingId, buildingId);
            }

            List<AssetParking> list = this.list(queryWrapper);

            statistics.put("total", list.size());
            statistics.put("available", list.stream().filter(p -> "AVAILABLE".equals(p.getStatus())).count());
            statistics.put("rented", list.stream().filter(p -> "RENTED".equals(p.getStatus())).count());
            statistics.put("maintenance", list.stream().filter(p -> "MAINTENANCE".equals(p.getStatus())).count());

            return statistics;
        } catch (Exception e) {
            log.error("获取车位统计信息失败", e);
            throw BusinessException.systemError("获取统计信息失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean updatePosition(Long id, String positionJson) {
        try {
            if (id == null) {
                throw BusinessException.badRequest("车位ID不能为空");
            }
            if (!StringUtils.hasText(positionJson)) {
                throw BusinessException.badRequest("位置信息不能为空");
            }

            AssetParking parking = getById(id);
            if (parking == null) {
                throw BusinessException.notFound("车位不存在");
            }

            parking.setPosition(positionJson);
            parking.setUpdateTime(LocalDateTime.now());
            return this.updateById(parking);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("更新车位坐标失败, id: {}", id, e);
            throw BusinessException.systemError("更新车位坐标失败");
        }
    }

    @Override
    public int updateNullDeptId(Long deptId) {
        LambdaUpdateWrapper<AssetParking> wrapper = new LambdaUpdateWrapper<>();
        wrapper.set(AssetParking::getDeptId, deptId)
               .isNull(AssetParking::getDeptId)
               .eq(AssetParking::getDeleted, 0);
        return assetParkingMapper.update(null, wrapper);
    }

    private boolean isValidStatus(String status) {
        return "AVAILABLE".equals(status) || "RENTED".equals(status) || "MAINTENANCE".equals(status);
    }
}
