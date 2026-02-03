package com.mallmanagesystem.controller;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mallmanagesystem.common.BusinessException;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.dto.AssetPositionUpdateDTO;
import com.mallmanagesystem.dto.AssetVisualDTO;
import com.mallmanagesystem.entity.*;
import com.mallmanagesystem.service.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.util.StringUtils;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import javax.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.util.*;

/**
 * 统一资产可视化控制器
 * 提供楼层内所有资产类型的可视化数据接口
 *
 * @author system
 * @version 1.0.0
 * @since 2025-01-21
 */
@Slf4j
@RestController
@RequestMapping("/asset/visualization")
@RequiredArgsConstructor
@Validated
public class AssetVisualizationController {

    private final IAssetShopService assetShopService;
    private final IAssetAdvertisingService assetAdvertisingService;
    private final IAssetSharedSpaceService assetSharedSpaceService;
    private final IAssetWarehouseService assetWarehouseService;
    private final ObjectMapper objectMapper;

    // 资产类型颜色配置
    private static final Map<String, String> ASSET_TYPE_COLORS = new HashMap<>();
    static {
        ASSET_TYPE_COLORS.put("SHOP", "#409EFF");           // 蓝色
        ASSET_TYPE_COLORS.put("ADVERTISING", "#E91E63");    // 粉色
        ASSET_TYPE_COLORS.put("SHARED_SPACE", "#9C27B0");   // 紫色
        ASSET_TYPE_COLORS.put("WAREHOUSE", "#795548");      // 棕色
    }

    // 状态颜色配置
    private static final Map<String, String> STATUS_COLORS = new HashMap<>();
    static {
        STATUS_COLORS.put("AVAILABLE", "#10B981");    // 绿色
        STATUS_COLORS.put("RENTED", "#3B82F6");       // 蓝色
        STATUS_COLORS.put("MAINTENANCE", "#F59E0B");  // 橙色
        STATUS_COLORS.put("RESERVED", "#8B5CF6");     // 紫色
    }

    /**
     * 获取楼层内所有资产的可视化数据
     *
     * @param floorId    楼层ID
     * @param assetTypes 资产类型列表（可选，逗号分隔：SHOP,ADVERTISING,SHARED_SPACE,WAREHOUSE）
     * @return 资产可视化数据列表
     */
    @GetMapping("/floor/{floorId}")
    // @PreAuthorize("hasAuthority('asset:visualization:list')") // 临时注释，允许无权限访问
    public Result<List<AssetVisualDTO>> getFloorAssets(
            @PathVariable @NotNull Long floorId,
            @RequestParam(required = false) String assetTypes) {
        try {
            List<AssetVisualDTO> result = new ArrayList<>();

            // 解析资产类型筛选
            Set<String> typeFilter = parseAssetTypes(assetTypes);

            // 获取铺位数据
            if (typeFilter.isEmpty() || typeFilter.contains("SHOP")) {
                try {
                    List<AssetShop> shops = assetShopService.getShopsByFloorId(floorId);
                    for (AssetShop shop : shops) {
                        result.add(convertShopToVisualDTO(shop));
                    }
                } catch (Exception e) {
                    log.warn("获取铺位数据失败: {}", e.getMessage());
                }
            }

            // 获取广告位数据 - 临时注释
            /*
            if (typeFilter.isEmpty() || typeFilter.contains("ADVERTISING")) {
                try {
                    List<AssetAdvertising> advertisings = assetAdvertisingService.getByFloorId(floorId);
                    for (AssetAdvertising advertising : advertisings) {
                        result.add(convertAdvertisingToVisualDTO(advertising));
                    }
                } catch (Exception e) {
                    log.warn("获取广告位数据失败: {}", e.getMessage());
                }
            }
            */

            // 获取共享空间数据 - 临时注释
            /*
            if (typeFilter.isEmpty() || typeFilter.contains("SHARED_SPACE")) {
                try {
                    List<AssetSharedSpace> sharedSpaces = assetSharedSpaceService.getByFloorId(floorId);
                    for (AssetSharedSpace sharedSpace : sharedSpaces) {
                        result.add(convertSharedSpaceToVisualDTO(sharedSpace));
                    }
                } catch (Exception e) {
                    log.warn("获取共享空间数据失败: {}", e.getMessage());
                }
            }
            */

            // 获取仓库数据 - 临时注释
            /*
            if (typeFilter.isEmpty() || typeFilter.contains("WAREHOUSE")) {
                try {
                    List<AssetWarehouse> warehouses = assetWarehouseService.getByFloorId(floorId);
                    for (AssetWarehouse warehouse : warehouses) {
                        result.add(convertWarehouseToVisualDTO(warehouse));
                    }
                } catch (Exception e) {
                    log.warn("获取仓库数据失败: {}", e.getMessage());
                }
            }
            */

            return Result.success(result);
        } catch (Exception e) {
            log.error("获取楼层资产可视化数据失败, floorId: {}, 错误: {}", floorId, e.getMessage(), e);
            e.printStackTrace(); // 临时打印完整堆栈
            return Result.error("获取资产数据失败: " + e.getMessage());
        }
    }

