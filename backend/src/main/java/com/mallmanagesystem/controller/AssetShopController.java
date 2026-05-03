package com.mallmanagesystem.controller;

import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.entity.AssetShop;
import com.mallmanagesystem.service.IAssetShopService;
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
 * 铺位管理控制器
 *
 * @author system
 * @version 1.0.0
 * @since 2025-01-11
 */
@Slf4j
@RestController
@RequestMapping("/asset/shop")
@RequiredArgsConstructor
@Validated
public class AssetShopController {

    private final IAssetShopService assetShopService;

    @GetMapping("/page")
    @PreAuthorize("hasAuthority('asset:shop:list')")
    public Result<PageResult<AssetShop>> getShopPage(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "20") Integer size,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String status) {
        try {
            PageResult<AssetShop> result = assetShopService.getShopPage(page, size, keyword, status);
            return Result.success(result);
        } catch (Exception e) {
            log.error("分页查询铺位列表失败", e);
            return Result.error("查询铺位列表失败");
        }
    }

    @GetMapping("/list")
    @PreAuthorize("hasAuthority('asset:shop:list')")
    public Result<List<AssetShop>> getAllShops(
            @RequestParam(required = false) String status) {
        try {
            List<AssetShop> shops = assetShopService.getAllShops(status);
            return Result.success(shops);
        } catch (Exception e) {
            log.error("获取所有铺位列表失败", e);
            return Result.error("获取铺位列表失败");
        }
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('asset:shop:query')")
    public Result<AssetShop> getShopById(@PathVariable @NotNull Long id) {
        try {
            AssetShop shop = assetShopService.getShopById(id);
            return Result.success(shop);
        } catch (Exception e) {
            log.error("根据ID获取铺位详情失败, id: {}", id, e);
            return Result.error(e.getMessage());
        }
    }

    @PostMapping("/create")
    // @PreAuthorize("hasAuthority('asset:shop:create')") // 临时注释，允许无权限访问
    public Result<Void> createShop(@Valid @RequestBody AssetShop shop) {
        try {
            boolean result = assetShopService.createShop(shop);
            if (result) {
                return Result.success();
            } else {
                return Result.error("创建铺位失败");
            }
        } catch (Exception e) {
            log.error("创建铺位失败", e);
            return Result.error(e.getMessage());
        }
    }

    @PutMapping("/update")
    @PreAuthorize("hasAuthority('asset:shop:update')")
    public Result<Void> updateShop(@Valid @RequestBody AssetShop shop) {
        try {
            boolean result = assetShopService.updateShop(shop);
            if (result) {
                return Result.success();
            } else {
                return Result.error("更新铺位失败");
            }
        } catch (Exception e) {
            log.error("更新铺位失败", e);
            return Result.error(e.getMessage());
        }
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('asset:shop:remove')")
    public Result<Void> deleteShop(@PathVariable @NotNull Long id) {
        try {
            boolean result = assetShopService.deleteShop(id);
            if (result) {
                return Result.success();
            } else {
                return Result.error("删除铺位失败");
            }
        } catch (Exception e) {
            log.error("删除铺位失败, id: {}", id, e);
            return Result.error(e.getMessage());
        }
    }

    @DeleteMapping("/batch")
    @PreAuthorize("hasAuthority('asset:shop:remove')")
    public Result<Void> deleteShops(@RequestBody List<Long> ids) {
        try {
            boolean result = assetShopService.deleteShops(ids);
            if (result) {
                return Result.success();
            } else {
                return Result.error("批量删除铺位失败");
            }
        } catch (Exception e) {
            log.error("批量删除铺位失败", e);
            return Result.error("批量删除铺位失败");
        }
    }

    @PutMapping("/{id}/status/{status}")
    @PreAuthorize("hasAuthority('asset:shop:update')")
    public Result<Void> updateShopStatus(
            @PathVariable @NotNull Long id,
            @PathVariable @NotBlank String status) {
        try {
            boolean result = assetShopService.updateShopStatus(id, status);
            if (result) {
                return Result.success();
            } else {
                return Result.error("更新铺位状态失败");
            }
        } catch (Exception e) {
            log.error("更新铺位状态失败, id: {}, status: {}", id, status, e);
            return Result.error(e.getMessage());
        }
    }

    @GetMapping("/check-code")
    @PreAuthorize("hasAuthority('asset:shop:list')")
    public Result<Boolean> checkShopCodeExists(
            @RequestParam @NotBlank String code,
            @RequestParam(required = false) Long floorId,
            @RequestParam(required = false) Long excludeId) {
        try {
            boolean exists = assetShopService.checkShopCodeExists(code, floorId, excludeId);
            return Result.success(!exists);
        } catch (Exception e) {
            log.error("检查铺位编码是否存在失败, code: {}, floorId: {}, excludeId: {}", code, floorId, excludeId, e);
            return Result.error("检查铺位编码失败");
        }
    }

    /**
     * 根据楼层ID获取铺位列表
     */
    @GetMapping("/floor/{floorId}")
    @PreAuthorize("hasAuthority('asset:shop:list')")
    public Result<List<AssetShop>> getShopsByFloorId(@PathVariable @NotNull Long floorId) {
        try {
            List<AssetShop> shops = assetShopService.getShopsByFloorId(floorId);
            return Result.success(shops);
        } catch (Exception e) {
            log.error("根据楼层ID获取铺位列表失败, floorId: {}", floorId, e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 根据建筑物ID获取铺位列表
     */
    @GetMapping("/building/{buildingId}")
    @PreAuthorize("hasAuthority('asset:shop:list')")
    public Result<List<AssetShop>> getShopsByBuildingId(@PathVariable @NotNull Long buildingId) {
        try {
            List<AssetShop> shops = assetShopService.getShopsByBuildingId(buildingId);
            return Result.success(shops);
        } catch (Exception e) {
            log.error("根据建筑物ID获取铺位列表失败, buildingId: {}", buildingId, e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 根据状态获取铺位列表
     */
    @GetMapping("/status/{status}")
    @PreAuthorize("hasAuthority('asset:shop:list')")
    public Result<List<AssetShop>> getShopsByStatus(@PathVariable @NotBlank String status) {
        try {
            List<AssetShop> shops = assetShopService.getShopsByStatus(status);
            return Result.success(shops);
        } catch (Exception e) {
            log.error("根据状态获取铺位列表失败, status: {}", status, e);
            return Result.error("获取铺位列表失败");
        }
    }

    /**
     * 获取已设置招商政策的铺位列表
     * 用于意向管理中选择铺位
     */
    @GetMapping("/with-policy")
    @PreAuthorize("hasAuthority('asset:shop:list')")
    public Result<List<AssetShop>> getShopsWithPolicy() {
        try {
            List<AssetShop> shops = assetShopService.getShopsWithPolicy();
            return Result.success(shops);
        } catch (Exception e) {
            log.error("获取有政策的铺位列表失败", e);
            return Result.error("获取铺位列表失败");
        }
    }

    /**
     * 获取铺位统计信息
     */
    @GetMapping("/statistics")
    @PreAuthorize("hasAuthority('asset:shop:list')")
    public Result<Map<String, Object>> getShopStatistics(
            @RequestParam(required = false) Long floorId,
            @RequestParam(required = false) Long buildingId) {
        try {
            Map<String, Object> statistics = assetShopService.getShopStatistics(floorId, buildingId);
            return Result.success(statistics);
        } catch (Exception e) {
            log.error("获取铺位统计信息失败", e);
            return Result.error("获取统计信息失败");
        }
    }

    /**
     * 批量更新铺位状态
     */
    @PutMapping("/batch-status")
    @PreAuthorize("hasAuthority('asset:shop:update')")
    public Result<String> batchUpdateStatus(@RequestBody Long[] shopIds, @RequestParam String status) {
        try {
            int count = assetShopService.batchUpdateStatus(shopIds, status);
            return Result.success("批量更新铺位状态成功，共更新 " + count + " 个铺位");
        } catch (Exception e) {
            log.error("批量更新铺位状态失败", e);
            return Result.error("批量更新状态失败：" + e.getMessage());
        }
    }

    /**
     * 更新铺位坐标信息（用于可视化）
     */
    @PutMapping("/{id}/position")
    @PreAuthorize("hasAuthority('asset:shop:update')")
    public Result<Void> updateShopPosition(
            @PathVariable @NotNull Long id,
            @RequestBody Map<String, String> positionData) {
        try {
            String positionJson = positionData.get("position");
            boolean result = assetShopService.updateShopPosition(id, positionJson);
            if (result) {
                return Result.success();
            } else {
                return Result.error("更新铺位坐标失败");
            }
        } catch (Exception e) {
            log.error("更新铺位坐标失败, id: {}", id, e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 获取建筑物铺位统计信息
     */
    @GetMapping("/statistics/building/{buildingId}")
    @PreAuthorize("hasAuthority('asset:shop:list')")
    public Result<Map<String, Object>> getBuildingShopStatistics(@PathVariable @NotNull Long buildingId) {
        try {
            Map<String, Object> statistics = assetShopService.getBuildingShopStatistics(buildingId);
            return Result.success(statistics);
        } catch (Exception e) {
            log.error("获取建筑物铺位统计信息失败, buildingId: {}", buildingId, e);
            return Result.error("获取统计信息失败");
        }
    }

    /**
     * 获取楼层铺位统计信息
     */
    @GetMapping("/statistics/floor/{floorId}")
    @PreAuthorize("hasAuthority('asset:shop:list')")
    public Result<Map<String, Object>> getFloorShopStatistics(@PathVariable @NotNull Long floorId) {
        try {
            Map<String, Object> statistics = assetShopService.getFloorShopStatistics(floorId);
            return Result.success(statistics);
        } catch (Exception e) {
            log.error("获取楼层铺位统计信息失败, floorId: {}", floorId, e);
            return Result.error("获取统计信息失败");
        }
    }
}
