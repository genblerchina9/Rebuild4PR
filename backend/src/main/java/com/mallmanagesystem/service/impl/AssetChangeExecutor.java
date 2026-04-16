package com.mallmanagesystem.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.mallmanagesystem.common.exception.BusinessException;
import com.mallmanagesystem.entity.*;
import com.mallmanagesystem.mapper.*;
import com.mallmanagesystem.notification.NotificationHelper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.fasterxml.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Map;

@Slf4j
@Component
@RequiredArgsConstructor
public class AssetChangeExecutor {

    private final AssetSplitOrderMapper splitOrderMapper;
    private final AssetSplitOrderItemMapper splitOrderItemMapper;
    private final AssetMergeOrderMapper mergeOrderMapper;
    private final AssetMergeOrderItemMapper mergeOrderItemMapper;
    private final AssetLineageMapper lineageMapper;
    private final AssetShopMapper assetShopMapper;
    private final AssetSharedSpaceMapper sharedSpaceMapper;
    private final AssetWarehouseMapper warehouseMapper;
    private final AssetOfficeSpaceMapper officeSpaceMapper;
    private final NotificationHelper notificationHelper;

    @Transactional(rollbackFor = Exception.class)
    public void executeSplitOrder(Long orderId) {
        AssetSplitOrder order = splitOrderMapper.selectById(orderId);
        if (order == null || !"APPROVED".equals(order.getStatus())) {
            log.warn("拆分单不存在或状态非APPROVED: orderId={}", orderId);
            return;
        }

        log.info("开始执行拆分单: orderNo={}, sourceAssetType={}, sourceAssetId={}",
                order.getOrderNo(), order.getSourceAssetType(), order.getSourceAssetId());

        LambdaQueryWrapper<AssetSplitOrderItem> itemWrapper = new LambdaQueryWrapper<AssetSplitOrderItem>();
        itemWrapper.eq(AssetSplitOrderItem::getOrderId, orderId);
        itemWrapper.orderByAsc(AssetSplitOrderItem::getSortOrder);
        List<AssetSplitOrderItem> items = splitOrderItemMapper.selectList(itemWrapper);

        if (items.isEmpty()) {
            throw new BusinessException("拆分明细为空");
        }

        // 归档原资产
        archiveAsset(order.getSourceAssetType(), order.getSourceAssetId(), "SPLIT");

        // 为没有位置的拆分项按面积比例计算位置
        Map<Integer, String> positionMap = calculateSplitPositions(order, items);

        // 创建新资产 + 写溯源记录
        for (AssetSplitOrderItem item : items) {
            // 如果拆分项没有位置，使用按比例计算的位置
            if (item.getNewPosition() == null && positionMap.containsKey(item.getSortOrder())) {
                item.setNewPosition(positionMap.get(item.getSortOrder()));
            }
            Long newAssetId = createAssetFromSplitItem(order, item);
            item.setCreatedAssetId(newAssetId);
            splitOrderItemMapper.updateById(item);

            AssetLineage lineage = new AssetLineage();
            lineage.setAssetType(order.getSourceAssetType());
            lineage.setParentAssetId(order.getSourceAssetId());
            lineage.setChildAssetId(newAssetId);
            lineage.setChangeType("SPLIT");
            lineage.setOrderId(orderId);
            lineage.setEffectiveDate(order.getEffectiveDate());
            lineageMapper.insert(lineage);
        }

        order.setStatus("EFFECTIVE");
        splitOrderMapper.updateById(order);

        notificationHelper.notify("ASSET_SPLIT_EFFECTIVE", order.getId(), order.getOrderNo(), order.getCreateBy());
        log.info("拆分单执行完成: orderNo={}, 新建 {} 个资产", order.getOrderNo(), items.size());
    }

