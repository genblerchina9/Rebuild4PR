package com.mallmanagesystem.controller;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mallmanagesystem.common.BusinessException;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.dto.AssetPositionUpdateDTO;
import com.mallmanagesystem.dto.AssetVisualDTO;
import com.mallmanagesystem.dto.BatchAssetCreateDTO;
import com.mallmanagesystem.entity.*;
import com.mallmanagesystem.mapper.SysDeptMapper;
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
import java.util.stream.Collectors;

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
    private final IAssetParkingService assetParkingService;
    private final IAssetOfficeSpaceService assetOfficeSpaceService;
    private final IMerchantPlacementService merchantPlacementService;
    private final IMerchantBrandService merchantBrandService;
    private final IBaseBusinessTypeService baseBusinessTypeService;
    private final ICodeRuleService codeRuleService;
    private final IAssetFloorService assetFloorService;
    private final SysDeptMapper sysDeptMapper;
    private final ObjectMapper objectMapper;

    // 资产类型颜色配置
    private static final Map<String, String> ASSET_TYPE_COLORS = new HashMap<>();
    static {
        ASSET_TYPE_COLORS.put("SHOP", "#409EFF");           // 蓝色
        ASSET_TYPE_COLORS.put("ADVERTISING", "#E91E63");    // 粉色
        ASSET_TYPE_COLORS.put("SHARED_SPACE", "#9C27B0");   // 紫色
        ASSET_TYPE_COLORS.put("WAREHOUSE", "#795548");      // 棕色
        ASSET_TYPE_COLORS.put("PARKING", "#607D8B");        // 灰蓝色
        ASSET_TYPE_COLORS.put("OFFICE_SPACE", "#00897B");   // 青绿色
    }

    // 状态颜色配置
    private static final Map<String, String> STATUS_COLORS = new HashMap<>();
    static {
        STATUS_COLORS.put("AVAILABLE", "#10B981");    // 绿色
        STATUS_COLORS.put("RENTED", "#3B82F6");       // 蓝色
        STATUS_COLORS.put("MAINTENANCE", "#F59E0B");  // 橙色
        STATUS_COLORS.put("RESERVED", "#8B5CF6");     // 紫色
    }

    // 落位状态颜色（用于品牌落位画布视图）
    private static final String PLACEMENT_PLACED_COLOR = "#67C23A";    // 已落位 绿色
    private static final String PLACEMENT_UNPLACED_COLOR = "#C0C4CC";  // 未落位 灰色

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
            @RequestParam(required = false) String assetTypes,
            @RequestParam(required = false, defaultValue = "false") Boolean enrichPlacement) {
        try {
            List<AssetVisualDTO> result = new ArrayList<>();

            // 解析资产类型筛选
            Set<String> typeFilter = parseAssetTypes(assetTypes);

            // 获取铺位数据
            if (typeFilter.isEmpty() || typeFilter.contains("SHOP")) {
                try {
                    List<AssetShop> shops = assetShopService.getShopsByFloorId(floorId);

                    // 落位数据关联（品牌落位画布视图使用）
                    Map<Long, MerchantPlacement> placementMap = Collections.emptyMap();
                    Map<Long, MerchantBrand> brandMap = Collections.emptyMap();
                    Map<Long, BaseBusinessType> businessTypeMap = Collections.emptyMap();
                    if (Boolean.TRUE.equals(enrichPlacement) && !shops.isEmpty()) {
                        List<Long> shopIds = shops.stream().map(AssetShop::getId).collect(Collectors.toList());
                        placementMap = loadPlacementMap(shopIds);
                        // 批量加载品牌和业态
                        Set<Long> brandIds = placementMap.values().stream()
                                .map(MerchantPlacement::getBrandId).filter(Objects::nonNull).collect(Collectors.toSet());
                        Set<Long> btIds = new HashSet<>();
                        placementMap.values().forEach(p -> {
                            if (p.getBusinessTypeId() != null) btIds.add(p.getBusinessTypeId());
                        });
                        shops.forEach(s -> {
                            if (s.getBusinessTypeId() != null) btIds.add(s.getBusinessTypeId());
                        });
                        if (!brandIds.isEmpty()) {
                            brandMap = merchantBrandService.listByIds(brandIds).stream()
                                    .collect(Collectors.toMap(MerchantBrand::getId, b -> b, (a, b) -> a));
                        }
                        if (!btIds.isEmpty()) {
                            businessTypeMap = baseBusinessTypeService.listByIds(btIds).stream()
                                    .collect(Collectors.toMap(BaseBusinessType::getId, bt -> bt, (a, b) -> a));
                        }
                    }

                    for (AssetShop shop : shops) {
                        AssetVisualDTO dto = convertShopToVisualDTO(shop);
                        // 丰富落位信息
                        if (Boolean.TRUE.equals(enrichPlacement)) {
                            enrichShopWithPlacement(dto, shop, placementMap, brandMap, businessTypeMap);
                        }
                        result.add(dto);
                    }
                } catch (Exception e) {
                    log.warn("获取铺位数据失败: {}", e.getMessage());
                }
            }

            // 获取广告位数据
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

            // 获取共享空间数据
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

            // 获取仓库数据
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

            // 获取车位数据
            if (typeFilter.isEmpty() || typeFilter.contains("PARKING")) {
                try {
                    List<AssetParking> parkings = assetParkingService.getByFloorId(floorId);
                    for (AssetParking parking : parkings) {
                        result.add(convertParkingToVisualDTO(parking));
                    }
                } catch (Exception e) {
                    log.warn("获取车位数据失败: {}", e.getMessage());
                }
            }

            // 获取写字间数据
            if (typeFilter.isEmpty() || typeFilter.contains("OFFICE_SPACE")) {
                try {
                    List<AssetOfficeSpace> officeSpaces = assetOfficeSpaceService.getByFloorId(floorId);
                    for (AssetOfficeSpace officeSpace : officeSpaces) {
                        result.add(convertOfficeSpaceToVisualDTO(officeSpace));
                    }
                } catch (Exception e) {
                    log.warn("获取写字间数据失败: {}", e.getMessage());
                }
            }

            return Result.success(result);
        } catch (Exception e) {
            log.error("获取楼层资产可视化数据失败, floorId: {}, 错误: {}", floorId, e.getMessage(), e);
            log.error("异常堆栈", e); // 临时打印完整堆栈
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

        Map<String, Object> parking = new HashMap<>();
        parking.put("type", "PARKING");
        parking.put("label", "车位");
        parking.put("color", ASSET_TYPE_COLORS.get("PARKING"));
        parking.put("shape", "rect");
        types.add(parking);

        Map<String, Object> officeSpace = new HashMap<>();
        officeSpace.put("type", "OFFICE_SPACE");
        officeSpace.put("label", "写字间");
        officeSpace.put("color", ASSET_TYPE_COLORS.get("OFFICE_SPACE"));
        officeSpace.put("shape", "rect");
        types.add(officeSpace);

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

    /**
     * 批量创建资产
     *
     * @param createDTO 批量创建数据
     * @return 创建结果（successCount, failCount, errors, createdIds）
     */
    @PostMapping("/batch-create")
    // @PreAuthorize("hasAuthority('asset:visualization:create')") // 临时注释，允许无权限访问
    public Result<Map<String, Object>> batchCreateAssets(@RequestBody BatchAssetCreateDTO createDTO) {
        try {
            if (createDTO == null || createDTO.getItems() == null || createDTO.getItems().isEmpty()) {
                throw BusinessException.badRequest("资产创建数据不能为空");
            }

            int successCount = 0;
            int failCount = 0;
            List<String> errors = new ArrayList<>();
            List<String> createdIds = new ArrayList<>();
            long timestamp = System.currentTimeMillis();

            // 各类型中文名映射
            Map<String, String> typeNameMap = new HashMap<>();
            typeNameMap.put("SHOP", "铺位");
            typeNameMap.put("ADVERTISING", "广告位");
            typeNameMap.put("SHARED_SPACE", "共享空间");
            typeNameMap.put("WAREHOUSE", "仓库");
            typeNameMap.put("PARKING", "车位");
            typeNameMap.put("OFFICE_SPACE", "写字间");

            // 各类型编码前缀映射
            Map<String, String> codePrefixMap = new HashMap<>();
            codePrefixMap.put("SHOP", "SP");
            codePrefixMap.put("ADVERTISING", "AD");
            codePrefixMap.put("SHARED_SPACE", "SS");
            codePrefixMap.put("WAREHOUSE", "WH");
            codePrefixMap.put("PARKING", "PK");
            codePrefixMap.put("OFFICE_SPACE", "OF");

            // 各类型计数器（用于自动命名序号）
            Map<String, Integer> typeCounterMap = new HashMap<>();

            // 缓存楼层编码，避免重复查询
            Map<Long, String> floorCodeCache = new HashMap<>();

            for (int i = 0; i < createDTO.getItems().size(); i++) {
                BatchAssetCreateDTO.AssetItem item = createDTO.getItems().get(i);
                try {
                    String assetType = item.getAssetType();
                    if (assetType == null || !codePrefixMap.containsKey(assetType)) {
                        failCount++;
                        errors.add(String.format("第%d项: 不支持的资产类型[%s]", i + 1, assetType));
                        continue;
                    }
                    if (item.getBuildingId() == null || item.getFloorId() == null) {
                        failCount++;
                        errors.add(String.format("第%d项: buildingId和floorId不能为空", i + 1));
                        continue;
                    }

                    // 查询楼层编码（带缓存）
                    String floorCode = floorCodeCache.get(item.getFloorId());
                    if (floorCode == null) {
                        AssetFloor floor = assetFloorService.getFloorById(item.getFloorId());
                        if (floor != null && floor.getFloorCode() != null) {
                            floorCode = floor.getFloorCode();
                            floorCodeCache.put(item.getFloorId(), floorCode);
                        }
                    }

                    // 自动生成层级编码：楼层编码 + 资产前缀 + 流水号
                    String code;
                    if (floorCode != null) {
                        try {
                            code = codeRuleService.generateNextCode(assetType, floorCode);
                        } catch (Exception e) {
                            log.warn("编码规则[{}]未注册或生成失败，使用时间戳编码: {}", assetType, e.getMessage());
                            code = codePrefixMap.get(assetType) + (timestamp + i);
                        }
                    } else {
                        code = codePrefixMap.get(assetType) + (timestamp + i);
                    }

                    // 自动生成名称
                    int counter = typeCounterMap.getOrDefault(assetType, 0) + 1;
                    typeCounterMap.put(assetType, counter);
                    String name = item.getName();
                    if (name == null || name.isEmpty()) {
                        name = typeNameMap.get(assetType) + counter;
                    }

                    // 将position Map转为JSON字符串
                    final String positionJson;
                    if (item.getPosition() != null && !item.getPosition().isEmpty()) {
                        positionJson = objectMapper.writeValueAsString(item.getPosition());
                    } else {
                        positionJson = null;
                    }

                    // 根据类型创建对应资产（编码冲突时自动生成唯一编码重试）
                    Long createdId = null;
                    try {
                        createdId = createAssetByType(assetType, code, name,
                                item.getBuildingId(), item.getFloorId(), positionJson, item.getArea(),
                                item.getDeptId());
                    } catch (org.springframework.dao.DuplicateKeyException dke) {
                        // 编码全局冲突（其他楼层已存在相同编码），用时间戳编码重试
                        String fallbackCode = codePrefixMap.get(assetType) + System.currentTimeMillis() + i;
                        log.warn("资产编码冲突, 原编码={}, 重试编码={}", code, fallbackCode);
                        createdId = createAssetByType(assetType, fallbackCode, name,
                                item.getBuildingId(), item.getFloorId(), positionJson, item.getArea(),
                                item.getDeptId());
                    }
                    if (createdId != null) {
                        successCount++;
                        createdIds.add(String.valueOf(createdId));
                    } else {
                        failCount++;
                        errors.add(String.format("第%d项[%s]: 创建失败", i + 1, assetType));
                    }
                } catch (Exception e) {
                    failCount++;
                    errors.add(String.format("第%d项[%s]: %s", i + 1, item.getAssetType(), e.getMessage()));
                }
            }

            Map<String, Object> result = new HashMap<>();
            result.put("successCount", successCount);
            result.put("failCount", failCount);
            result.put("errors", errors);
            result.put("createdIds", createdIds);

            return Result.success(result);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("批量创建资产失败", e);
            return Result.error("批量创建资产失败: " + e.getMessage());
        }
    }

    /**
     * 清除楼层内所有资产
     *
     * @param floorId 楼层ID
     * @return 清除结果（deletedCount）
     */
    @DeleteMapping("/floor/{floorId}/clear")
    public Result<Map<String, Object>> clearFloorAssets(@PathVariable @NotNull Long floorId) {
        try {
            int deletedCount = 0;

            // 删除铺位
            List<AssetShop> shops = assetShopService.getShopsByFloorId(floorId);
            if (!shops.isEmpty()) {
                List<Long> ids = shops.stream().map(AssetShop::getId).collect(Collectors.toList());
                assetShopService.deleteShops(ids);
                deletedCount += ids.size();
            }

            // 删除广告位
            List<AssetAdvertising> advertisings = assetAdvertisingService.getByFloorId(floorId);
            if (!advertisings.isEmpty()) {
                List<Long> ids = advertisings.stream().map(AssetAdvertising::getId).collect(Collectors.toList());
                assetAdvertisingService.deleteBatch(ids);
                deletedCount += ids.size();
            }

            // 删除共享空间
            List<AssetSharedSpace> sharedSpaces = assetSharedSpaceService.getByFloorId(floorId);
            if (!sharedSpaces.isEmpty()) {
                List<Long> ids = sharedSpaces.stream().map(AssetSharedSpace::getId).collect(Collectors.toList());
                assetSharedSpaceService.deleteBatch(ids);
                deletedCount += ids.size();
            }

            // 删除仓库
            List<AssetWarehouse> warehouses = assetWarehouseService.getByFloorId(floorId);
            if (!warehouses.isEmpty()) {
                List<Long> ids = warehouses.stream().map(AssetWarehouse::getId).collect(Collectors.toList());
                assetWarehouseService.deleteBatch(ids);
                deletedCount += ids.size();
            }

            // 删除车位
            List<AssetParking> parkings = assetParkingService.getByFloorId(floorId);
            if (!parkings.isEmpty()) {
                List<Long> ids = parkings.stream().map(AssetParking::getId).collect(Collectors.toList());
                assetParkingService.deleteBatch(ids);
                deletedCount += ids.size();
            }

            // 删除写字间
            List<AssetOfficeSpace> officeSpaces = assetOfficeSpaceService.getByFloorId(floorId);
            if (!officeSpaces.isEmpty()) {
                List<Long> ids = officeSpaces.stream().map(AssetOfficeSpace::getId).collect(Collectors.toList());
                assetOfficeSpaceService.deleteBatch(ids);
                deletedCount += ids.size();
            }

            Map<String, Object> result = new HashMap<>();
            result.put("deletedCount", deletedCount);
            return Result.success(result);
        } catch (Exception e) {
            log.error("清除楼层资产失败, floorId: {}", floorId, e);
            return Result.error("清除楼层资产失败: " + e.getMessage());
        }
    }

    // ==================== 私有方法 ====================

    /**
     * 一次性迁移：补全历史资产的空缺管理部门
     * 写字间 → 01070402（写字楼招商管理部）
     * 其余   → 01070401（营业一部招商业务部）
     */
    @PostMapping("/migrate-dept")
    public Result<Map<String, Object>> migrateDept() {
        Long deptForOffice = 2043880048139100161L;   // 01070402
        Long deptForOthers = 2043879935589146626L;   // 01070401
        Map<String, Integer> counts = new HashMap<>();

        // 写字间 → 01070402
        int c1 = assetOfficeSpaceService.updateNullDeptId(deptForOffice);
        counts.put("office_space", c1);

        // 其余5种 → 01070401
        int c2 = assetShopService.updateNullDeptId(deptForOthers);
        counts.put("shop", c2);
        int c3 = assetAdvertisingService.updateNullDeptId(deptForOthers);
        counts.put("advertising", c3);
        int c4 = assetSharedSpaceService.updateNullDeptId(deptForOthers);
        counts.put("shared_space", c4);
        int c5 = assetWarehouseService.updateNullDeptId(deptForOthers);
        counts.put("warehouse", c5);
        int c6 = assetParkingService.updateNullDeptId(deptForOthers);
        counts.put("parking", c6);

        Map<String, Object> result = new HashMap<>();
        result.put("updated", counts);
        result.put("total", c1 + c2 + c3 + c4 + c5 + c6);
        return Result.success(result);
    }

    /**
     * 根据资产类型创建资产，返回创建后的ID
     */
    private Long createAssetByType(String assetType, String code, String name,
                                    Long buildingId, Long floorId, String positionJson, BigDecimal area,
                                    Long deptId) {
        switch (assetType) {
            case "SHOP": {
                AssetShop entity = new AssetShop();
                entity.setShopCode(code);
                entity.setShopName(name);
                entity.setBuildingId(buildingId);
                entity.setFloorId(floorId);
                entity.setPosition(positionJson);
                entity.setStatus("AVAILABLE");
                entity.setArea(area);
                entity.setRentableArea(area);
                entity.setDeptId(deptId);
                assetShopService.createShop(entity);
                return entity.getId();
            }
            case "ADVERTISING": {
                AssetAdvertising entity = new AssetAdvertising();
                entity.setAdvertisingCode(code);
                entity.setAdvertisingName(name);
                entity.setBuildingId(buildingId);
                entity.setFloorId(floorId);
                entity.setPosition(positionJson);
                entity.setStatus("AVAILABLE");
                entity.setArea(area);
                entity.setRentableArea(area);
                entity.setDeptId(deptId);
                assetAdvertisingService.create(entity);
                return entity.getId();
            }
            case "SHARED_SPACE": {
                AssetSharedSpace entity = new AssetSharedSpace();
                entity.setSpaceCode(code);
                entity.setSpaceName(name);
                entity.setBuildingId(buildingId);
                entity.setFloorId(floorId);
                entity.setPosition(positionJson);
                entity.setStatus("AVAILABLE");
                entity.setArea(area);
                entity.setRentableArea(area);
                entity.setDeptId(deptId);
                assetSharedSpaceService.create(entity);
                return entity.getId();
            }
            case "WAREHOUSE": {
                AssetWarehouse entity = new AssetWarehouse();
                entity.setWarehouseCode(code);
                entity.setWarehouseName(name);
                entity.setBuildingId(buildingId);
                entity.setFloorId(floorId);
                entity.setPosition(positionJson);
                entity.setStatus("AVAILABLE");
                entity.setTotalArea(area);
                entity.setRentableArea(area);
                entity.setDeptId(deptId);
                assetWarehouseService.create(entity);
                return entity.getId();
            }
            case "PARKING": {
                AssetParking entity = new AssetParking();
                entity.setParkingCode(code);
                entity.setParkingName(name);
                entity.setBuildingId(buildingId);
                entity.setFloorId(floorId);
                entity.setPosition(positionJson);
                entity.setStatus("AVAILABLE");
                entity.setParkingArea(area != null ? area.toPlainString() : null);
                entity.setRentableArea(area);
                entity.setDeptId(deptId);
                assetParkingService.create(entity);
                return entity.getId();
            }
            case "OFFICE_SPACE": {
                AssetOfficeSpace entity = new AssetOfficeSpace();
                entity.setOfficeCode(code);
                entity.setOfficeName(name);
                entity.setBuildingId(buildingId);
                entity.setFloorId(floorId);
                entity.setPosition(positionJson);
                entity.setStatus("AVAILABLE");
                entity.setArea(area);
                entity.setRentableArea(area);
                entity.setDeptId(deptId);
                assetOfficeSpaceService.create(entity);
                return entity.getId();
            }
            default:
                return null;
        }
    }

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
            case "PARKING":
                return assetParkingService.updatePosition(id, positionJson);
            case "OFFICE_SPACE":
                return assetOfficeSpaceService.updatePosition(id, positionJson);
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
        extraData.put("deptId", shop.getDeptId());
        // 查找部门名称
        if (shop.getDeptId() != null) {
            SysDept dept = sysDeptMapper.selectById(shop.getDeptId());
            if (dept != null) {
                extraData.put("deptName", dept.getDeptName());
            }
        }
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
        extraData.put("area", advertising.getArea());
        extraData.put("rentableArea", advertising.getRentableArea());
        extraData.put("monthlyFee", advertising.getMonthlyFee());
        extraData.put("deptId", advertising.getDeptId());
        if (advertising.getDeptId() != null) {
            SysDept dept = sysDeptMapper.selectById(advertising.getDeptId());
            if (dept != null) {
                extraData.put("deptName", dept.getDeptName());
            }
        }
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
        extraData.put("rentableArea", sharedSpace.getRentableArea());
        extraData.put("availableTime", sharedSpace.getAvailableTime());
        extraData.put("usageRestrictions", sharedSpace.getUsageRestrictions());
        extraData.put("dailyFee", sharedSpace.getDailyFee());
        extraData.put("deptId", sharedSpace.getDeptId());
        if (sharedSpace.getDeptId() != null) {
            SysDept dept = sysDeptMapper.selectById(sharedSpace.getDeptId());
            if (dept != null) {
                extraData.put("deptName", dept.getDeptName());
            }
        }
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
        extraData.put("deptId", warehouse.getDeptId());
        if (warehouse.getDeptId() != null) {
            SysDept dept = sysDeptMapper.selectById(warehouse.getDeptId());
            if (dept != null) {
                extraData.put("deptName", dept.getDeptName());
            }
        }
        dto.setExtraData(extraData);

        return dto;
    }

    private AssetVisualDTO convertParkingToVisualDTO(AssetParking parking) {
        AssetVisualDTO dto = new AssetVisualDTO();
        dto.setId(parking.getId());
        dto.setAssetType("PARKING");
        dto.setCode(parking.getParkingCode());
        dto.setName(parking.getParkingName());
        dto.setStatus(parking.getStatus());
        dto.setBuildingId(parking.getBuildingId());
        dto.setFloorId(parking.getFloorId());
        dto.setPosition(parsePosition(parking.getPosition()));
        dto.setDisplayColor(getDisplayColor("PARKING", parking.getStatus()));
        dto.setShape("rect");

        Map<String, Object> extraData = new HashMap<>();
        extraData.put("parkingType", parking.getParkingType());
        extraData.put("parkingArea", parking.getParkingArea());
        extraData.put("section", parking.getSection());
        extraData.put("rentableArea", parking.getRentableArea());
        extraData.put("monthlyFee", parking.getMonthlyFee());
        extraData.put("deptId", parking.getDeptId());
        if (parking.getDeptId() != null) {
            SysDept dept = sysDeptMapper.selectById(parking.getDeptId());
            if (dept != null) {
                extraData.put("deptName", dept.getDeptName());
            }
        }
        dto.setExtraData(extraData);

        return dto;
    }

    private AssetVisualDTO convertOfficeSpaceToVisualDTO(AssetOfficeSpace officeSpace) {
        AssetVisualDTO dto = new AssetVisualDTO();
        dto.setId(officeSpace.getId());
        dto.setAssetType("OFFICE_SPACE");
        dto.setCode(officeSpace.getOfficeCode());
        dto.setName(officeSpace.getOfficeName());
        dto.setStatus(officeSpace.getStatus());
        dto.setBuildingId(officeSpace.getBuildingId());
        dto.setFloorId(officeSpace.getFloorId());
        dto.setArea(officeSpace.getArea());
        dto.setPosition(parsePosition(officeSpace.getPosition()));
        dto.setDisplayColor(getDisplayColor("OFFICE_SPACE", officeSpace.getStatus()));
        dto.setShape("rect");

        Map<String, Object> extraData = new HashMap<>();
        extraData.put("officeType", officeSpace.getOfficeType());
        extraData.put("rentableArea", officeSpace.getRentableArea());
        extraData.put("standardRent", officeSpace.getStandardRent());
        extraData.put("minRent", officeSpace.getMinRent());
        extraData.put("managementFee", officeSpace.getManagementFee());
        extraData.put("deptId", officeSpace.getDeptId());
        if (officeSpace.getDeptId() != null) {
            SysDept dept = sysDeptMapper.selectById(officeSpace.getDeptId());
            if (dept != null) {
                extraData.put("deptName", dept.getDeptName());
            }
        }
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

    /**
     * 批量加载铺位的有效落位记录
     */
    private Map<Long, MerchantPlacement> loadPlacementMap(List<Long> shopIds) {
        try {
            com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<MerchantPlacement> wrapper =
                    new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<>();
            wrapper.in(MerchantPlacement::getShopId, shopIds)
                   .eq(MerchantPlacement::getStatus, "PLACED")
                   .eq(MerchantPlacement::getDeleted, 0);
            List<MerchantPlacement> placements = merchantPlacementService.list(wrapper);
            return placements.stream()
                    .collect(Collectors.toMap(MerchantPlacement::getShopId, p -> p, (a, b) -> a));
        } catch (Exception e) {
            log.warn("加载铺位落位数据失败: {}", e.getMessage());
            return Collections.emptyMap();
        }
    }

    /**
     * 丰富铺位DTO的落位信息（品牌、业态、颜色、Tooltip）
     */
    private void enrichShopWithPlacement(AssetVisualDTO dto, AssetShop shop,
                                          Map<Long, MerchantPlacement> placementMap,
                                          Map<Long, MerchantBrand> brandMap,
                                          Map<Long, BaseBusinessType> businessTypeMap) {
        MerchantPlacement placement = placementMap.get(shop.getId());
        Map<String, Object> extra = dto.getExtraData();
        if (extra == null) {
            extra = new HashMap<>();
            dto.setExtraData(extra);
        }

        // 设置业态名称（来自铺位或落位）
        Long btId = (placement != null && placement.getBusinessTypeId() != null)
                ? placement.getBusinessTypeId() : shop.getBusinessTypeId();
        if (btId != null) {
            extra.put("businessTypeId", btId);
            BaseBusinessType bt = businessTypeMap.get(btId);
            if (bt != null) {
                dto.setBusinessTypeName(bt.getTypeName());
                extra.put("businessTypeName", bt.getTypeName());
            }
        }

        if (placement != null) {
            // 已落位
            extra.put("placed", true);
            extra.put("placementStatus", "PLACED");
            dto.setDisplayColor(PLACEMENT_PLACED_COLOR);

            // 品牌信息
            if (placement.getBrandId() != null) {
                MerchantBrand brand = brandMap.get(placement.getBrandId());
                if (brand != null) {
                    extra.put("brandName", brand.getBrandName());
                    extra.put("brandLevel", brand.getBrandLevel());
                    extra.put("brandType", brand.getBrandType());
                }
            }

            // 构建Tooltip：铺位名 | 面积 | 品牌 | 业态
            StringBuilder tip = new StringBuilder();
            tip.append(shop.getShopName() != null ? shop.getShopName() : shop.getShopCode());
            if (shop.getArea() != null) {
                tip.append(" | ").append(shop.getArea()).append("㎡");
            }
            if (placement.getBrandId() != null) {
                MerchantBrand brand = brandMap.get(placement.getBrandId());
                if (brand != null) {
                    tip.append(" | ").append(brand.getBrandName());
                    if (brand.getBrandLevel() != null) {
                        tip.append("[").append(brand.getBrandLevel()).append("]");
                    }
                }
            }
            if (dto.getBusinessTypeName() != null) {
                tip.append(" | ").append(dto.getBusinessTypeName());
            }
            tip.append(" | 已落位");
            dto.setTooltip(tip.toString());
        } else {
            // 未落位
            extra.put("placed", false);
            extra.put("placementStatus", "UNPLACED");
            dto.setDisplayColor(PLACEMENT_UNPLACED_COLOR);

            StringBuilder tip = new StringBuilder();
            tip.append(shop.getShopName() != null ? shop.getShopName() : shop.getShopCode());
            if (shop.getArea() != null) {
                tip.append(" | ").append(shop.getArea()).append("㎡");
            }
            if (dto.getBusinessTypeName() != null) {
                tip.append(" | ").append(dto.getBusinessTypeName());
            }
            tip.append(" | 未落位");
            dto.setTooltip(tip.toString());
        }
    }

    /**
     * 获取楼层底图
     *
     * @param floorId 楼层ID
     * @return 底图SVG内容
     */
    @GetMapping("/floor/{floorId}/background")
    public Result<String> getFloorBackground(@PathVariable Long floorId) {
        AssetFloor floor = assetFloorService.getById(floorId);
        if (floor == null) {
            throw BusinessException.notFound("楼层不存在");
        }
        return Result.success(floor.getBgSvgContent());
    }

    /**
     * 保存楼层底图
     *
     * @param floorId 楼层ID
     * @param request 包含SVG内容的请求
     * @return 保存结果
     */
    @PutMapping("/floor/{floorId}/background")
    public Result<Void> saveFloorBackground(@PathVariable Long floorId, @RequestBody Map<String, String> request) {
        AssetFloor floor = assetFloorService.getById(floorId);
        if (floor == null) {
            throw BusinessException.notFound("楼层不存在");
        }
        String svgContent = request.get("svgContent");
        floor.setBgSvgContent(svgContent);
        assetFloorService.updateById(floor);
        return Result.success(null);
    }

    /**
     * 删除楼层底图
     *
     * @param floorId 楼层ID
     * @return 删除结果
     */
    @DeleteMapping("/floor/{floorId}/background")
    public Result<Void> deleteFloorBackground(@PathVariable Long floorId) {
        AssetFloor floor = assetFloorService.getById(floorId);
        if (floor == null) {
            throw BusinessException.notFound("楼层不存在");
        }
        // 使用 UpdateWrapper 强制设 NULL，绕过 MyBatis-Plus 的 null 跳过策略
        com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper<AssetFloor> wrapper =
            new com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper<>();
        wrapper.eq(AssetFloor::getId, floorId)
               .set(AssetFloor::getBgSvgContent, null);
        assetFloorService.update(wrapper);
        return Result.success(null);
    }
}