    /**
     * 批量更新资产位置
     *
     * @param updateDTO 位置更新数据
     * @return 更新结果
     */
    @PutMapping("/positions")
    // @PreAuthorize("hasAuthority('asset:visualization:update')") // 临时注释，允许无权限访问
    public Result<Map<String, Object>> batchUpdatePositions(@RequestBody AssetPositionUpdateDTO updateDTO) {
        try {
            if (updateDTO == null || updateDTO.getPositions() == null || updateDTO.getPositions().isEmpty()) {
                throw BusinessException.badRequest("位置更新数据不能为空");
            }

            int successCount = 0;
            int failCount = 0;
            List<String> errors = new ArrayList<>();

            for (AssetPositionUpdateDTO.PositionItem item : updateDTO.getPositions()) {
                try {
                    Long id = item.getIdAsLong();
                    if (id == null) {
                        failCount++;
                        errors.add(String.format("资产[%s:%s]ID无效", item.getAssetType(), item.getId()));
                        continue;
                    }
                    String positionJson = objectMapper.writeValueAsString(item.getPosition());
                    boolean success = updateAssetPosition(id, item.getAssetType(), positionJson);
                    if (success) {
                        successCount++;
                    } else {
                        failCount++;
                        errors.add(String.format("资产[%s:%s]更新失败", item.getAssetType(), item.getId()));
                    }
                } catch (Exception e) {
                    failCount++;
                    errors.add(String.format("资产[%s:%s]更新异常: %s", item.getAssetType(), item.getId(), e.getMessage()));
                }
            }

            Map<String, Object> result = new HashMap<>();
            result.put("successCount", successCount);
            result.put("failCount", failCount);
            result.put("errors", errors);

            return Result.success(result);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("批量更新资产位置失败", e);
            return Result.error("批量更新位置失败");
        }
    }

    /**
     * 获取资产类型配置
     */
    @GetMapping("/asset-types")
    public Result<List<Map<String, Object>>> getAssetTypes() {
        List<Map<String, Object>> types = new ArrayList<>();

        Map<String, Object> shop = new HashMap<>();
        shop.put("type", "SHOP");
        shop.put("label", "铺位");
        shop.put("color", ASSET_TYPE_COLORS.get("SHOP"));
        shop.put("shape", "rect");
        types.add(shop);

        Map<String, Object> advertising = new HashMap<>();
        advertising.put("type", "ADVERTISING");
        advertising.put("label", "广告位");
        advertising.put("color", ASSET_TYPE_COLORS.get("ADVERTISING"));
        advertising.put("shape", "rect");
        types.add(advertising);

        Map<String, Object> sharedSpace = new HashMap<>();
        sharedSpace.put("type", "SHARED_SPACE");
        sharedSpace.put("label", "共享空间");
        sharedSpace.put("color", ASSET_TYPE_COLORS.get("SHARED_SPACE"));
        sharedSpace.put("shape", "polygon");
        types.add(sharedSpace);

        Map<String, Object> warehouse = new HashMap<>();
        warehouse.put("type", "WAREHOUSE");
        warehouse.put("label", "仓库");
        warehouse.put("color", ASSET_TYPE_COLORS.get("WAREHOUSE"));
        warehouse.put("shape", "rect");
        types.add(warehouse);

        return Result.success(types);
    }