    @Transactional(rollbackFor = Exception.class)
    public void executeMergeOrder(Long orderId) {
        AssetMergeOrder order = mergeOrderMapper.selectById(orderId);
        if (order == null || !"APPROVED".equals(order.getStatus())) {
            log.warn("合并单不存在或状态非APPROVED: orderId={}", orderId);
            return;
        }

        log.info("开始执行合并单: orderNo={}, sourceAssetType={}", order.getOrderNo(), order.getSourceAssetType());

        LambdaQueryWrapper<AssetMergeOrderItem> itemWrapper = new LambdaQueryWrapper<AssetMergeOrderItem>();
        itemWrapper.eq(AssetMergeOrderItem::getOrderId, orderId);
        List<AssetMergeOrderItem> items = mergeOrderItemMapper.selectList(itemWrapper);

        // 归档所有源资产
        for (AssetMergeOrderItem item : items) {
            archiveAsset(order.getSourceAssetType(), item.getSourceAssetId(), "MERGED");
        }

        // 自动计算合并后的位置
        if (order.getTargetPosition() == null || order.getTargetPosition().isEmpty()) {
            String mergedPosition;
            if (order.getIsAdjacent() != null && order.getIsAdjacent() == 1) {
                // 相邻：外接矩形（覆盖所有源资产区域）
                mergedPosition = calculateMergedPosition(order.getSourceAssetType(), items);
            } else {
                // 非相邻：保留所有源资产的位置作为 parts，画布上分别渲染+虚线连接
                mergedPosition = calculateMergedPartsPosition(order.getSourceAssetType(), items);
            }
            if (mergedPosition != null) {
                order.setTargetPosition(mergedPosition);
                mergeOrderMapper.updateById(order);
            }
        }

        // 创建合并后的新资产
        Long newAssetId = createAssetFromMergeOrder(order);
        order.setCreatedAssetId(newAssetId);

        // 写溯源记录
        for (AssetMergeOrderItem item : items) {
            AssetLineage lineage = new AssetLineage();
            lineage.setAssetType(order.getSourceAssetType());
            lineage.setParentAssetId(item.getSourceAssetId());
            lineage.setChildAssetId(newAssetId);
            lineage.setChangeType("MERGE");
            lineage.setOrderId(orderId);
            lineage.setEffectiveDate(order.getEffectiveDate());
            lineageMapper.insert(lineage);
        }

        order.setStatus("EFFECTIVE");
        mergeOrderMapper.updateById(order);

        notificationHelper.notify("ASSET_MERGE_EFFECTIVE", order.getId(), order.getOrderNo(), order.getCreateBy());
        log.info("合并单执行完成: orderNo={}, 新资产ID={}", order.getOrderNo(), newAssetId);
    }

    private void archiveAsset(String assetType, Long assetId, String newStatus) {
        switch (assetType) {
            case "SHOP":
                assetShopMapper.updateShopStatus(assetId, newStatus);
                break;
            case "SHARED_SPACE": {
                LambdaUpdateWrapper<AssetSharedSpace> w = new LambdaUpdateWrapper<AssetSharedSpace>();
                w.eq(AssetSharedSpace::getId, assetId).set(AssetSharedSpace::getStatus, newStatus);
                sharedSpaceMapper.update(null, w);
                break;
            }
            case "WAREHOUSE": {
                LambdaUpdateWrapper<AssetWarehouse> w = new LambdaUpdateWrapper<AssetWarehouse>();
                w.eq(AssetWarehouse::getId, assetId).set(AssetWarehouse::getStatus, newStatus);
                warehouseMapper.update(null, w);
                break;
            }
            case "OFFICE_SPACE": {
                LambdaUpdateWrapper<AssetOfficeSpace> w = new LambdaUpdateWrapper<AssetOfficeSpace>();
                w.eq(AssetOfficeSpace::getId, assetId).set(AssetOfficeSpace::getStatus, newStatus);
                officeSpaceMapper.update(null, w);
                break;
            }
            default:
                throw new BusinessException("不支持的资产类型: " + assetType);
        }
    }

