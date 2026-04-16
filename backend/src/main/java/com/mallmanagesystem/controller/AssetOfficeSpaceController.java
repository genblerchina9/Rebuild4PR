package com.mallmanagesystem.controller;

import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.entity.AssetOfficeSpace;
import com.mallmanagesystem.service.IAssetOfficeSpaceService;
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
 * 写字间管理控制器
 *
 * @author system
 * @version 1.0.0
 * @since 2026-04-13
 */
@Slf4j
@RestController
@RequestMapping("/asset/office-space")
@RequiredArgsConstructor
@Validated
public class AssetOfficeSpaceController {

    private final IAssetOfficeSpaceService assetOfficeSpaceService;

    @GetMapping("/page")
    @PreAuthorize("hasAuthority('asset:officeSpace:list')")
    public Result<PageResult<AssetOfficeSpace>> getPage(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "20") Integer size,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String status) {
        try {
            PageResult<AssetOfficeSpace> result = assetOfficeSpaceService.getPage(page, size, keyword, status);
            return Result.success(result);
        } catch (Exception e) {
            log.error("分页查询写字间列表失败", e);
            return Result.error("查询写字间列表失败");
        }
    }

    @GetMapping("/list")
    @PreAuthorize("hasAuthority('asset:officeSpace:list')")
    public Result<List<AssetOfficeSpace>> getAll() {
        try {
            List<AssetOfficeSpace> list = assetOfficeSpaceService.getAll();
            return Result.success(list);
        } catch (Exception e) {
            log.error("获取所有写字间列表失败", e);
            return Result.error("获取写字间列表失败");
        }
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('asset:officeSpace:query')")
    public Result<AssetOfficeSpace> getById(@PathVariable @NotNull Long id) {
        try {
            AssetOfficeSpace officeSpace = assetOfficeSpaceService.getById(id);
            return Result.success(officeSpace);
        } catch (Exception e) {
            log.error("根据ID获取写字间详情失败, id: {}", id, e);
            return Result.error(e.getMessage());
        }
    }

    @PostMapping("/create")
    @PreAuthorize("hasAuthority('asset:officeSpace:create')")
    public Result<Void> create(@Valid @RequestBody AssetOfficeSpace officeSpace) {
        try {
            boolean result = assetOfficeSpaceService.create(officeSpace);
            if (result) {
                return Result.success();
            } else {
                return Result.error("创建写字间失败");
            }
        } catch (Exception e) {
            log.error("创建写字间失败", e);
            return Result.error(e.getMessage());
        }
    }

    @PutMapping("/update")
    @PreAuthorize("hasAuthority('asset:officeSpace:update')")
    public Result<Void> update(@Valid @RequestBody AssetOfficeSpace officeSpace) {
        try {
            boolean result = assetOfficeSpaceService.update(officeSpace);
            if (result) {
                return Result.success();
            } else {
                return Result.error("更新写字间失败");
            }
        } catch (Exception e) {
            log.error("更新写字间失败", e);
            return Result.error(e.getMessage());
        }
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('asset:officeSpace:delete')")
    public Result<Void> delete(@PathVariable @NotNull Long id) {
        try {
            boolean result = assetOfficeSpaceService.delete(id);
            if (result) {
                return Result.success();
            } else {
                return Result.error("删除写字间失败");
            }
        } catch (Exception e) {
            log.error("删除写字间失败, id: {}", id, e);
            return Result.error(e.getMessage());
        }
    }

    @DeleteMapping("/batch")
    @PreAuthorize("hasAuthority('asset:officeSpace:delete')")
    public Result<Void> deleteBatch(@RequestBody List<Long> ids) {
        try {
            boolean result = assetOfficeSpaceService.deleteBatch(ids);
            if (result) {
                return Result.success();
            } else {
                return Result.error("批量删除写字间失败");
            }
        } catch (Exception e) {
            log.error("批量删除写字间失败", e);
            return Result.error("批量删除写字间失败");
        }
    }

    @PutMapping("/{id}/status/{status}")
    @PreAuthorize("hasAuthority('asset:officeSpace:update')")
    public Result<Void> updateStatus(
            @PathVariable @NotNull Long id,
            @PathVariable @NotBlank String status) {
        try {
            boolean result = assetOfficeSpaceService.updateStatus(id, status);
            if (result) {
                return Result.success();
            } else {
                return Result.error("更新写字间状态失败");
            }
        } catch (Exception e) {
            log.error("更新写字间状态失败, id: {}, status: {}", id, status, e);
            return Result.error(e.getMessage());
        }
    }

    @GetMapping("/check-code")
    @PreAuthorize("hasAuthority('asset:officeSpace:list')")
    public Result<Boolean> checkCodeExists(
            @RequestParam @NotBlank String officeCode,
            @RequestParam(required = false) Long excludeId) {
        try {
            boolean exists = assetOfficeSpaceService.checkCodeExists(officeCode, excludeId);
            return Result.success(!exists);
        } catch (Exception e) {
            log.error("检查写字间编码是否存在失败", e);
            return Result.error("检查写字间编码失败");
        }
    }

    @GetMapping("/floor/{floorId}")
    @PreAuthorize("hasAuthority('asset:officeSpace:list')")
    public Result<List<AssetOfficeSpace>> getByFloorId(@PathVariable @NotNull Long floorId) {
        try {
            List<AssetOfficeSpace> list = assetOfficeSpaceService.getByFloorId(floorId);
            return Result.success(list);
        } catch (Exception e) {
            log.error("根据楼层ID获取写字间列表失败, floorId: {}", floorId, e);
            return Result.error(e.getMessage());
        }
    }

    @GetMapping("/building/{buildingId}")
    @PreAuthorize("hasAuthority('asset:officeSpace:list')")
    public Result<List<AssetOfficeSpace>> getByBuildingId(@PathVariable @NotNull Long buildingId) {
        try {
            List<AssetOfficeSpace> list = assetOfficeSpaceService.getByBuildingId(buildingId);
            return Result.success(list);
        } catch (Exception e) {
            log.error("根据建筑物ID获取写字间列表失败, buildingId: {}", buildingId, e);
            return Result.error(e.getMessage());
        }
    }

    @GetMapping("/statistics")
    @PreAuthorize("hasAuthority('asset:officeSpace:list')")
    public Result<Map<String, Object>> getStatistics(
            @RequestParam(required = false) Long floorId,
            @RequestParam(required = false) Long buildingId) {
        try {
            Map<String, Object> statistics = assetOfficeSpaceService.getStatistics(floorId, buildingId);
            return Result.success(statistics);
        } catch (Exception e) {
            log.error("获取写字间统计信息失败", e);
            return Result.error("获取统计信息失败");
        }
    }

    @PutMapping("/{id}/position")
    @PreAuthorize("hasAuthority('asset:officeSpace:update')")
    public Result<Void> updatePosition(
            @PathVariable @NotNull Long id,
            @RequestBody Map<String, String> positionData) {
        try {
            String positionJson = positionData.get("position");
            boolean result = assetOfficeSpaceService.updatePosition(id, positionJson);
            if (result) {
                return Result.success();
            } else {
                return Result.error("更新写字间坐标失败");
            }
        } catch (Exception e) {
            log.error("更新写字间坐标失败, id: {}", id, e);
            return Result.error(e.getMessage());
        }
    }
}