    /**
     * 获取状态颜色配置
     */
    @GetMapping("/status-colors")
    public Result<Map<String, Object>> getStatusColors() {
        Map<String, Object> colors = new HashMap<>();

        Map<String, String> available = new HashMap<>();
        available.put("color", STATUS_COLORS.get("AVAILABLE"));
        available.put("label", "可租");
        colors.put("AVAILABLE", available);

        Map<String, String> rented = new HashMap<>();
        rented.put("color", STATUS_COLORS.get("RENTED"));
        rented.put("label", "已租");
        colors.put("RENTED", rented);

        Map<String, String> maintenance = new HashMap<>();
        maintenance.put("color", STATUS_COLORS.get("MAINTENANCE"));
        maintenance.put("label", "维修中");
        colors.put("MAINTENANCE", maintenance);

        Map<String, String> reserved = new HashMap<>();
        reserved.put("color", STATUS_COLORS.get("RESERVED"));
        reserved.put("label", "预留");
        colors.put("RESERVED", reserved);

        return Result.success(colors);
    }

    // ==================== 私有方法 ====================

    private Set<String> parseAssetTypes(String assetTypes) {
        Set<String> types = new HashSet<>();
        if (StringUtils.hasText(assetTypes)) {
            String[] parts = assetTypes.split(",");
            for (String part : parts) {
                String trimmed = part.trim().toUpperCase();
                if (!trimmed.isEmpty()) {
                    types.add(trimmed);
                }
            }
        }
        return types;
    }

    private boolean updateAssetPosition(Long id, String assetType, String positionJson) {
        switch (assetType) {
            case "SHOP":
                return assetShopService.updateShopPosition(id, positionJson);
            case "ADVERTISING":
                return assetAdvertisingService.updatePosition(id, positionJson);
            case "SHARED_SPACE":
                return assetSharedSpaceService.updatePosition(id, positionJson);
            case "WAREHOUSE":
                return assetWarehouseService.updatePosition(id, positionJson);
            default:
                return false;
        }
    }

    private AssetVisualDTO convertShopToVisualDTO(AssetShop shop) {
        AssetVisualDTO dto = new AssetVisualDTO();
        dto.setId(shop.getId());
        dto.setAssetType("SHOP");
        dto.setCode(shop.getShopCode());
        dto.setName(shop.getShopName());
        dto.setStatus(shop.getStatus());
        dto.setBuildingId(shop.getBuildingId());
        dto.setFloorId(shop.getFloorId());
        dto.setArea(shop.getArea());
        dto.setPosition(parsePosition(shop.getPosition()));
        dto.setDisplayColor(getDisplayColor("SHOP", shop.getStatus()));
        dto.setShape("rect");

        Map<String, Object> extraData = new HashMap<>();
        extraData.put("shopType", shop.getShopType());
        extraData.put("rentableArea", shop.getRentableArea());
        extraData.put("standardRent", shop.getStandardRent());
        extraData.put("minRent", shop.getMinRent());
        extraData.put("managementFee", shop.getManagementFee());
        dto.setExtraData(extraData);

        return dto;
    }

    private AssetVisualDTO convertAdvertisingToVisualDTO(AssetAdvertising advertising) {
        AssetVisualDTO dto = new AssetVisualDTO();
        dto.setId(advertising.getId());
        dto.setAssetType("ADVERTISING");
        dto.setCode(advertising.getAdvertisingCode());
        dto.setName(advertising.getAdvertisingName());
        dto.setStatus(advertising.getStatus());
        dto.setBuildingId(advertising.getBuildingId());
        dto.setFloorId(advertising.getFloorId());
        dto.setArea(advertising.getArea());
        dto.setPosition(parsePosition(advertising.getPosition()));
        dto.setDisplayColor(getDisplayColor("ADVERTISING", advertising.getStatus()));
        dto.setShape("rect");

        Map<String, Object> extraData = new HashMap<>();
        extraData.put("advertisingType", advertising.getAdvertisingType());
        extraData.put("displayType", advertising.getDisplayType());
        extraData.put("width", advertising.getWidth());
        extraData.put("height", advertising.getHeight());
        extraData.put("monthlyFee", advertising.getMonthlyFee());
        dto.setExtraData(extraData);

        return dto;
    }