    private Long createAssetFromSplitItem(AssetSplitOrder order, AssetSplitOrderItem item) {
        switch (order.getSourceAssetType()) {
            case "SHOP": {
                AssetShop source = assetShopMapper.selectById(order.getSourceAssetId());
                AssetShop newShop = new AssetShop();
                newShop.setShopCode(item.getNewCode());
                newShop.setShopName(item.getNewName());
                newShop.setBuildingId(order.getBuildingId());
                newShop.setFloorId(order.getFloorId());
                newShop.setArea(item.getNewArea());
                newShop.setRentableArea(item.getNewRentableArea() != null ? item.getNewRentableArea() : item.getNewArea());
                newShop.setPosition(item.getNewPosition());
                newShop.setStatus("AVAILABLE");
                newShop.setDeleted(0);
                if (source != null) {
                    newShop.setShopType(source.getShopType());
                    newShop.setBusinessTypeId(source.getBusinessTypeId());
                    newShop.setDeptId(source.getDeptId());
                    newShop.setOrgId(source.getOrgId());
                }
                assetShopMapper.insert(newShop);
                return newShop.getId();
            }
            case "SHARED_SPACE": {
                AssetSharedSpace source = sharedSpaceMapper.selectById(order.getSourceAssetId());
                AssetSharedSpace newSpace = new AssetSharedSpace();
                newSpace.setSpaceCode(item.getNewCode());
                newSpace.setSpaceName(item.getNewName());
                newSpace.setBuildingId(order.getBuildingId());
                newSpace.setFloorId(order.getFloorId());
                newSpace.setArea(item.getNewArea());
                newSpace.setRentableArea(item.getNewRentableArea() != null ? item.getNewRentableArea() : item.getNewArea());
                newSpace.setPosition(item.getNewPosition());
                newSpace.setStatus("AVAILABLE");
                newSpace.setDeleted(0);
                if (source != null) {
                    newSpace.setSpaceType(source.getSpaceType());
                    newSpace.setOrgId(source.getOrgId());
                }
                sharedSpaceMapper.insert(newSpace);
                return newSpace.getId();
            }
            case "WAREHOUSE": {
                AssetWarehouse source = warehouseMapper.selectById(order.getSourceAssetId());
                AssetWarehouse newWh = new AssetWarehouse();
                newWh.setWarehouseCode(item.getNewCode());
                newWh.setWarehouseName(item.getNewName());
                newWh.setBuildingId(order.getBuildingId());
                newWh.setFloorId(order.getFloorId());
                newWh.setTotalArea(item.getNewArea());
                newWh.setRentableArea(item.getNewRentableArea() != null ? item.getNewRentableArea() : item.getNewArea());
                newWh.setPosition(item.getNewPosition());
                newWh.setStatus("AVAILABLE");
                newWh.setDeleted(0);
                if (source != null) {
                    newWh.setStorageType(source.getStorageType());
                    newWh.setDeptId(source.getDeptId());
                }
                warehouseMapper.insert(newWh);
                return newWh.getId();
            }
            case "OFFICE_SPACE": {
                AssetOfficeSpace source = officeSpaceMapper.selectById(order.getSourceAssetId());
                AssetOfficeSpace newOf = new AssetOfficeSpace();
                newOf.setOfficeCode(item.getNewCode());
                newOf.setOfficeName(item.getNewName());
                newOf.setBuildingId(order.getBuildingId());
                newOf.setFloorId(order.getFloorId());
                newOf.setArea(item.getNewArea());
                newOf.setRentableArea(item.getNewRentableArea() != null ? item.getNewRentableArea() : item.getNewArea());
                newOf.setPosition(item.getNewPosition());
                newOf.setStatus("AVAILABLE");
                newOf.setDeleted(0);
                if (source != null) {
                    newOf.setOfficeType(source.getOfficeType());
                    newOf.setDeptId(source.getDeptId());
                    newOf.setOrgId(source.getOrgId());
                }
                officeSpaceMapper.insert(newOf);
                return newOf.getId();
            }
            default:
                throw new BusinessException("不支持的资产类型: " + order.getSourceAssetType());
        }
    }

