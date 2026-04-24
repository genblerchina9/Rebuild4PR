package com.mallmanagesystem.ai.function.impl;

import com.mallmanagesystem.ai.dto.AiFunctionResult;
import com.mallmanagesystem.ai.function.AiFunction;
import com.mallmanagesystem.entity.AssetBuilding;
import com.mallmanagesystem.entity.AssetFloor;
import com.mallmanagesystem.entity.AssetShop;
import com.mallmanagesystem.service.IAssetBuildingService;
import com.mallmanagesystem.service.IAssetFloorService;
import com.mallmanagesystem.service.IAssetShopService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Slf4j
@Component
@RequiredArgsConstructor
public class GetShopListFunction implements AiFunction {

    private final IAssetShopService assetShopService;
    private final IAssetFloorService assetFloorService;
    private final IAssetBuildingService assetBuildingService;

    @Override
    public String getName() {
        return "get_shop_list";
    }

    @Override
    public String getDescription() {
        return "查询铺位列表，可按状态筛选空铺(vacant)、已租铺位(rented)或全部(all)";
    }

    @Override
    public String getParameterSchema() {
        return "{\"type\":\"object\",\"properties\":{"
                + "\"status\":{\"type\":\"string\",\"description\":\"铺位状态筛选: vacant(空铺)、rented(已租)、all(全部)，默认 all\",\"enum\":[\"vacant\",\"rented\",\"all\"]}"
                + "},\"required\":[]}";
    }

    @Override
    public String getRequiredPermission() {
        return "asset:shop:list";
    }

    @Override
    public AiFunctionResult execute(Map<String, Object> params, Long userId) {
        try {
            String status = "all";
            if (params != null && params.get("status") != null) {
                status = (String) params.get("status");
            }

            List<AssetShop> shops;
            if ("vacant".equalsIgnoreCase(status)) {
                shops = assetShopService.getShopsByStatus("AVAILABLE");
            } else if ("rented".equalsIgnoreCase(status)) {
                shops = assetShopService.getShopsByStatus("RENTED");
            } else {
                shops = assetShopService.getAllShops();
            }

            // 批量查询楼层和楼宇名称
            Set<Long> floorIds = shops.stream()
                    .map(AssetShop::getFloorId)
                    .filter(id -> id != null)
                    .collect(Collectors.toSet());

            Map<Long, String> floorNameMap = new HashMap<>();
            Map<Long, Long> floorBuildingMap = new HashMap<>();
            if (!floorIds.isEmpty()) {
                List<AssetFloor> floors = assetFloorService.listByIds(floorIds);
                for (AssetFloor f : floors) {
                    floorNameMap.put(f.getId(), f.getFloorName());
                    if (f.getBuildingId() != null) {
                        floorBuildingMap.put(f.getId(), f.getBuildingId());
                    }
                }
            }

            Set<Long> buildingIds = floorBuildingMap.values().stream().collect(Collectors.toSet());
            Map<Long, String> buildingNameMap = new HashMap<>();
            if (!buildingIds.isEmpty()) {
                List<AssetBuilding> buildings = assetBuildingService.listByIds(buildingIds);
                for (AssetBuilding b : buildings) {
                    buildingNameMap.put(b.getId(), b.getBuildingName());
                }
            }

            List<Map<String, Object>> shopList = new ArrayList<>();
            for (AssetShop shop : shops) {
                Map<String, Object> item = new HashMap<>();
                item.put("shopCode", shop.getShopCode());
                item.put("shopName", shop.getShopName());
                String floorName = shop.getFloorId() != null ? floorNameMap.get(shop.getFloorId()) : null;
                item.put("floorName", floorName != null ? floorName : "");
                Long buildingId = shop.getFloorId() != null ? floorBuildingMap.get(shop.getFloorId()) : null;
                String buildingName = buildingId != null ? buildingNameMap.get(buildingId) : null;
                item.put("buildingName", buildingName != null ? buildingName : "");
                item.put("area", shop.getArea() != null ? shop.getArea().doubleValue() : null);
                item.put("rentableArea", shop.getRentableArea() != null ? shop.getRentableArea().doubleValue() : null);
                item.put("shopType", shop.getShopType());
                item.put("plannedBusiness", shop.getPlannedBusiness());
                item.put("status", mapStatusForDisplay(shop.getStatus()));
                item.put("position", shop.getPosition());
                shopList.add(item);
            }

            Map<String, Object> data = new HashMap<>();
            data.put("total", shopList.size());
            data.put("shops", shopList);

            return AiFunctionResult.success(data);
        } catch (Exception e) {
            log.error("查询铺位列表失败", e);
            return AiFunctionResult.error("查询铺位列表失败: " + e.getMessage());
        }
    }

    private String mapStatusForDisplay(String internalStatus) {
        if (internalStatus == null) {
            return "unknown";
        }
        switch (internalStatus) {
            case "AVAILABLE":
                return "vacant";
            case "RENTED":
                return "rented";
            case "MAINTENANCE":
                return "maintenance";
            case "RESERVED":
                return "reserved";
            default:
                return internalStatus.toLowerCase();
        }
    }
}