    private AssetVisualDTO convertSharedSpaceToVisualDTO(AssetSharedSpace sharedSpace) {
        AssetVisualDTO dto = new AssetVisualDTO();
        dto.setId(sharedSpace.getId());
        dto.setAssetType("SHARED_SPACE");
        dto.setCode(sharedSpace.getSpaceCode());
        dto.setName(sharedSpace.getSpaceName());
        dto.setStatus(sharedSpace.getStatus());
        dto.setBuildingId(sharedSpace.getBuildingId());
        dto.setFloorId(sharedSpace.getFloorId());
        dto.setArea(sharedSpace.getArea());
        dto.setPosition(parsePosition(sharedSpace.getPosition()));
        dto.setDisplayColor(getDisplayColor("SHARED_SPACE", sharedSpace.getStatus()));
        dto.setShape("polygon");

        Map<String, Object> extraData = new HashMap<>();
        extraData.put("spaceType", sharedSpace.getSpaceType());
        extraData.put("capacity", sharedSpace.getCapacity());
        extraData.put("availableTime", sharedSpace.getAvailableTime());
        extraData.put("usageRestrictions", sharedSpace.getUsageRestrictions());
        extraData.put("dailyFee", sharedSpace.getDailyFee());
        dto.setExtraData(extraData);

        return dto;
    }

    private AssetVisualDTO convertWarehouseToVisualDTO(AssetWarehouse warehouse) {
        AssetVisualDTO dto = new AssetVisualDTO();
        dto.setId(warehouse.getId());
        dto.setAssetType("WAREHOUSE");
        dto.setCode(warehouse.getWarehouseCode());
        dto.setName(warehouse.getWarehouseName());
        dto.setStatus(warehouse.getStatus());
        dto.setBuildingId(warehouse.getBuildingId());
        dto.setFloorId(warehouse.getFloorId());
        dto.setArea(warehouse.getTotalArea());
        dto.setPosition(parsePosition(warehouse.getPosition()));
        dto.setDisplayColor(getDisplayColor("WAREHOUSE", warehouse.getStatus()));
        dto.setShape("rect");

        Map<String, Object> extraData = new HashMap<>();
        extraData.put("storageType", warehouse.getStorageType());
        extraData.put("rentableArea", warehouse.getRentableArea());
        extraData.put("height", warehouse.getHeight());
        extraData.put("loadCapacity", warehouse.getLoadCapacity());
        extraData.put("hasVentilation", warehouse.getHasVentilation());
        extraData.put("hasFireProtection", warehouse.getHasFireProtection());
        extraData.put("monthlyFeePerSqm", warehouse.getMonthlyFeePerSqm());
        dto.setExtraData(extraData);

        return dto;
    }

    private AssetVisualDTO.Position parsePosition(String positionJson) {
        if (!StringUtils.hasText(positionJson)) {
            return null;
        }
        try {
            return objectMapper.readValue(positionJson, AssetVisualDTO.Position.class);
        } catch (JsonProcessingException e) {
            log.warn("解析位置JSON失败: {}", positionJson);
            return null;
        }
    }

    private String getDisplayColor(String assetType, String status) {
        // 优先使用状态颜色，如果需要按资产类型区分可以调整逻辑
        String statusColor = STATUS_COLORS.get(status);
        if (statusColor != null) {
            return statusColor;
        }
        // 默认使用资产类型颜色
        String typeColor = ASSET_TYPE_COLORS.get(assetType);
        return typeColor != null ? typeColor : "#9CA3AF";
    }
}
