package com.mallmanagesystem.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.mallmanagesystem.annotation.DataPermission;
import com.mallmanagesystem.common.BusinessException;
import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.entity.AssetBuilding;
import com.mallmanagesystem.entity.AssetFloor;
import com.mallmanagesystem.mapper.AssetBuildingMapper;
import com.mallmanagesystem.mapper.AssetFloorMapper;
import com.mallmanagesystem.mapper.SysOrganizationMapper;
import com.mallmanagesystem.service.IAssetBuildingService;
import com.mallmanagesystem.service.ICodeRuleService;

import javax.annotation.PostConstruct;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 建筑物Service实现类
 *
 * @author system
 * @version 1.0.0
 * @since 2025-10-28
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AssetBuildingServiceImpl extends ServiceImpl<AssetBuildingMapper, AssetBuilding> implements IAssetBuildingService {

    private final AssetBuildingMapper assetBuildingMapper;
    private final AssetFloorMapper assetFloorMapper;
    private final ICodeRuleService codeRuleService;
    private final SysOrganizationMapper sysOrganizationMapper;

    /**
     * 启动时迁移旧格式建筑物/楼层编码（去分隔符、缩短流水号）
     * 旧格式: BJ001-BLD0001 / BJ001-BLD0001-F11
     * 新格式: BJ001BLD01 / BJ001BLD01F11
     */
    @PostConstruct
    public void migrateLegacyCodes() {
        // 迁移建筑物编码
        LambdaQueryWrapper<AssetBuilding> buildingWrapper = new LambdaQueryWrapper<>();
        buildingWrapper.eq(AssetBuilding::getDeleted, 0);
        List<AssetBuilding> buildings = assetBuildingMapper.selectList(buildingWrapper);

        for (AssetBuilding building : buildings) {
            String oldCode = building.getBuildingCode();
            if (oldCode != null && oldCode.contains("-")) {
                String newCode = migrateBuildingCode(oldCode);
                if (newCode != null && !newCode.equals(oldCode)) {
                    building.setBuildingCode(newCode);
                    assetBuildingMapper.updateById(building);
                    log.info("迁移建筑物编码: {} -> {}", oldCode, newCode);
                }
            }
        }

        // 迁移楼层编码
        LambdaQueryWrapper<AssetFloor> floorWrapper = new LambdaQueryWrapper<>();
        floorWrapper.eq(AssetFloor::getDeleted, 0);
        List<AssetFloor> floors = assetFloorMapper.selectList(floorWrapper);

        for (AssetFloor floor : floors) {
            String oldCode = floor.getFloorCode();
            if (oldCode != null && oldCode.contains("-")) {
                String newCode = migrateFloorCode(oldCode);
                if (newCode != null && !newCode.equals(oldCode)) {
                    floor.setFloorCode(newCode);
                    assetFloorMapper.updateById(floor);
                    log.info("迁移楼层编码: {} -> {}", oldCode, newCode);
                }
            }
        }
    }

    /**
     * 迁移建筑物编码: BJ001-BLD0001 -> BJ001BLD01
     */
    private String migrateBuildingCode(String oldCode) {
        // 格式: {orgCode}-BLD{4位序号}
        if (!oldCode.contains("-BLD")) return null;
        String[] parts = oldCode.split("-BLD");
        if (parts.length != 2) return null;
        String orgCode = parts[0];
        String seqStr = parts[1];
        try {
            int seq = Integer.parseInt(seqStr);
            return orgCode + "BLD" + String.format("%02d", seq);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /**
     * 迁移楼层编码: BJ001-BLD0001-F11 -> BJ001BLD01F11
     */
    private String migrateFloorCode(String oldCode) {
        // 格式: {orgCode}-BLD{seq}-F{floorSeq}
        // 先迁移建筑部分，再拼接楼层
        if (!oldCode.contains("-BLD")) return null;
        int fIdx = oldCode.lastIndexOf("-F");
        if (fIdx < 0) return null;
        String buildingPart = oldCode.substring(0, fIdx);
        String floorSeq = oldCode.substring(fIdx + 2);
        String migratedBuilding = migrateBuildingCode(buildingPart);
        if (migratedBuilding == null) return null;
        return migratedBuilding + "F" + floorSeq;
    }

    @Override
    @DataPermission(orgFieldName = "primary_dept_id", enableDeptFilter = false)
    public PageResult<AssetBuilding> getBuildingPage(Integer page, Integer size, String keyword, Long orgId) {
        try {
            LambdaQueryWrapper<AssetBuilding> queryWrapper = new LambdaQueryWrapper<>();
            queryWrapper.eq(AssetBuilding::getDeleted, 0);

            // 组织过滤
            if (orgId != null) {
                queryWrapper.eq(AssetBuilding::getOrgId, orgId);
            }

            // 关键词搜索
            if (StringUtils.hasText(keyword)) {
                queryWrapper.and(wrapper -> wrapper
                    .like(AssetBuilding::getBuildingName, keyword)
                    .or()
                    .like(AssetBuilding::getBuildingCode, keyword)
                    .or()
                    .like(AssetBuilding::getAddress, keyword)
                );
            }

            // 排序
            queryWrapper.orderByAsc(AssetBuilding::getSortOrder)
                      .orderByDesc(AssetBuilding::getCreateTime);

            // 分页查询
            IPage<AssetBuilding> pageInfo = new Page<>(page, size);
            pageInfo = this.page(pageInfo, queryWrapper);

            return PageResult.of(pageInfo.getRecords(), pageInfo.getTotal(), page, size);
        } catch (Exception e) {
            log.error("分页查询建筑物列表失败", e);
            throw BusinessException.systemError("查询建筑物列表失败");
        }
    }

    @Override
    @DataPermission(orgFieldName = "primary_dept_id", enableDeptFilter = false)
    public List<AssetBuilding> getAllBuildings(Long orgId) {
        try {
            LambdaQueryWrapper<AssetBuilding> queryWrapper = new LambdaQueryWrapper<>();
            queryWrapper.eq(AssetBuilding::getDeleted, 0);

            // 组织过滤
            if (orgId != null) {
                queryWrapper.eq(AssetBuilding::getOrgId, orgId);
            }

            queryWrapper.orderByAsc(AssetBuilding::getSortOrder)
                      .orderByDesc(AssetBuilding::getCreateTime);

            return this.list(queryWrapper);
        } catch (Exception e) {
            log.error("获取所有建筑物列表失败", e);
            throw BusinessException.systemError("获取建筑物列表失败");
        }
    }

    @Override
    public AssetBuilding getBuildingById(Long id) {
        try {
            if (id == null) {
                throw BusinessException.badRequest("建筑物ID不能为空");
            }

            AssetBuilding building = this.getById(id);
            if (building == null || building.getDeleted() == 1) {
                throw BusinessException.notFound("建筑物不存在");
            }

            return building;
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("根据ID获取建筑物详情失败, id: {}", id, e);
            throw BusinessException.systemError("获取建筑物详情失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean createBuilding(AssetBuilding building) {
        try {
            if (building == null) {
                throw BusinessException.badRequest("建筑物信息不能为空");
            }

            // 验证必填字段
            if (!StringUtils.hasText(building.getBuildingName())) {
                throw BusinessException.badRequest("建筑物名称不能为空");
            }

            // 自动生成建筑物编码（如果未提供）
            if (!StringUtils.hasText(building.getBuildingCode())) {
                if (building.getOrgId() == null) {
                    throw BusinessException.badRequest("组织ID不能为空，请先选择组织");
                }
                // 查询组织编码
                com.mallmanagesystem.entity.SysOrganization org = sysOrganizationMapper.selectById(building.getOrgId());
                if (org == null || !StringUtils.hasText(org.getOrgCode())) {
                    throw BusinessException.badRequest("组织信息不存在或组织编码为空");
                }
                // 生成编码：{ORG_CODE}-BLD{YYMMDD}{SEQ}
                String generatedCode = codeRuleService.generateNextCode("BUILDING", org.getOrgCode());
                building.setBuildingCode(generatedCode);
                log.info("自动生成建筑物编码: {}, orgId: {}, orgCode: {}", generatedCode, building.getOrgId(), org.getOrgCode());
            }

            // 检查建筑物编码是否已存在
            if (checkBuildingCodeExists(building.getBuildingCode(), null)) {
                throw BusinessException.badRequest("建筑物编码已存在");
            }

            // 设置默认值
            if (building.getStatus() == null) {
                building.setStatus(1);
            }
            if (building.getSortOrder() == null) {
                building.setSortOrder(0);
            }
            if (building.getTotalArea() == null) {
                building.setTotalArea(java.math.BigDecimal.ZERO);
            }
            if (building.getFloorCount() == null) {
                building.setFloorCount(0);
            }

            return this.save(building);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("创建建筑物失败", e);
            throw BusinessException.systemError("创建建筑物失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean updateBuilding(AssetBuilding building) {
        try {
            if (building == null || building.getId() == null) {
                throw BusinessException.badRequest("建筑物ID不能为空");
            }

            // 检查建筑物是否存在
            AssetBuilding existingBuilding = getBuildingById(building.getId());
            if (existingBuilding == null) {
                throw BusinessException.notFound("建筑物不存在");
            }

            // 验证必填字段
            if (!StringUtils.hasText(building.getBuildingName())) {
                throw BusinessException.badRequest("建筑物名称不能为空");
            }
            if (!StringUtils.hasText(building.getBuildingCode())) {
                throw BusinessException.badRequest("建筑物编码不能为空");
            }

            // 检查建筑物编码是否已存在（排除当前建筑物）
            if (!Objects.equals(existingBuilding.getBuildingCode(), building.getBuildingCode()) &&
                checkBuildingCodeExists(building.getBuildingCode(), building.getId())) {
                throw BusinessException.badRequest("建筑物编码已存在");
            }

            // 保持不能修改的字段
            building.setCreateBy(existingBuilding.getCreateBy());
            building.setCreateTime(existingBuilding.getCreateTime());

            return this.updateById(building);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("更新建筑物失败", e);
            throw BusinessException.systemError("更新建筑物失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deleteBuilding(Long id) {
        try {
            if (id == null) {
                throw BusinessException.badRequest("建筑物ID不能为空");
            }

            // 检查建筑物是否存在
            AssetBuilding building = getBuildingById(id);
            if (building == null) {
                throw BusinessException.notFound("建筑物不存在");
            }

            // TODO: 检查是否有关联的楼层、铺位等资产，如果有则不能删除
            // 这里暂时不做关联检查，实际项目中需要加上

            // 逻辑删除（使用removeById，MyBatis-Plus会自动处理逻辑删除字段）
            return this.removeById(id);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("删除建筑物失败, id: {}", id, e);
            throw BusinessException.systemError("删除建筑物失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deleteBuildings(List<Long> ids) {
        try {
            if (ids == null || ids.isEmpty()) {
                throw BusinessException.badRequest("建筑物ID列表不能为空");
            }

            boolean result = true;
            for (Long id : ids) {
                if (!deleteBuilding(id)) {
                    result = false;
                }
            }
            return result;
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("批量删除建筑物失败", e);
            throw BusinessException.systemError("批量删除建筑物失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean updateBuildingStatus(Long id, Integer status) {
        try {
            if (id == null) {
                throw BusinessException.badRequest("建筑物ID不能为空");
            }
            if (status == null || (status != 0 && status != 1)) {
                throw BusinessException.badRequest("状态值无效");
            }

            // 检查建筑物是否存在
            AssetBuilding building = getBuildingById(id);
            if (building == null) {
                throw BusinessException.notFound("建筑物不存在");
            }

            building.setStatus(status);
            building.setUpdateTime(LocalDateTime.now());
            return this.updateById(building);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("更新建筑物状态失败, id: {}, status: {}", id, status, e);
            throw BusinessException.systemError("更新建筑物状态失败");
        }
    }

    @Override
    public boolean checkBuildingCodeExists(String buildingCode, Long excludeId) {
        try {
            if (!StringUtils.hasText(buildingCode)) {
                return false;
            }

            int count = assetBuildingMapper.checkBuildingCodeExists(buildingCode, excludeId);
            return count > 0;
        } catch (Exception e) {
            log.error("检查建筑物编码是否存在失败, buildingCode: {}, excludeId: {}", buildingCode, excludeId, e);
            return false;
        }
    }

    @Override
    @DataPermission(orgFieldName = "primary_dept_id", enableDeptFilter = false)
    public List<AssetBuilding> getBuildingsByType(String buildingType) {
        try {
            LambdaQueryWrapper<AssetBuilding> queryWrapper = new LambdaQueryWrapper<>();
            queryWrapper.eq(AssetBuilding::getDeleted, 0)
                      .eq(StringUtils.hasText(buildingType), AssetBuilding::getBuildingType, buildingType)
                      .orderByAsc(AssetBuilding::getSortOrder)
                      .orderByDesc(AssetBuilding::getCreateTime);

            return this.list(queryWrapper);
        } catch (Exception e) {
            log.error("根据类型获取建筑物列表失败, buildingType: {}", buildingType, e);
            throw BusinessException.systemError("获取建筑物列表失败");
        }
    }

    @Override
    public List<AssetFloor> getBuildingFloors(Long buildingId) {
        try {
            if (buildingId == null) {
                throw BusinessException.badRequest("建筑物ID不能为空");
            }

            // 检查建筑物是否存在
            AssetBuilding building = getBuildingById(buildingId);
            if (building == null) {
                throw BusinessException.notFound("建筑物不存在");
            }

            return assetFloorMapper.selectFloorsByBuildingId(buildingId);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("获取建筑物楼层列表失败, buildingId: {}", buildingId, e);
            throw BusinessException.systemError("获取楼层列表失败");
        }
    }

    @Override
    public Map<String, Object> getBuildingStatistics() {
        try {
            Map<String, Object> statistics = new HashMap<>();

            // 总建筑物数量
            long totalBuildings = this.count();
            statistics.put("totalBuildings", totalBuildings);

            // 正常状态的建筑物数量
            long activeBuildings = this.lambdaQuery()
                    .eq(AssetBuilding::getStatus, 1)
                    .eq(AssetBuilding::getDeleted, 0)
                    .count();
            statistics.put("activeBuildings", activeBuildings);

            // 停用状态的建筑物数量
            long inactiveBuildings = totalBuildings - activeBuildings;
            statistics.put("inactiveBuildings", inactiveBuildings);

            // 建筑物类型统计
            List<AssetBuilding> buildings = this.list();
            Map<String, Long> typeStatistics = new HashMap<>();
            for (AssetBuilding building : buildings) {
                if (StringUtils.hasText(building.getBuildingType())) {
                    typeStatistics.merge(building.getBuildingType(), 1L, Long::sum);
                }
            }
            statistics.put("typeStatistics", typeStatistics);

            // 总面积
            java.math.BigDecimal totalArea = buildings.stream()
                    .filter(b -> b.getTotalArea() != null)
                    .map(AssetBuilding::getTotalArea)
                    .reduce(java.math.BigDecimal.ZERO, java.math.BigDecimal::add);
            statistics.put("totalArea", totalArea);

            return statistics;
        } catch (Exception e) {
            log.error("获取建筑物统计信息失败", e);
            throw BusinessException.systemError("获取统计信息失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int batchUpdateStatus(Long[] buildingIds, Integer status) {
        try {
            if (buildingIds == null || buildingIds.length == 0) {
                throw BusinessException.badRequest("建筑物ID列表不能为空");
            }
            if (status == null || (status != 0 && status != 1)) {
                throw BusinessException.badRequest("状态值无效");
            }

            int count = 0;
            for (Long buildingId : buildingIds) {
                if (updateBuildingStatus(buildingId, status)) {
                    count++;
                }
            }
            return count;
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("批量更新建筑物状态失败", e);
            throw BusinessException.systemError("批量更新状态失败");
        }
    }

    @Override
    public Object getBuildingDetail(Long buildingId) {
        try {
            if (buildingId == null) {
                throw BusinessException.badRequest("建筑物ID不能为空");
            }

            // 获取建筑物信息
            AssetBuilding building = getBuildingById(buildingId);
            if (building == null) {
                throw BusinessException.notFound("建筑物不存在");
            }

            // 获取楼层信息
            List<AssetFloor> floors = assetFloorMapper.selectFloorsByBuildingId(buildingId);

            // 构建返回结果
            Map<String, Object> buildingDetail = new HashMap<>();
            buildingDetail.put("building", building);
            buildingDetail.put("floors", floors);
            buildingDetail.put("floorCount", floors.size());

            // 计算楼层总面积
            java.math.BigDecimal totalFloorArea = floors.stream()
                    .filter(f -> f.getTotalArea() != null)
                    .map(AssetFloor::getTotalArea)
                    .reduce(java.math.BigDecimal.ZERO, java.math.BigDecimal::add);
            buildingDetail.put("totalFloorArea", totalFloorArea);

            // 计算可租面积
            java.math.BigDecimal totalRentableArea = floors.stream()
                    .filter(f -> f.getRentableArea() != null)
                    .map(AssetFloor::getRentableArea)
                    .reduce(java.math.BigDecimal.ZERO, java.math.BigDecimal::add);
            buildingDetail.put("totalRentableArea", totalRentableArea);

            return buildingDetail;
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("获取建筑物详细信息失败, buildingId: {}", buildingId, e);
            throw BusinessException.systemError("获取建筑物详情失败");
        }
    }

    @Override
    public boolean checkBuildingNameUnique(String buildingName, Long excludeId) {
        try {
            if (!StringUtils.hasText(buildingName)) {
                return false;
            }

            int count = assetBuildingMapper.checkBuildingNameExists(buildingName, excludeId);
            return count == 0;
        } catch (Exception e) {
            log.error("检查建筑物名称唯一性失败, buildingName: {}, excludeId: {}", buildingName, excludeId, e);
            return false;
        }
    }
}