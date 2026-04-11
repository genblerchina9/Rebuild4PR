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

import java.util.List;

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

        // 创建新资产 + 写溯源记录
        for (AssetSplitOrderItem item : items) {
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
            default:
                throw new BusinessException("不支持的资产类型: " + order.getSourceAssetType());
        }
    }
}
