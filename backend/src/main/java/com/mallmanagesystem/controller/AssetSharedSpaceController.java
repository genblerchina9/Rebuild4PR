package com.mallmanagesystem.controller;

import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.entity.AssetSharedSpace;
import com.mallmanagesystem.service.IAssetSharedSpaceService;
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
 * 共享空间管理控制器
 *
 * @author system
 * @version 1.0.0
 * @since 2025-01-21
 */
@Slf4j
@RestController
@RequestMapping("/asset/shared-space")
@RequiredArgsConstructor
@Validated
public class AssetSharedSpaceController {

    private final IAssetSharedSpaceService assetSharedSpaceService;

    @GetMapping("/page")
    @PreAuthorize("hasAuthority('asset:sharedspace:list')")
    public Result<PageResult<AssetSharedSpace>> getPage(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "20") Integer size,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String status) {
        try {
            PageResult<AssetSharedSpace> result = assetSharedSpaceService.getPage(page, size, keyword, status);
            return Result.success(result);
        } catch (Exception e) {
            log.error("分页查询共享空间列表失败", e);
            return Result.error("查询共享空间列表失败");
        }
    }

    @GetMapping("/list")
    @PreAuthorize("hasAuthority('asset:sharedspace:list')")
    public Result<List<AssetSharedSpace>> getAll() {
        try {
            List<AssetSharedSpace> list = assetSharedSpaceService.getAll();
            return Result.success(list);
        } catch (Exception e) {
            log.error("获取所有共享空间列表失败", e);
            return Result.error("获取共享空间列表失败");
        }
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('asset:sharedspace:query')")
    public Result<AssetSharedSpace> getById(@PathVariable @NotNull Long id) {
        try {
            AssetSharedSpace sharedSpace = assetSharedSpaceService.getById(id);
            return Result.success(sharedSpace);
        } catch (Exception e) {
            log.error("根据ID获取共享空间详情失败, id: {}", id, e);
            return Result.error(e.getMessage());
        }
    }

    @PostMapping("/create")
    @PreAuthorize("hasAuthority('asset:sharedspace:create')")
    public Result<Void> create(@Valid @RequestBody AssetSharedSpace sharedSpace) {
        try {
            boolean result = assetSharedSpaceService.create(sharedSpace);
            if (result) {
                return Result.success();
            } else {
                return Result.error("创建共享空间失败");
            }
        } catch (Exception e) {
            log.error("创建共享空间失败", e);
            return Result.error(e.getMessage());
        }
    }

    @PutMapping("/update")
    @PreAuthorize("hasAuthority('asset:sharedspace:update')")
    public Result<Void> update(@Valid @RequestBody AssetSharedSpace sharedSpace) {
        try {
            boolean result = assetSharedSpaceService.update(sharedSpace);
            if (result) {
                return Result.success();
            } else {
                return Result.error("更新共享空间失败");
            }
        } catch (Exception e) {
            log.error("更新共享空间失败", e);
            return Result.error(e.getMessage());
        }
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('asset:sharedspace:delete')")
    public Result<Void> delete(@PathVariable @NotNull Long id) {
        try {
            boolean result = assetSharedSpaceService.delete(id);
            if (result) {
                return Result.success();
            } else {
                return Result.error("删除共享空间失败");
            }
        } catch (Exception e) {
            log.error("删除共享空间失败, id: {}", id, e);
            return Result.error(e.getMessage());
        }
    }

    @DeleteMapping("/batch")
    @PreAuthorize("hasAuthority('asset:sharedspace:delete')")
    public Result<Void> deleteBatch(@RequestBody List<Long> ids) {
        try {
            boolean result = assetSharedSpaceService.deleteBatch(ids);
            if (result) {
                return Result.success();
            } else {
                return Result.error("批量删除共享空间失败");
            }
        } catch (Exception e) {
            log.error("批量删除共享空间失败", e);
            return Result.error("批量删除共享空间失败");
        }
    }

    @PutMapping("/{id}/status/{status}")
    @PreAuthorize("hasAuthority('asset:sharedspace:update')")
    public Result<Void> updateStatus(
            @PathVariable @NotNull Long id,
            @PathVariable @NotBlank String status) {
        try {
            boolean result = assetSharedSpaceService.updateStatus(id, status);
            if (result) {
                return Result.success();
            } else {
                return Result.error("更新共享空间状态失败");
            }
        } catch (Exception e) {
            log.error("更新共享空间状态失败, id: {}, status: {}", id, status, e);
            return Result.error(e.getMessage());
        }
    }

    @GetMapping("/check-code")
    @PreAuthorize("hasAuthority('asset:sharedspace:list')")
    public Result<Boolean> checkCodeExists(
            @RequestParam @NotBlank String spaceCode,
            @RequestParam(required = false) Long excludeId) {
        try {
            boolean exists = assetSharedSpaceService.checkCodeExists(spaceCode, excludeId);
            return Result.success(!exists);
        } catch (Exception e) {
            log.error("检查空间编码是否存在失败", e);
            return Result.error("检查空间编码失败");
        }
    }

    @GetMapping("/floor/{floorId}")
    @PreAuthorize("hasAuthority('asset:sharedspace:list')")
    public Result<List<AssetSharedSpace>> getByFloorId(@PathVariable @NotNull Long floorId) {
        try {
            List<AssetSharedSpace> list = assetSharedSpaceService.getByFloorId(floorId);
            return Result.success(list);
        } catch (Exception e) {
            log.error("根据楼层ID获取共享空间列表失败, floorId: {}", floorId, e);
            return Result.error(e.getMessage());
        }
    }

    @GetMapping("/building/{buildingId}")
    @PreAuthorize("hasAuthority('asset:sharedspace:list')")
    public Result<List<AssetSharedSpace>> getByBuildingId(@PathVariable @NotNull Long buildingId) {
        try {
            List<AssetSharedSpace> list = assetSharedSpaceService.getByBuildingId(buildingId);
            return Result.success(list);
        } catch (Exception e) {
            log.error("根据建筑物ID获取共享空间列表失败, buildingId: {}", buildingId, e);
            return Result.error(e.getMessage());
        }
    }

    @GetMapping("/statistics")
    @PreAuthorize("hasAuthority('asset:sharedspace:list')")
    public Result<Map<String, Object>> getStatistics(
            @RequestParam(required = false) Long floorId,
            @RequestParam(required = false) Long buildingId) {
        try {
            Map<String, Object> statistics = assetSharedSpaceService.getStatistics(floorId, buildingId);
            return Result.success(statistics);
        } catch (Exception e) {
            log.error("获取共享空间统计信息失败", e);
            return Result.error("获取统计信息失败");
        }
    }

    @PutMapping("/{id}/position")
    @PreAuthorize("hasAuthority('asset:sharedspace:update')")
    public Result<Void> updatePosition(
            @PathVariable @NotNull Long id,
            @RequestBody Map<String, String> positionData) {
        try {
            String positionJson = positionData.get("position");
            boolean result = assetSharedSpaceService.updatePosition(id, positionJson);
            if (result) {
                return Result.success();
            } else {
                return Result.error("更新共享空间坐标失败");
            }
        } catch (Exception e) {
            log.error("更新共享空间坐标失败, id: {}", id, e);
            return Result.error(e.getMessage());
        }
    }
}
