package com.mallmanagesystem.controller;

import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.entity.AssetBuilding;
import com.mallmanagesystem.entity.AssetFloor;
import com.mallmanagesystem.service.IAssetBuildingService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import com.mallmanagesystem.util.SecurityUtils;

import javax.validation.Valid;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import java.util.List;
import java.util.Map;

/**
 * 建筑物管理控制器
 *
 * @author system
 * @version 1.0.0
 * @since 2025-10-28
 */
@Slf4j
@RestController
@RequestMapping("/asset/building")
@RequiredArgsConstructor
@Validated
public class AssetBuildingController {

    private final IAssetBuildingService assetBuildingService;

    @GetMapping("/page")
    @PreAuthorize("hasAuthority('asset:building:list')")
    public Result<PageResult<AssetBuilding>> getBuildingPage(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "20") Integer size,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Long orgId) {
        try {
            // 非总公司用户强制使用JWT中的orgId（安全兜底）
            Long effectiveOrgId = orgId;
            Integer orgLevel = SecurityUtils.getCurrentOrgLevel();
            if (orgLevel != null && orgLevel != 1) {
                effectiveOrgId = SecurityUtils.getCurrentOrgId();
            }
            PageResult<AssetBuilding> result = assetBuildingService.getBuildingPage(page, size, keyword, effectiveOrgId);
            return Result.success(result);
        } catch (Exception e) {
            log.error("分页查询建筑物列表失败", e);
            return Result.error("查询建筑物列表失败");
        }
    }

    @GetMapping("/list")
    @PreAuthorize("hasAuthority('asset:building:list')")
    public Result<List<AssetBuilding>> getAllBuildings(
            @RequestParam(required = false) Long orgId) {
        try {
            // 非总公司用户强制使用JWT中的orgId（安全兜底）
            Long effectiveOrgId = orgId;
            Integer orgLevel = SecurityUtils.getCurrentOrgLevel();
            if (orgLevel != null && orgLevel != 1) {
                effectiveOrgId = SecurityUtils.getCurrentOrgId();
            }
            List<AssetBuilding> buildings = assetBuildingService.getAllBuildings(effectiveOrgId);
            return Result.success(buildings);
        } catch (Exception e) {
            log.error("获取所有建筑物列表失败", e);
            return Result.error("获取建筑物列表失败");
        }
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('asset:building:query')")
    public Result<AssetBuilding> getBuildingById(@PathVariable @NotNull Long id) {
        try {
            AssetBuilding building = assetBuildingService.getBuildingById(id);
            return Result.success(building);
        } catch (Exception e) {
            log.error("根据ID获取建筑物详情失败, id: {}", id, e);
            return Result.error(e.getMessage());
        }
    }

    @PostMapping("/create")
    @PreAuthorize("hasAuthority('asset:building:create')")
    public Result<Void> createBuilding(@Valid @RequestBody AssetBuilding building) {
        try {
            // 组织归属逻辑：总部用户可指定任意组织，门店用户强制使用当前组织
            Integer orgLevel = SecurityUtils.getCurrentOrgLevel();
            if (building.getOrgId() == null) {
                // 未指定组织：使用当前用户的组织
                building.setOrgId(SecurityUtils.getCurrentOrgId());
            } else if (orgLevel == null || orgLevel != 1) {
                // 非总部用户不允许指定组织，强制使用当前用户的组织
                building.setOrgId(SecurityUtils.getCurrentOrgId());
            }
            // 总部用户（orgLevel==1）指定了组织则使用指定的值
            boolean result = assetBuildingService.createBuilding(building);
            if (result) {
                return Result.success();
            } else {
                return Result.error("创建建筑物失败");
            }
        } catch (Exception e) {
            log.error("创建建筑物失败", e);
            return Result.error(e.getMessage());
        }
    }

    @PutMapping("/update")
    @PreAuthorize("hasAuthority('asset:building:update')")
    public Result<Void> updateBuilding(@Valid @RequestBody AssetBuilding building) {
        try {
            boolean result = assetBuildingService.updateBuilding(building);
            if (result) {
                return Result.success();
            } else {
                return Result.error("更新建筑物失败");
            }
        } catch (Exception e) {
            log.error("更新建筑物失败", e);
            return Result.error(e.getMessage());
        }
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('asset:building:delete')")
    public Result<Void> deleteBuilding(@PathVariable @NotNull Long id) {
        try {
            boolean result = assetBuildingService.deleteBuilding(id);
            if (result) {
                return Result.success();
            } else {
                return Result.error("删除建筑物失败");
            }
        } catch (Exception e) {
            log.error("删除建筑物失败, id: {}", id, e);
            return Result.error(e.getMessage());
        }
    }

    @DeleteMapping("/batch")
    @PreAuthorize("hasAuthority('asset:building:delete')")
    public Result<Void> deleteBuildings(@RequestBody List<Long> ids) {
        try {
            boolean result = assetBuildingService.deleteBuildings(ids);
            if (result) {
                return Result.success();
            } else {
                return Result.error("批量删除建筑物失败");
            }
        } catch (Exception e) {
            log.error("批量删除建筑物失败", e);
            return Result.error(e.getMessage());
        }
    }

    @PutMapping("/{id}/status/{status}")
    @PreAuthorize("hasAuthority('asset:building:update')")
    public Result<Void> updateBuildingStatus(
            @PathVariable @NotNull Long id,
            @PathVariable @NotNull Integer status) {
        try {
            boolean result = assetBuildingService.updateBuildingStatus(id, status);
            if (result) {
                return Result.success();
            } else {
                return Result.error("更新建筑物状态失败");
            }
        } catch (Exception e) {
            log.error("更新建筑物状态失败, id: {}, status: {}", id, status, e);
            return Result.error(e.getMessage());
        }
    }

    @GetMapping("/check-code")
    @PreAuthorize("hasAuthority('asset:building:list')")
    public Result<Boolean> checkBuildingCodeExists(
            @RequestParam @NotBlank String buildingCode,
            @RequestParam(required = false) Long excludeId) {
        try {
            boolean exists = assetBuildingService.checkBuildingCodeExists(buildingCode, excludeId);
            return Result.success(!exists);
        } catch (Exception e) {
            log.error("检查建筑物编码是否存在失败, buildingCode: {}, excludeId: {}", buildingCode, excludeId, e);
            return Result.error("检查建筑物编码失败");
        }
    }

    @GetMapping("/type/{buildingType}")
    @PreAuthorize("hasAuthority('asset:building:list')")
    public Result<List<AssetBuilding>> getBuildingsByType(@PathVariable @NotBlank String buildingType) {
        try {
            List<AssetBuilding> buildings = assetBuildingService.getBuildingsByType(buildingType);
            return Result.success(buildings);
        } catch (Exception e) {
            log.error("根据类型获取建筑物列表失败, buildingType: {}", buildingType, e);
            return Result.error("获取建筑物列表失败");
        }
    }

    /**
     * 获取建筑物楼层列表
     */
    @GetMapping("/{buildingId}/floors")
    @PreAuthorize("hasAuthority('asset:building:list')")
    public Result<List<AssetFloor>> getBuildingFloors(@PathVariable @NotNull Long buildingId) {
        try {
            List<AssetFloor> floors = assetBuildingService.getBuildingFloors(buildingId);
            return Result.success(floors);
        } catch (Exception e) {
            log.error("获取建筑物楼层列表失败, buildingId: {}", buildingId, e);
            return Result.error("获取楼层列表失败");
        }
    }

    /**
     * 获取建筑物统计信息
     */
    @GetMapping("/statistics")
    @PreAuthorize("hasAuthority('asset:building:list')")
    public Result<Object> getBuildingStatistics() {
        try {
            Map<String, Object> statistics = assetBuildingService.getBuildingStatistics();
            return Result.success(statistics);
        } catch (Exception e) {
            log.error("获取建筑物统计信息失败", e);
            return Result.error("获取统计信息失败");
        }
    }

    /**
     * 批量更新建筑物状态
     */
    @PutMapping("/batch-status")
    @PreAuthorize("hasAuthority('asset:building:update')")
    public Result<String> batchUpdateStatus(@RequestBody Long[] buildingIds, @RequestParam Integer status) {
        try {
            int count = assetBuildingService.batchUpdateStatus(buildingIds, status);
            return Result.success("批量更新建筑物状态成功，共更新 " + count + " 个建筑物");
        } catch (Exception e) {
            log.error("批量更新建筑物状态失败", e);
            return Result.error("批量更新状态失败：" + e.getMessage());
        }
    }

    /**
     * 获取建筑物详细信息（包含楼层信息）
     */
    @GetMapping("/{buildingId}/detail")
    @PreAuthorize("hasAuthority('asset:building:query')")
    public Result<Object> getBuildingDetail(@PathVariable @NotNull Long buildingId) {
        try {
            Object buildingDetail = assetBuildingService.getBuildingDetail(buildingId);
            return Result.success(buildingDetail);
        } catch (Exception e) {
            log.error("获取建筑物详细信息失败, buildingId: {}", buildingId, e);
            return Result.error("获取建筑物详情失败：" + e.getMessage());
        }
    }

    /**
     * 检查建筑物名称唯一性
     */
    @GetMapping("/check-name")
    @PreAuthorize("hasAuthority('asset:building:list')")
    public Result<Boolean> checkBuildingNameUnique(
            @RequestParam @NotBlank String buildingName,
            @RequestParam(required = false) Long excludeId) {
        try {
            boolean isUnique = assetBuildingService.checkBuildingNameUnique(buildingName, excludeId);
            return Result.success(isUnique);
        } catch (Exception e) {
            log.error("检查建筑物名称唯一性失败, buildingName: {}, excludeId: {}", buildingName, excludeId, e);
            return Result.error("检查建筑物名称失败");
        }
    }
}