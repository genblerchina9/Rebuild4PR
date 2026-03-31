package com.mallmanagesystem.controller;

import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.entity.AssetFloor;
import com.mallmanagesystem.service.IAssetFloorService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import com.mallmanagesystem.util.SecurityUtils;

import java.util.List;
import java.util.Map;

/**
 * 楼层管理控制器
 *
 * @author system
 * @version 1.0.0
 * @since 2025-10-28
 */
@Slf4j
@RestController
@RequestMapping("/asset/floor")
@RequiredArgsConstructor
@Validated
public class AssetFloorController {

    private final IAssetFloorService assetFloorService;

    @GetMapping("/page")
    @PreAuthorize("hasAuthority('asset:floor:list')")
    public Result<PageResult<AssetFloor>> getFloorPage(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "20") Integer size,
            @RequestParam(required = false) Long buildingId,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Integer status) {
        try {
            // 组织过滤：非总部用户只能查看本组织数据
            Long effectiveOrgId = null;
            Integer orgLevel = SecurityUtils.getCurrentOrgLevel();
            if (orgLevel != null && orgLevel != 1) {
                effectiveOrgId = SecurityUtils.getCurrentOrgId();
            }
            PageResult<AssetFloor> result = assetFloorService.getFloorPage(page, size, buildingId, keyword, status, effectiveOrgId);
            return Result.success(result);
        } catch (Exception e) {
            log.error("分页查询楼层列表失败", e);
            return Result.error("查询楼层列表失败");
        }
    }

    @GetMapping("/list")
    @PreAuthorize("hasAuthority('asset:floor:list')")
    public Result<List<AssetFloor>> getAllFloors() {
        try {
            List<AssetFloor> floors = assetFloorService.getAllFloors();
            return Result.success(floors);
        } catch (Exception e) {
            log.error("获取所有楼层列表失败", e);
            return Result.error("获取楼层列表失败");
        }
    }

    @GetMapping("/building/{buildingId}")
    @PreAuthorize("hasAuthority('asset:floor:list')")
    public Result<List<AssetFloor>> getFloorsByBuildingId(@PathVariable @NotNull Long buildingId) {
        try {
            List<AssetFloor> floors = assetFloorService.getFloorsByBuildingId(buildingId);
            return Result.success(floors);
        } catch (Exception e) {
            log.error("根据建筑物ID获取楼层列表失败, buildingId: {}", buildingId, e);
            return Result.error("获取楼层列表失败");
        }
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('asset:floor:query')")
    public Result<AssetFloor> getFloorById(@PathVariable @NotNull Long id) {
        try {
            AssetFloor floor = assetFloorService.getFloorById(id);
            return Result.success(floor);
        } catch (Exception e) {
            log.error("根据ID获取楼层详情失败, id: {}", id, e);
            return Result.error(e.getMessage());
        }
    }

    @PostMapping("/create")
    @PreAuthorize("hasAuthority('asset:floor:create')")
    public Result<Void> createFloor(@Valid @RequestBody AssetFloor floor) {
        try {
            boolean result = assetFloorService.createFloor(floor);
            if (result) {
                return Result.success();
            } else {
                return Result.error("创建楼层失败");
            }
        } catch (Exception e) {
            log.error("创建楼层失败", e);
            return Result.error(e.getMessage());
        }
    }

    @PutMapping("/update")
    @PreAuthorize("hasAuthority('asset:floor:update')")
    public Result<Void> updateFloor(@Valid @RequestBody AssetFloor floor) {
        try {
            boolean result = assetFloorService.updateFloor(floor);
            if (result) {
                return Result.success();
            } else {
                return Result.error("更新楼层失败");
            }
        } catch (Exception e) {
            log.error("更新楼层失败", e);
            return Result.error(e.getMessage());
        }
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('asset:floor:remove')")
    public Result<Void> deleteFloor(@PathVariable @NotNull Long id) {
        try {
            boolean result = assetFloorService.deleteFloor(id);
            if (result) {
                return Result.success();
            } else {
                return Result.error("删除楼层失败");
            }
        } catch (Exception e) {
            log.error("删除楼层失败, id: {}", id, e);
            return Result.error(e.getMessage());
        }
    }

    @DeleteMapping("/batch")
    @PreAuthorize("hasAuthority('asset:floor:remove')")
    public Result<Void> deleteFloors(@RequestBody List<Long> ids) {
        try {
            boolean result = assetFloorService.deleteFloors(ids);
            if (result) {
                return Result.success();
            } else {
                return Result.error("批量删除楼层失败");
            }
        } catch (Exception e) {
            log.error("批量删除楼层失败", e);
            return Result.error(e.getMessage());
        }
    }

    @PutMapping("/{id}/status/{status}")
    @PreAuthorize("hasAuthority('asset:floor:update')")
    public Result<Void> updateFloorStatus(
            @PathVariable @NotNull Long id,
            @PathVariable @NotNull Integer status) {
        try {
            boolean result = assetFloorService.updateFloorStatus(id, status);
            if (result) {
                return Result.success();
            } else {
                return Result.error("更新楼层状态失败");
            }
        } catch (Exception e) {
            log.error("更新楼层状态失败, id: {}, status: {}", id, status, e);
            return Result.error(e.getMessage());
        }
    }

    @GetMapping("/check-code")
    @PreAuthorize("hasAuthority('asset:floor:list')")
    public Result<Boolean> checkFloorCodeExists(
            @RequestParam @NotBlank String floorCode,
            @RequestParam(required = false) Long excludeId) {
        try {
            boolean exists = assetFloorService.checkFloorCodeExists(floorCode, excludeId);
            return Result.success(!exists);
        } catch (Exception e) {
            log.error("检查楼层编码是否存在失败, floorCode: {}, excludeId: {}", floorCode, excludeId, e);
            return Result.error("检查楼层编码失败");
        }
    }

    @GetMapping("/check-number")
    @PreAuthorize("hasAuthority('asset:floor:list')")
    public Result<Boolean> checkFloorNumberExists(
            @RequestParam @NotNull Long buildingId,
            @RequestParam @NotNull Integer floorNumber,
            @RequestParam(required = false) Long excludeId) {
        try {
            boolean exists = assetFloorService.checkFloorNumberExists(buildingId, floorNumber, excludeId);
            return Result.success(!exists);
        } catch (Exception e) {
            log.error("检查楼层号是否存在失败, buildingId: {}, floorNumber: {}, excludeId: {}", buildingId, floorNumber, excludeId, e);
            return Result.error("检查楼层号失败");
        }
    }

    @GetMapping("/statistics")
    @PreAuthorize("hasAuthority('asset:floor:list')")
    public Result<Object> getFloorStatistics(@RequestParam(required = false) Long buildingId) {
        try {
            Map<String, Object> statistics = assetFloorService.getFloorStatistics(buildingId);
            return Result.success(statistics);
        } catch (Exception e) {
            log.error("获取楼层统计信息失败", e);
            return Result.error("获取统计信息失败");
        }
    }

    @PutMapping("/batch-status")
    @PreAuthorize("hasAuthority('asset:floor:update')")
    public Result<String> batchUpdateStatus(@RequestBody Long[] floorIds, @RequestParam Integer status) {
        try {
            int count = assetFloorService.batchUpdateStatus(floorIds, status);
            return Result.success("批量更新楼层状态成功，共更新 " + count + " 个楼层");
        } catch (Exception e) {
            log.error("批量更新楼层状态失败", e);
            return Result.error("批量更新状态失败：" + e.getMessage());
        }
    }

    @GetMapping("/{floorId}/detail")
    @PreAuthorize("hasAuthority('asset:floor:query')")
    public Result<Object> getFloorDetail(@PathVariable @NotNull Long floorId) {
        try {
            Object floorDetail = assetFloorService.getFloorDetail(floorId);
            return Result.success(floorDetail);
        } catch (Exception e) {
            log.error("获取楼层详细信息失败, floorId: {}", floorId, e);
            return Result.error("获取楼层详情失败：" + e.getMessage());
        }
    }

    @GetMapping("/with-building")
    @PreAuthorize("hasAuthority('asset:floor:list')")
    public Result<List<AssetFloor>> getFloorListWithBuilding() {
        try {
            List<AssetFloor> floors = assetFloorService.getFloorListWithBuilding();
            return Result.success(floors);
        } catch (Exception e) {
            log.error("获取楼层列表（包含建筑物信息）失败", e);
            return Result.error("获取楼层列表失败");
        }
    }
}