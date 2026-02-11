package com.mallmanagesystem.controller;

import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.entity.AssetParking;
import com.mallmanagesystem.service.IAssetParkingService;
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
 * 车位管理控制器
 *
 * @author system
 * @version 1.0.0
 * @since 2025-01-21
 */
@Slf4j
@RestController
@RequestMapping("/asset/parking")
@RequiredArgsConstructor
@Validated
public class AssetParkingController {

    private final IAssetParkingService assetParkingService;

    @GetMapping("/page")
    // @PreAuthorize("hasAuthority('asset:parking:list')") // 临时注释，待数据库配置权限后恢复
    public Result<PageResult<AssetParking>> getPage(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "20") Integer size,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String status) {
        try {
            PageResult<AssetParking> result = assetParkingService.getPage(page, size, keyword, status);
            return Result.success(result);
        } catch (Exception e) {
            log.error("分页查询车位列表失败", e);
            return Result.error("查询车位列表失败");
        }
    }

    @GetMapping("/list")
    // @PreAuthorize("hasAuthority('asset:parking:list')")
    public Result<List<AssetParking>> getAll() {
        try {
            List<AssetParking> list = assetParkingService.getAll();
            return Result.success(list);
        } catch (Exception e) {
            log.error("获取所有车位列表失败", e);
            return Result.error("获取车位列表失败");
        }
    }

    @GetMapping("/{id}")
    // @PreAuthorize("hasAuthority('asset:parking:query')")
    public Result<AssetParking> getById(@PathVariable @NotNull Long id) {
        try {
            AssetParking parking = assetParkingService.getById(id);
            return Result.success(parking);
        } catch (Exception e) {
            log.error("根据ID获取车位详情失败, id: {}", id, e);
            return Result.error(e.getMessage());
        }
    }

    @PostMapping("/create")
    // @PreAuthorize("hasAuthority('asset:parking:create')")
    public Result<Void> create(@Valid @RequestBody AssetParking parking) {
        try {
            boolean result = assetParkingService.create(parking);
            if (result) {
                return Result.success();
            } else {
                return Result.error("创建车位失败");
            }
        } catch (Exception e) {
            log.error("创建车位失败", e);
            return Result.error(e.getMessage());
        }
    }

    @PutMapping("/update")
    // @PreAuthorize("hasAuthority('asset:parking:update')")
    public Result<Void> update(@Valid @RequestBody AssetParking parking) {
        try {
            boolean result = assetParkingService.update(parking);
            if (result) {
                return Result.success();
            } else {
                return Result.error("更新车位失败");
            }
        } catch (Exception e) {
            log.error("更新车位失败", e);
            return Result.error(e.getMessage());
        }
    }

    @DeleteMapping("/{id}")
    // @PreAuthorize("hasAuthority('asset:parking:delete')")
    public Result<Void> delete(@PathVariable @NotNull Long id) {
        try {
            boolean result = assetParkingService.delete(id);
            if (result) {
                return Result.success();
            } else {
                return Result.error("删除车位失败");
            }
        } catch (Exception e) {
            log.error("删除车位失败, id: {}", id, e);
            return Result.error(e.getMessage());
        }
    }

    @DeleteMapping("/batch")
    // @PreAuthorize("hasAuthority('asset:parking:delete')")
    public Result<Void> deleteBatch(@RequestBody List<Long> ids) {
        try {
            boolean result = assetParkingService.deleteBatch(ids);
            if (result) {
                return Result.success();
            } else {
                return Result.error("批量删除车位失败");
            }
        } catch (Exception e) {
            log.error("批量删除车位失败", e);
            return Result.error("批量删除车位失败");
        }
    }

    @PutMapping("/{id}/status/{status}")
    // @PreAuthorize("hasAuthority('asset:parking:update')")
    public Result<Void> updateStatus(
            @PathVariable @NotNull Long id,
            @PathVariable @NotBlank String status) {
        try {
            boolean result = assetParkingService.updateStatus(id, status);
            if (result) {
                return Result.success();
            } else {
                return Result.error("更新车位状态失败");
            }
        } catch (Exception e) {
            log.error("更新车位状态失败, id: {}, status: {}", id, status, e);
            return Result.error(e.getMessage());
        }
    }

    @GetMapping("/check-code")
    // @PreAuthorize("hasAuthority('asset:parking:list')")
    public Result<Boolean> checkCodeExists(
            @RequestParam @NotBlank String parkingCode,
            @RequestParam(required = false) Long excludeId) {
        try {
            boolean exists = assetParkingService.checkCodeExists(parkingCode, excludeId);
            return Result.success(!exists);
        } catch (Exception e) {
            log.error("检查车位编码是否存在失败", e);
            return Result.error("检查车位编码失败");
        }
    }

    @GetMapping("/floor/{floorId}")
    // @PreAuthorize("hasAuthority('asset:parking:list')")
    public Result<List<AssetParking>> getByFloorId(@PathVariable @NotNull Long floorId) {
        try {
            List<AssetParking> list = assetParkingService.getByFloorId(floorId);
            return Result.success(list);
        } catch (Exception e) {
            log.error("根据楼层ID获取车位列表失败, floorId: {}", floorId, e);
            return Result.error(e.getMessage());
        }
    }

    @GetMapping("/building/{buildingId}")
    // @PreAuthorize("hasAuthority('asset:parking:list')")
    public Result<List<AssetParking>> getByBuildingId(@PathVariable @NotNull Long buildingId) {
        try {
            List<AssetParking> list = assetParkingService.getByBuildingId(buildingId);
            return Result.success(list);
        } catch (Exception e) {
            log.error("根据建筑物ID获取车位列表失败, buildingId: {}", buildingId, e);
            return Result.error(e.getMessage());
        }
    }

    @GetMapping("/statistics")
    // @PreAuthorize("hasAuthority('asset:parking:list')")
    public Result<Map<String, Object>> getStatistics(
            @RequestParam(required = false) Long floorId,
            @RequestParam(required = false) Long buildingId) {
        try {
            Map<String, Object> statistics = assetParkingService.getStatistics(floorId, buildingId);
            return Result.success(statistics);
        } catch (Exception e) {
            log.error("获取车位统计信息失败", e);
            return Result.error("获取统计信息失败");
        }
    }

    @PutMapping("/{id}/position")
    // @PreAuthorize("hasAuthority('asset:parking:update')")
    public Result<Void> updatePosition(
            @PathVariable @NotNull Long id,
            @RequestBody Map<String, String> positionData) {
        try {
            String positionJson = positionData.get("position");
            boolean result = assetParkingService.updatePosition(id, positionJson);
            if (result) {
                return Result.success();
            } else {
                return Result.error("更新车位坐标失败");
            }
        } catch (Exception e) {
            log.error("更新车位坐标失败, id: {}", id, e);
            return Result.error(e.getMessage());
        }
    }
}