    private Long createAssetFromMergeOrder(AssetMergeOrder order) {
        switch (order.getSourceAssetType()) {
            case "SHOP": {
                AssetShop newShop = new AssetShop();
                newShop.setShopCode(order.getTargetCode());
                newShop.setShopName(order.getTargetName());
                newShop.setBuildingId(order.getBuildingId());
                newShop.setFloorId(order.getFloorId());
                newShop.setArea(order.getTargetArea());
                newShop.setRentableArea(order.getTargetArea());
                newShop.setPosition(order.getTargetPosition());
                newShop.setStatus("AVAILABLE");
                newShop.setDeleted(0);
                newShop.setOrgId(order.getOrgId());
                assetShopMapper.insert(newShop);
                return newShop.getId();
            }
            case "SHARED_SPACE": {
                AssetSharedSpace newSpace = new AssetSharedSpace();
                newSpace.setSpaceCode(order.getTargetCode());
                newSpace.setSpaceName(order.getTargetName());
                newSpace.setBuildingId(order.getBuildingId());
                newSpace.setFloorId(order.getFloorId());
                newSpace.setArea(order.getTargetArea());
                newSpace.setRentableArea(order.getTargetArea());
                newSpace.setPosition(order.getTargetPosition());
                newSpace.setStatus("AVAILABLE");
                newSpace.setDeleted(0);
                newSpace.setOrgId(order.getOrgId());
                sharedSpaceMapper.insert(newSpace);
                return newSpace.getId();
            }
            case "WAREHOUSE": {
                AssetWarehouse newWh = new AssetWarehouse();
                newWh.setWarehouseCode(order.getTargetCode());
                newWh.setWarehouseName(order.getTargetName());
                newWh.setBuildingId(order.getBuildingId());
                newWh.setFloorId(order.getFloorId());
                newWh.setTotalArea(order.getTargetArea());
                newWh.setRentableArea(order.getTargetArea());
                newWh.setPosition(order.getTargetPosition());
                newWh.setStatus("AVAILABLE");
                newWh.setDeleted(0);
                warehouseMapper.insert(newWh);
                return newWh.getId();
            }
            case "OFFICE_SPACE": {
                AssetOfficeSpace newOf = new AssetOfficeSpace();
                newOf.setOfficeCode(order.getTargetCode());
                newOf.setOfficeName(order.getTargetName());
                newOf.setBuildingId(order.getBuildingId());
                newOf.setFloorId(order.getFloorId());
                newOf.setArea(order.getTargetArea());
                newOf.setRentableArea(order.getTargetArea());
                newOf.setPosition(order.getTargetPosition());
                newOf.setStatus("AVAILABLE");
                newOf.setDeleted(0);
                newOf.setOrgId(order.getOrgId());
                officeSpaceMapper.insert(newOf);
                return newOf.getId();
            }
            default:
                throw new BusinessException("不支持的资产类型: " + order.getSourceAssetType());
        }
    }

    private static final ObjectMapper objectMapper = new ObjectMapper();

    /**
     * 为没有位置数据的拆分项按面积比例计算位置
     * 算法：沿宽度方向按面积比例水平分割源资产区域
     */
    private Map<Integer, String> calculateSplitPositions(AssetSplitOrder order, List<AssetSplitOrderItem> items) {
        Map<Integer, String> result = new LinkedHashMap<>();
        try {
            // 获取源资产位置
            String sourcePosition = getSourcePosition(order.getSourceAssetType(), order.getSourceAssetId());
            if (sourcePosition == null || sourcePosition.isEmpty()) {
                return result;
            }

            Map<String, Object> pos = objectMapper.readValue(sourcePosition, Map.class);
            double srcX = ((Number) pos.getOrDefault("x", 0)).doubleValue();
            double srcY = ((Number) pos.getOrDefault("y", 0)).doubleValue();
            double srcW = ((Number) pos.getOrDefault("width", 80)).doubleValue();
            double srcH = ((Number) pos.getOrDefault("height", 60)).doubleValue();
            String shape = (String) pos.getOrDefault("shape", "rect");

            // 检查是否已有任意项有位置数据（画布拆分），如果有则跳过
            boolean hasAnyPosition = items.stream().anyMatch(i -> i.getNewPosition() != null);
            if (hasAnyPosition) {
                return result;
            }

            // 计算总面积
            BigDecimal totalArea = BigDecimal.ZERO;
            for (AssetSplitOrderItem item : items) {
                if (item.getNewArea() != null) {
                    totalArea = totalArea.add(item.getNewArea());
                }
            }
            if (totalArea.compareTo(BigDecimal.ZERO) <= 0) {
                return result;
            }

            // 沿宽度方向按面积比例水平分割
            double currentX = srcX;
            for (AssetSplitOrderItem item : items) {
                BigDecimal area = item.getNewArea() != null ? item.getNewArea() : BigDecimal.ZERO;
                BigDecimal ratio = area.divide(totalArea, 6, RoundingMode.HALF_UP);
                double itemW = srcW * ratio.doubleValue();

                Map<String, Object> newPos = new LinkedHashMap<>();
                newPos.put("x", Math.round(currentX * 100.0) / 100.0);
                newPos.put("y", srcY);
                newPos.put("width", Math.round(itemW * 100.0) / 100.0);
                newPos.put("height", srcH);
                newPos.put("shape", shape);

                result.put(item.getSortOrder(), objectMapper.writeValueAsString(newPos));
                currentX += itemW;
            }
        } catch (Exception e) {
            log.warn("计算拆分位置失败，将使用空位置: {}", e.getMessage());
        }
        return result;
    }

