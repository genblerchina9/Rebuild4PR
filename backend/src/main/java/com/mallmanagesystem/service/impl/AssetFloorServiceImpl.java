package com.mallmanagesystem.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.mallmanagesystem.common.BusinessException;
import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.entity.AssetBuilding;
import com.mallmanagesystem.entity.AssetFloor;
import com.mallmanagesystem.mapper.AssetBuildingMapper;
import com.mallmanagesystem.mapper.AssetFloorMapper;
import com.mallmanagesystem.service.IAssetFloorService;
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
 * 楼层Service实现类
 *
 * @author system
 * @version 1.0.0
 * @since 2025-10-28
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AssetFloorServiceImpl extends ServiceImpl<AssetFloorMapper, AssetFloor> implements IAssetFloorService {

    private final AssetFloorMapper assetFloorMapper;
    private final AssetBuildingMapper assetBuildingMapper;
    private final ICodeRuleService codeRuleService;

    @Override
    public PageResult<AssetFloor> getFloorPage(Integer page, Integer size, Long buildingId, String keyword, Integer status, Long effectiveOrgId) {
        try {
            LambdaQueryWrapper<AssetFloor> queryWrapper = new LambdaQueryWrapper<>();
            queryWrapper.eq(AssetFloor::getDeleted, 0);

            // 组织过滤
            if (effectiveOrgId != null) {
                queryWrapper.eq(AssetFloor::getOrgId, effectiveOrgId);
            }

            // 建筑物筛选
            if (buildingId != null) {
                queryWrapper.eq(AssetFloor::getBuildingId, buildingId);
            }

            // 状态筛选
            if (status != null) {
                queryWrapper.eq(AssetFloor::getStatus, status);
            }

            // 关键词搜索
            if (StringUtils.hasText(keyword)) {
                queryWrapper.and(wrapper -> wrapper
                    .like(AssetFloor::getFloorName, keyword)
                    .or()
                    .like(AssetFloor::getFloorCode, keyword)
                    .or()
                    .like(AssetFloor::getMainBusinessType, keyword)
                );
            }

            // 排序
            queryWrapper.orderByAsc(AssetFloor::getBuildingId)
                      .orderByAsc(AssetFloor::getFloorNumber)
                      .orderByAsc(AssetFloor::getSortOrder)
                      .orderByDesc(AssetFloor::getCreateTime);

            // 分页查询
            IPage<AssetFloor> pageInfo = new Page<>(page, size);
            pageInfo = this.page(pageInfo, queryWrapper);

            return PageResult.of(pageInfo.getRecords(), pageInfo.getTotal(), page, size);
        } catch (Exception e) {
            log.error("分页查询楼层列表失败", e);
            throw BusinessException.systemError("查询楼层列表失败");
        }
    }

    @Override
    public List<AssetFloor> getAllFloors() {
        try {
            LambdaQueryWrapper<AssetFloor> queryWrapper = new LambdaQueryWrapper<>();
            queryWrapper.eq(AssetFloor::getDeleted, 0)
                      .orderByAsc(AssetFloor::getBuildingId)
                      .orderByAsc(AssetFloor::getFloorNumber)
                      .orderByAsc(AssetFloor::getSortOrder)
                      .orderByDesc(AssetFloor::getCreateTime);

            return this.list(queryWrapper);
        } catch (Exception e) {
            log.error("获取所有楼层列表失败", e);
            throw BusinessException.systemError("获取楼层列表失败");
        }
    }

    @Override
    public List<AssetFloor> getFloorsByBuildingId(Long buildingId) {
        try {
            if (buildingId == null) {
                throw BusinessException.badRequest("建筑物ID不能为空");
            }

            // 检查建筑物是否存在
            AssetBuilding building = assetBuildingMapper.selectById(buildingId);
            if (building == null || building.getDeleted() == 1) {
                throw BusinessException.notFound("建筑物不存在");
            }

            return assetFloorMapper.selectFloorsByBuildingId(buildingId);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("根据建筑物ID获取楼层列表失败, buildingId: {}", buildingId, e);
            throw BusinessException.systemError("获取楼层列表失败");
        }
    }

    @Override
    public AssetFloor getFloorById(Long id) {
        try {
            if (id == null) {
                throw BusinessException.badRequest("楼层ID不能为空");
            }

            AssetFloor floor = this.getById(id);
            if (floor == null || floor.getDeleted() == 1) {
                throw BusinessException.notFound("楼层不存在");
            }

            // 设置关联的建筑物信息
            if (floor.getBuildingId() != null) {
                AssetBuilding building = assetBuildingMapper.selectById(floor.getBuildingId());
                floor.setBuilding(building);
            }

            return floor;
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("根据ID获取楼层详情失败, id: {}", id, e);
            throw BusinessException.systemError("获取楼层详情失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean createFloor(AssetFloor floor) {
        try {
            if (floor == null) {
                throw BusinessException.badRequest("楼层信息不能为空");
            }

            // 验证必填字段
            if (floor.getBuildingId() == null) {
                throw BusinessException.badRequest("建筑物ID不能为空");
            }
            if (!StringUtils.hasText(floor.getFloorName())) {
                throw BusinessException.badRequest("楼层名称不能为空");
            }
            if (floor.getFloorNumber() == null) {
                throw BusinessException.badRequest("楼层号不能为空");
            }

            // 检查建筑物是否存在
            AssetBuilding building = assetBuildingMapper.selectById(floor.getBuildingId());
            if (building == null || building.getDeleted() == 1) {
                throw BusinessException.notFound("建筑物不存在");
            }

            // 校验楼层面积不超过建筑物剩余可分配面积
            BigDecimal existingFloorArea = BigDecimal.ZERO;
            List<AssetFloor> existingFloors = assetFloorMapper.selectFloorsByBuildingId(floor.getBuildingId());
            for (AssetFloor existing : existingFloors) {
                if (existing.getTotalArea() != null) {
                    existingFloorArea = existingFloorArea.add(existing.getTotalArea());
                }
            }
            BigDecimal buildingTotalArea = building.getTotalArea() != null ? building.getTotalArea() : BigDecimal.ZERO;
            BigDecimal remainingArea = buildingTotalArea.subtract(existingFloorArea);
            if (floor.getTotalArea() != null && floor.getTotalArea().compareTo(remainingArea) > 0) {
                throw BusinessException.badRequest("楼层总面积不能超过建筑物剩余可分配面积，建筑物剩余面积：" + remainingArea + " 平方米");
            }

            // 编码自动生成：{BUILDING_CODE}-F{YYMM}{SEQ}
            // buildingCode 作为 seqKeyPrefix，确保同建筑物下楼层编码唯一
            if (!StringUtils.hasText(floor.getFloorCode())) {
                String generatedCode = codeRuleService.generateNextCode("FLOOR", building.getBuildingCode());
                floor.setFloorCode(generatedCode);
            } else {
                if (checkFloorCodeExists(floor.getFloorCode(), null)) {
                    throw BusinessException.badRequest("楼层编码已存在");
                }
            }

            // 检查楼层号在建筑物内是否重复
            if (checkFloorNumberExists(floor.getBuildingId(), floor.getFloorNumber(), null)) {
                throw BusinessException.badRequest("该楼层号在此建筑物中已存在");
            }

            // 继承建筑物的组织ID
            if (floor.getOrgId() == null && building.getOrgId() != null) {
                floor.setOrgId(building.getOrgId());
            }

            // 设置默认值
            if (floor.getStatus() == null) {
                floor.setStatus(1);
            }
            if (floor.getSortOrder() == null) {
                floor.setSortOrder(floor.getFloorNumber() * 10);
            }
            if (floor.getTotalArea() == null) {
                floor.setTotalArea(java.math.BigDecimal.ZERO);
            }
            if (floor.getRentableArea() == null) {
                floor.setRentableArea(java.math.BigDecimal.ZERO);
            }

            boolean result = this.save(floor);

            // 更新建筑物的楼层数
            if (result) {
                updateBuildingFloorCount(floor.getBuildingId());
            }

            return result;
        } catch (BusinessException e) {
            throw e;
        } catch (org.springframework.dao.DuplicateKeyException e) {
            log.error("创建楼层失败: 编码重复", e);
            throw BusinessException.badRequest("楼层编码已存在（可能被已删除的数据占用），请更换编码");
        } catch (Exception e) {
            log.error("创建楼层失败", e);
            throw BusinessException.systemError("创建楼层失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean updateFloor(AssetFloor floor) {
        try {
            if (floor == null || floor.getId() == null) {
                throw BusinessException.badRequest("楼层ID不能为空");
            }

            // 检查楼层是否存在
            AssetFloor existingFloor = getFloorById(floor.getId());
            if (existingFloor == null) {
                throw BusinessException.notFound("楼层不存在");
            }

            // 验证必填字段
            if (!StringUtils.hasText(floor.getFloorName())) {
                throw BusinessException.badRequest("楼层名称不能为空");
            }
            if (!StringUtils.hasText(floor.getFloorCode())) {
                throw BusinessException.badRequest("楼层编码不能为空");
            }
            if (floor.getFloorNumber() == null) {
                throw BusinessException.badRequest("楼层号不能为空");
            }

            // 检查楼层编码是否已存在（排除当前楼层）
            if (!Objects.equals(existingFloor.getFloorCode(), floor.getFloorCode()) &&
                checkFloorCodeExists(floor.getFloorCode(), floor.getId())) {
                throw BusinessException.badRequest("楼层编码已存在");
            }

            // 检查楼层号在建筑物内是否重复（排除当前楼层）
            Long buildingId = floor.getBuildingId() != null ? floor.getBuildingId() : existingFloor.getBuildingId();
            if (!Objects.equals(existingFloor.getFloorNumber(), floor.getFloorNumber()) &&
                checkFloorNumberExists(buildingId, floor.getFloorNumber(), floor.getId())) {
                throw BusinessException.badRequest("该楼层号在此建筑物中已存在");
            }

            // 校验楼层面积不超过建筑物剩余可分配面积（编辑时排除自身）
            AssetBuilding building = assetBuildingMapper.selectById(buildingId);
            if (building != null && floor.getTotalArea() != null) {
                BigDecimal buildingTotalArea = building.getTotalArea() != null ? building.getTotalArea() : BigDecimal.ZERO;
                List<AssetFloor> otherFloors = assetFloorMapper.selectFloorsByBuildingId(buildingId).stream()
                    .filter(f -> !f.getId().equals(floor.getId()))
                    .collect(Collectors.toList());
                BigDecimal otherFloorArea = otherFloors.stream()
                    .filter(f -> f.getTotalArea() != null)
                    .map(AssetFloor::getTotalArea)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
                BigDecimal remainingArea = buildingTotalArea.subtract(otherFloorArea);
                if (floor.getTotalArea().compareTo(remainingArea) > 0) {
                    throw BusinessException.badRequest("楼层总面积不能超过建筑物剩余可分配面积，建筑物剩余面积：" + remainingArea + " 平方米");
                }
            }

            // 保持不能修改的字段
            floor.setCreateBy(existingFloor.getCreateBy());
            floor.setCreateTime(existingFloor.getCreateTime());

            boolean result = this.updateById(floor);

            // 更新建筑物的楼层数
            if (result) {
                updateBuildingFloorCount(buildingId);
            }

            return result;
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("更新楼层失败", e);
            throw BusinessException.systemError("更新楼层失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deleteFloor(Long id) {
        try {
            if (id == null) {
                throw BusinessException.badRequest("楼层ID不能为空");
            }

            // 检查楼层是否存在
            AssetFloor floor = getFloorById(id);
            if (floor == null) {
                throw BusinessException.notFound("楼层不存在");
            }

            // TODO: 检查是否有关联的铺位等资产，如果有则不能删除
            // 这里暂时不做关联检查，实际项目中需要加上

            Long buildingId = floor.getBuildingId();

            // 逻辑删除（使用 removeById，MyBatis-Plus 会自动转为 UPDATE SET deleted=1）
            boolean result = this.removeById(id);

            // 更新建筑物的楼层数
            if (result) {
                updateBuildingFloorCount(buildingId);
            }

            return result;
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("删除楼层失败, id: {}", id, e);
            throw BusinessException.systemError("删除楼层失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deleteFloors(List<Long> ids) {
        try {
            if (ids == null || ids.isEmpty()) {
                throw BusinessException.badRequest("楼层ID列表不能为空");
            }

            boolean result = true;
            for (Long id : ids) {
                if (!deleteFloor(id)) {
                    result = false;
                }
            }
            return result;
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("批量删除楼层失败", e);
            throw BusinessException.systemError("批量删除楼层失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean updateFloorStatus(Long id, Integer status) {
        try {
            if (id == null) {
                throw BusinessException.badRequest("楼层ID不能为空");
            }
            if (status == null || (status != 0 && status != 1)) {
                throw BusinessException.badRequest("状态值无效");
            }

            // 检查楼层是否存在
            AssetFloor floor = getFloorById(id);
            if (floor == null) {
                throw BusinessException.notFound("楼层不存在");
            }

            floor.setStatus(status);
            floor.setUpdateTime(LocalDateTime.now());
            return this.updateById(floor);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("更新楼层状态失败, id: {}, status: {}", id, status, e);
            throw BusinessException.systemError("更新楼层状态失败");
        }
    }

    @Override
    public boolean checkFloorCodeExists(String floorCode, Long excludeId) {
        try {
            if (!StringUtils.hasText(floorCode)) {
                return false;
            }

            int count = assetFloorMapper.checkFloorCodeExists(floorCode, excludeId);
            return count > 0;
        } catch (Exception e) {
            log.error("检查楼层编码是否存在失败, floorCode: {}, excludeId: {}", floorCode, excludeId, e);
            return false;
        }
    }

    @Override
    public boolean checkFloorNumberExists(Long buildingId, Integer floorNumber, Long excludeId) {
        try {
            if (buildingId == null || floorNumber == null) {
                return false;
            }

            LambdaQueryWrapper<AssetFloor> queryWrapper = new LambdaQueryWrapper<>();
            queryWrapper.eq(AssetFloor::getBuildingId, buildingId)
                      .eq(AssetFloor::getFloorNumber, floorNumber)
                      .eq(AssetFloor::getDeleted, 0);

            if (excludeId != null) {
                queryWrapper.ne(AssetFloor::getId, excludeId);
            }

            long count = this.count(queryWrapper);
            return count > 0;
        } catch (Exception e) {
            log.error("检查楼层号是否存在失败, buildingId: {}, floorNumber: {}, excludeId: {}", buildingId, floorNumber, excludeId, e);
            return false;
        }
    }

    @Override
    public Map<String, Object> getFloorStatistics(Long buildingId) {
        try {
            Map<String, Object> statistics = new HashMap<>();

            LambdaQueryWrapper<AssetFloor> queryWrapper = new LambdaQueryWrapper<>();
            queryWrapper.eq(AssetFloor::getDeleted, 0);

            if (buildingId != null) {
                queryWrapper.eq(AssetFloor::getBuildingId, buildingId);
            }

            // 总楼层数量
            long totalFloors = this.count(queryWrapper);
            statistics.put("totalFloors", totalFloors);

            // 正常状态的楼层数量
            queryWrapper.clear();
            queryWrapper.eq(AssetFloor::getDeleted, 0)
                      .eq(AssetFloor::getStatus, 1);

            if (buildingId != null) {
                queryWrapper.eq(AssetFloor::getBuildingId, buildingId);
            }

            long activeFloors = this.count(queryWrapper);
            statistics.put("activeFloors", activeFloors);

            // 停用状态的楼层数量
            long inactiveFloors = totalFloors - activeFloors;
            statistics.put("inactiveFloors", inactiveFloors);

            // 总面积统计
            List<AssetFloor> floors = this.list(queryWrapper);
            java.math.BigDecimal totalArea = floors.stream()
                    .filter(f -> f.getTotalArea() != null)
                    .map(AssetFloor::getTotalArea)
                    .reduce(java.math.BigDecimal.ZERO, java.math.BigDecimal::add);
            statistics.put("totalArea", totalArea);

            // 可租面积统计
            java.math.BigDecimal totalRentableArea = floors.stream()
                    .filter(f -> f.getRentableArea() != null)
                    .map(AssetFloor::getRentableArea)
                    .reduce(java.math.BigDecimal.ZERO, java.math.BigDecimal::add);
            statistics.put("totalRentableArea", totalRentableArea);

            return statistics;
        } catch (Exception e) {
            log.error("获取楼层统计信息失败", e);
            throw BusinessException.systemError("获取统计信息失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int batchUpdateStatus(Long[] floorIds, Integer status) {
        try {
            if (floorIds == null || floorIds.length == 0) {
                throw BusinessException.badRequest("楼层ID列表不能为空");
            }
            if (status == null || (status != 0 && status != 1)) {
                throw BusinessException.badRequest("状态值无效");
            }

            int count = 0;
            for (Long floorId : floorIds) {
                if (updateFloorStatus(floorId, status)) {
                    count++;
                }
            }
            return count;
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("批量更新楼层状态失败", e);
            throw BusinessException.systemError("批量更新状态失败");
        }
    }

    @Override
    public Object getFloorDetail(Long floorId) {
        try {
            if (floorId == null) {
                throw BusinessException.badRequest("楼层ID不能为空");
            }

            // 获取楼层信息
            AssetFloor floor = getFloorById(floorId);
            if (floor == null) {
                throw BusinessException.notFound("楼层不存在");
            }

            // 构建返回结果
            Map<String, Object> floorDetail = new HashMap<>();
            floorDetail.put("floor", floor);
            floorDetail.put("building", floor.getBuilding());

            return floorDetail;
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("获取楼层详细信息失败, floorId: {}", floorId, e);
            throw BusinessException.systemError("获取楼层详情失败");
        }
    }

    @Override
    public List<AssetFloor> getFloorListWithBuilding() {
        try {
            return assetFloorMapper.selectFloorListWithBuilding();
        } catch (Exception e) {
            log.error("获取楼层列表（包含建筑物信息）失败", e);
            throw BusinessException.systemError("获取楼层列表失败");
        }
    }

    /**
     * 更新建筑物的楼层数
     */
    private void updateBuildingFloorCount(Long buildingId) {
        try {
            if (buildingId == null) {
                return;
            }

            int floorCount = assetFloorMapper.countFloorsByBuildingId(buildingId);

            AssetBuilding building = new AssetBuilding();
            building.setId(buildingId);
            building.setFloorCount(floorCount);
            building.setUpdateTime(LocalDateTime.now());

            assetBuildingMapper.updateById(building);
        } catch (Exception e) {
            log.error("更新建筑物楼层数失败, buildingId: {}", buildingId, e);
        }
    }
}