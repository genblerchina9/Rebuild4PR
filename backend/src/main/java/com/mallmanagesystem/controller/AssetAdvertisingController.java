package com.mallmanagesystem.controller;

import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.entity.AssetAdvertising;
import com.mallmanagesystem.service.IAssetAdvertisingService;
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
 * 广告位管理控制器
 *
 * @author system
 * @version 1.0.0
 * @since 2025-01-21
 */
@Slf4j
@RestController
@RequestMapping("/asset/advertising")
@RequiredArgsConstructor
@Validated
public class AssetAdvertisingController {

    private final IAssetAdvertisingService assetAdvertisingService;

    @GetMapping("/page")
    @PreAuthorize("hasAuthority('asset:advertising:list')")
    public Result<PageResult<AssetAdvertising>> getPage(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "20") Integer size,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String status) {
        try {
            PageResult<AssetAdvertising> result = assetAdvertisingService.getPage(page, size, keyword, status);
            return Result.success(result);
        } catch (Exception e) {
            log.error("分页查询广告位列表失败", e);
            return Result.error("查询广告位列表失败");
        }
    }

    @GetMapping("/list")
    @PreAuthorize("hasAuthority('asset:advertising:list')")
    public Result<List<AssetAdvertising>> getAll() {
        try {
            List<AssetAdvertising> list = assetAdvertisingService.getAll();
            return Result.success(list);
        } catch (Exception e) {
            log.error("获取所有广告位列表失败", e);
            return Result.error("获取广告位列表失败");
        }
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('asset:advertising:query')")
    public Result<AssetAdvertising> getById(@PathVariable @NotNull Long id) {
        try {
            AssetAdvertising advertising = assetAdvertisingService.getById(id);
            return Result.success(advertising);
        } catch (Exception e) {
            log.error("根据ID获取广告位详情失败, id: {}", id, e);
            return Result.error(e.getMessage());
        }
    }

    @PostMapping("/create")
    @PreAuthorize("hasAuthority('asset:advertising:create')")
    public Result<Void> create(@Valid @RequestBody AssetAdvertising advertising) {
        try {
            boolean result = assetAdvertisingService.create(advertising);
            if (result) {
                return Result.success();
            } else {
                return Result.error("创建广告位失败");
            }
        } catch (Exception e) {
            log.error("创建广告位失败", e);
            return Result.error(e.getMessage());
        }
    }

    @PutMapping("/update")
    @PreAuthorize("hasAuthority('asset:advertising:update')")
    public Result<Void> update(@Valid @RequestBody AssetAdvertising advertising) {
        try {
            boolean result = assetAdvertisingService.update(advertising);
            if (result) {
                return Result.success();
            } else {
                return Result.error("更新广告位失败");
            }
        } catch (Exception e) {
            log.error("更新广告位失败", e);
            return Result.error(e.getMessage());
        }
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('asset:advertising:delete')")
    public Result<Void> delete(@PathVariable @NotNull Long id) {
        try {
            boolean result = assetAdvertisingService.delete(id);
            if (result) {
                return Result.success();
            } else {
                return Result.error("删除广告位失败");
            }
        } catch (Exception e) {
            log.error("删除广告位失败, id: {}", id, e);
            return Result.error(e.getMessage());
        }
    }

    @DeleteMapping("/batch")
    @PreAuthorize("hasAuthority('asset:advertising:delete')")
    public Result<Void> deleteBatch(@RequestBody List<Long> ids) {
        try {
            boolean result = assetAdvertisingService.deleteBatch(ids);
            if (result) {
                return Result.success();
            } else {
                return Result.error("批量删除广告位失败");
            }
        } catch (Exception e) {
            log.error("批量删除广告位失败", e);
            return Result.error("批量删除广告位失败");
        }
    }

    @PutMapping("/{id}/status/{status}")
    @PreAuthorize("hasAuthority('asset:advertising:update')")
    public Result<Void> updateStatus(
            @PathVariable @NotNull Long id,
            @PathVariable @NotBlank String status) {
        try {
            boolean result = assetAdvertisingService.updateStatus(id, status);
            if (result) {
                return Result.success();
            } else {
                return Result.error("更新广告位状态失败");
            }
        } catch (Exception e) {
            log.error("更新广告位状态失败, id: {}, status: {}", id, status, e);
            return Result.error(e.getMessage());
        }
    }

    @GetMapping("/check-code")
    @PreAuthorize("hasAuthority('asset:advertising:list')")
    public Result<Boolean> checkCodeExists(
            @RequestParam @NotBlank String advertisingCode,
            @RequestParam(required = false) Long excludeId) {
        try {
            boolean exists = assetAdvertisingService.checkCodeExists(advertisingCode, excludeId);
            return Result.success(!exists);
        } catch (Exception e) {
            log.error("检查广告位编码是否存在失败", e);
            return Result.error("检查广告位编码失败");
        }
    }

    @GetMapping("/floor/{floorId}")
    @PreAuthorize("hasAuthority('asset:advertising:list')")
    public Result<List<AssetAdvertising>> getByFloorId(@PathVariable @NotNull Long floorId) {
        try {
            List<AssetAdvertising> list = assetAdvertisingService.getByFloorId(floorId);
            return Result.success(list);
        } catch (Exception e) {
            log.error("根据楼层ID获取广告位列表失败, floorId: {}", floorId, e);
            return Result.error(e.getMessage());
        }
    }

    @GetMapping("/building/{buildingId}")
    @PreAuthorize("hasAuthority('asset:advertising:list')")
    public Result<List<AssetAdvertising>> getByBuildingId(@PathVariable @NotNull Long buildingId) {
        try {
            List<AssetAdvertising> list = assetAdvertisingService.getByBuildingId(buildingId);
            return Result.success(list);
        } catch (Exception e) {
            log.error("根据建筑物ID获取广告位列表失败, buildingId: {}", buildingId, e);
            return Result.error(e.getMessage());
        }
    }

    @GetMapping("/statistics")
    @PreAuthorize("hasAuthority('asset:advertising:list')")
    public Result<Map<String, Object>> getStatistics(
            @RequestParam(required = false) Long floorId,
            @RequestParam(required = false) Long buildingId) {
        try {
            Map<String, Object> statistics = assetAdvertisingService.getStatistics(floorId, buildingId);
            return Result.success(statistics);
        } catch (Exception e) {
            log.error("获取广告位统计信息失败", e);
            return Result.error("获取统计信息失败");
        }
    }

    @PutMapping("/{id}/position")
    @PreAuthorize("hasAuthority('asset:advertising:update')")
    public Result<Void> updatePosition(
            @PathVariable @NotNull Long id,
            @RequestBody Map<String, String> positionData) {
        try {
            String positionJson = positionData.get("position");
            boolean result = assetAdvertisingService.updatePosition(id, positionJson);
            if (result) {
                return Result.success();
            } else {
                return Result.error("更新广告位坐标失败");
            }
        } catch (Exception e) {
            log.error("更新广告位坐标失败, id: {}", id, e);
            return Result.error(e.getMessage());
        }
    }
}