    private String getSourcePosition(String assetType, Long assetId) {
        try {
            switch (assetType) {
                case "SHOP": {
                    AssetShop shop = assetShopMapper.selectById(assetId);
                    return shop != null ? shop.getPosition() : null;
                }
                case "SHARED_SPACE": {
                    AssetSharedSpace space = sharedSpaceMapper.selectById(assetId);
                    return space != null ? space.getPosition() : null;
                }
                case "WAREHOUSE": {
                    AssetWarehouse wh = warehouseMapper.selectById(assetId);
                    return wh != null ? wh.getPosition() : null;
                }
                case "OFFICE_SPACE": {
                    AssetOfficeSpace of = officeSpaceMapper.selectById(assetId);
                    return of != null ? of.getPosition() : null;
                }
                default:
                    return null;
            }
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * 计算合并后的位置：取所有源资产的外接矩形（bounding box）
     */
    private String calculateMergedPosition(String assetType, List<AssetMergeOrderItem> items) {
        if (items == null || items.isEmpty()) return null;
        try {
            double minX = Double.MAX_VALUE, minY = Double.MAX_VALUE;
            double maxX = -Double.MAX_VALUE, maxY = -Double.MAX_VALUE;
            boolean hasAny = false;
            String shape = "rect";

            for (AssetMergeOrderItem item : items) {
                String pos = getSourcePosition(assetType, item.getSourceAssetId());
                if (pos == null || pos.isEmpty()) continue;

                Map<String, Object> p = objectMapper.readValue(pos, Map.class);
                double x = ((Number) p.getOrDefault("x", 0)).doubleValue();
                double y = ((Number) p.getOrDefault("y", 0)).doubleValue();
                double w = ((Number) p.getOrDefault("width", 80)).doubleValue();
                double h = ((Number) p.getOrDefault("height", 60)).doubleValue();
                if (p.containsKey("shape")) shape = (String) p.get("shape");

                if (x < minX) minX = x;
                if (y < minY) minY = y;
                if (x + w > maxX) maxX = x + w;
                if (y + h > maxY) maxY = y + h;
                hasAny = true;
            }

            if (!hasAny) return null;

            Map<String, Object> mergedPos = new LinkedHashMap<>();
            mergedPos.put("x", Math.round(minX * 100.0) / 100.0);
            mergedPos.put("y", Math.round(minY * 100.0) / 100.0);
            mergedPos.put("width", Math.round((maxX - minX) * 100.0) / 100.0);
            mergedPos.put("height", Math.round((maxY - minY) * 100.0) / 100.0);
            mergedPos.put("shape", shape);

            return objectMapper.writeValueAsString(mergedPos);
        } catch (Exception e) {
            log.warn("计算合并位置失败: {}", e.getMessage());
            return null;
        }
    }

    /**
     * 非相邻合并：收集所有源资产的位置作为 parts 数组
     * 画布前端检测到 parts 后，在每个位置分别渲染形状+显示相同编码名称，并用虚线连接
     */
    private String calculateMergedPartsPosition(String assetType, List<AssetMergeOrderItem> items) {
        if (items == null || items.isEmpty()) return null;
        try {
            List<Map<String, Object>> parts = new java.util.ArrayList<>();
            String shape = "rect";

            for (AssetMergeOrderItem item : items) {
                String pos = getSourcePosition(assetType, item.getSourceAssetId());
                if (pos == null || pos.isEmpty()) continue;
                Map<String, Object> p = objectMapper.readValue(pos, Map.class);
                Map<String, Object> part = new LinkedHashMap<>();
                part.put("x", ((Number) p.getOrDefault("x", 0)).doubleValue());
                part.put("y", ((Number) p.getOrDefault("y", 0)).doubleValue());
                part.put("width", ((Number) p.getOrDefault("width", 80)).doubleValue());
                part.put("height", ((Number) p.getOrDefault("height", 60)).doubleValue());
                if (p.containsKey("shape")) shape = (String) p.get("shape");
                parts.add(part);
            }

            if (parts.isEmpty()) return null;

            Map<String, Object> result = new LinkedHashMap<>();
            result.put("parts", parts);
            result.put("shape", shape);

            return objectMapper.writeValueAsString(result);
        } catch (Exception e) {
            log.warn("计算非相邻合并位置失败: {}", e.getMessage());
            return null;
        }
    }
}
