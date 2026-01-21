package com.mallmanagesystem.controller;

import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.entity.AssetWarehouse;
import com.mallmanagesystem.service.IAssetWarehouseService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import java.util.List;
import java.util.Map;

/**
 * 仓库管理控制器
 *
 * @author system
 * @version 1.0.0
 * @since 2025-01-21
 */
@Slf4j
@RestController
@RequestMapping("/asset/warehouse")
@RequiredArgsConstructor
@Validated
public class AssetWarehouseController {

    private final IAssetWarehouseService assetWarehouseService;

    @GetMapping("/page")
    @PreAuthorize("hasAuthority('asset:warehouse:list')")
    public Result<PageResult<AssetWarehouse>> getPage(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "20") Integer size,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String status) {
        try {
            PageResult<AssetWarehouse> result = assetWarehouseService.getPage(page, size, keyword, status);
            return Result.success(result);
        } catch (Exception e) {
            log.error("分页查询仓库列表失败", e);
            return Result.error("查询仓库列表失败");
        }
    }

    @GetMapping("/list")
    @PreAuthorize("hasAuthority('asset:warehouse:list')")
    public Result<List<AssetWarehouse>> getAll() {
        try {
            List<AssetWarehouse> list = assetWarehouseService.getAll();
            return Result.success(list);
        } catch (Exception e) {
            log.error("获取所有仓库列表失败", e);
            return Result.error("获取仓库列表失败");
        }
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('asset:warehouse:query')")
    public Result<AssetWarehouse> getById(@PathVariable @NotNull Long id) {
        try {
            AssetWarehouse warehouse = assetWarehouseService.getById(id);
            return Result.success(warehouse);
        } catch (Exception e) {
            log.error("根据ID获取仓库详情失败, id: {}", id, e);
            return Result.error(e.getMessage());
        }
    }

    @PostMapping("/create")
    @PreAuthorize("hasAuthority('asset:warehouse:create')")
    public Result<Void> create(@Valid @RequestBody AssetWarehouse warehouse) {
        try {
            boolean result = assetWarehouseService.create(warehouse);
            if (result) {
                return Result.success();
            } else {
                return Result.error("创建仓库失败");
            }
        } catch (Exception e) {
            log.error("创建仓库失败", e);
            return Result.error(e.getMessage());
        }
    }

    @PutMapping("/update")
    @PreAuthorize("hasAuthority('asset:warehouse:update')")
    public Result<Void> update(@Valid @RequestBody AssetWarehouse warehouse) {
        try {
            boolean result = assetWarehouseService.update(warehouse);
            if (result) {
                return Result.success();
            } else {
                return Result.error("更新仓库失败");
            }
        } catch (Exception e) {
            log.error("更新仓库失败", e);
            return Result.error(e.getMessage());
        }
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('asset:warehouse:delete')")
    public Result<Void> delete(@PathVariable @NotNull Long id) {
        try {
            boolean result = assetWarehouseService.delete(id);
            if (result) {
                return Result.success();
            } else {
                return Result.error("删除仓库失败");
            }
        } catch (Exception e) {
            log.error("删除仓库失败, id: {}", id, e);
            return Result.error(e.getMessage());
        }
    }

    @DeleteMapping("/batch")
    @PreAuthorize("hasAuthority('asset:warehouse:delete')")
    public Result<Void> deleteBatch(@RequestBody List<Long> ids) {
        try {
            boolean result = assetWarehouseService.deleteBatch(ids);
            if (result) {
                return Result.success();
            } else {
                return Result.error("批量删除仓库失败");
            }
        } catch (Exception e) {
            log.error("批量删除仓库失败", e);
            return Result.error("批量删除仓库失败");
        }
    }

    @PutMapping("/{id}/status/{status}")
    @PreAuthorize("hasAuthority('asset:warehouse:update')")
    public Result<Void> updateStatus(
            @PathVariable @NotNull Long id,
            @PathVariable @NotBlank String status) {
        try {
            boolean result = assetWarehouseService.updateStatus(id, status);
            if (result) {
                return Result.success();
            } else {
                return Result.error("更新仓库状态失败");
            }
        } catch (Exception e) {
            log.error("更新仓库状态失败, id: {}, status: {}", id, status, e);
            return Result.error(e.getMessage());
        }
    }

    @GetMapping("/check-code")
    @PreAuthorize("hasAuthority('asset:warehouse:list')")
    public Result<Boolean> checkCodeExists(
            @RequestParam @NotBlank String warehouseCode,
            @RequestParam(required = false) Long excludeId) {
        try {
            boolean exists = assetWarehouseService.checkCodeExists(warehouseCode, excludeId);
            return Result.success(!exists);
        } catch (Exception e) {
            log.error("检查仓库编码是否存在失败", e);
            return Result.error("检查仓库编码失败");
        }
    }

    @GetMapping("/floor/{floorId}")
    @PreAuthorize("hasAuthority('asset:warehouse:list')")
    public Result<List<AssetWarehouse>> getByFloorId(@PathVariable @NotNull Long floorId) {
        try {
            List<AssetWarehouse> list = assetWarehouseService.getByFloorId(floorId);
            return Result.success(list);
        } catch (Exception e) {
            log.error("根据楼层ID获取仓库列表失败, floorId: {}", floorId, e);
            return Result.error(e.getMessage());
        }
    }

    @GetMapping("/building/{buildingId}")
    @PreAuthorize("hasAuthority('asset:warehouse:list')")
    public Result<List<AssetWarehouse>> getByBuildingId(@PathVariable @NotNull Long buildingId) {
        try {
            List<AssetWarehouse> list = assetWarehouseService.getByBuildingId(buildingId);
            return Result.success(list);
        } catch (Exception e) {
            log.error("根据建筑物ID获取仓库列表失败, buildingId: {}", buildingId, e);
            return Result.error(e.getMessage());
        }
    }

    @GetMapping("/statistics")
    @PreAuthorize("hasAuthority('asset:warehouse:list')")
    public Result<Map<String, Object>> getStatistics(
            @RequestParam(required = false) Long floorId,
            @RequestParam(required = false) Long buildingId) {
        try {
            Map<String, Object> statistics = assetWarehouseService.getStatistics(floorId, buildingId);
            return Result.success(statistics);
        } catch (Exception e) {
            log.error("获取仓库统计信息失败", e);
            return Result.error("获取统计信息失败");
        }
    }

    @PutMapping("/{id}/position")
    @PreAuthorize("hasAuthority('asset:warehouse:update')")
    public Result<Void> updatePosition(
            @PathVariable @NotNull Long id,
            @RequestBody Map<String, String> positionData) {
        try {
            String positionJson = positionData.get("position");
            boolean result = assetWarehouseService.updatePosition(id, positionJson);
            if (result) {
                return Result.success();
            } else {
                return Result.error("更新仓库坐标失败");
            }
        } catch (Exception e) {
            log.error("更新仓库坐标失败, id: {}", id, e);
            return Result.error(e.getMessage());
        }
    }
}
