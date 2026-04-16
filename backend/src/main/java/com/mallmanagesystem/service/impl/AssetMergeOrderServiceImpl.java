package com.mallmanagesystem.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.common.exception.BusinessException;
import com.mallmanagesystem.dto.AssetMergeOrderDTO;
import com.mallmanagesystem.entity.AssetMergeOrder;
import com.mallmanagesystem.entity.AssetMergeOrderItem;
import com.mallmanagesystem.entity.AssetShop;
import com.mallmanagesystem.entity.AssetSharedSpace;
import com.mallmanagesystem.entity.AssetWarehouse;
import com.mallmanagesystem.entity.AssetOfficeSpace;
import com.mallmanagesystem.mapper.AssetMergeOrderItemMapper;
import com.mallmanagesystem.mapper.AssetMergeOrderMapper;
import com.mallmanagesystem.mapper.AssetShopMapper;
import com.mallmanagesystem.mapper.AssetSharedSpaceMapper;
import com.mallmanagesystem.mapper.AssetSplitOrderMapper;
import com.mallmanagesystem.mapper.AssetWarehouseMapper;
import com.mallmanagesystem.mapper.AssetOfficeSpaceMapper;
import com.mallmanagesystem.notification.NotificationHelper;
import com.mallmanagesystem.service.IAssetMergeOrderService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

@Slf4j
@Service
@RequiredArgsConstructor
public class AssetMergeOrderServiceImpl extends ServiceImpl<AssetMergeOrderMapper, AssetMergeOrder>
        implements IAssetMergeOrderService {

    private final AssetMergeOrderMapper mergeOrderMapper;
    private final AssetMergeOrderItemMapper mergeOrderItemMapper;
    private final AssetSplitOrderMapper splitOrderMapper;
    private final AssetShopMapper assetShopMapper;
    private final AssetSharedSpaceMapper assetSharedSpaceMapper;
    private final AssetWarehouseMapper assetWarehouseMapper;
    private final AssetOfficeSpaceMapper assetOfficeSpaceMapper;
    private final NotificationHelper notificationHelper;
    private final AssetChangeExecutor assetChangeExecutor;

    private static final Set<String> MERGEABLE_TYPES = new HashSet<String>(Arrays.asList("SHOP", "SHARED_SPACE", "WAREHOUSE", "OFFICE_SPACE"));
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyyMMdd");

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AssetMergeOrder createOrder(AssetMergeOrderDTO dto) {
        if (!MERGEABLE_TYPES.contains(dto.getSourceAssetType())) {
            throw new BusinessException("该资产类型不支持合并");
        }

        for (Long assetId : dto.getSourceAssetIds()) {
            // 校验每个源资产的实际类型与单据类型一致
            if (!checkAssetType(assetId, dto.getSourceAssetType())) {
                throw new BusinessException("资产ID=" + assetId + " 的类型与合并单资产类型不一致，只能合并相同类型的资产");
            }
            int pendingMerge = mergeOrderItemMapper.countPendingByAssetId(assetId);
            if (pendingMerge > 0) {
                throw new BusinessException("资产ID=" + assetId + " 已在未完成的合并单中");
            }
            int pendingSplit = splitOrderMapper.countPendingByAsset(dto.getSourceAssetType(), assetId);
            if (pendingSplit > 0) {
                throw new BusinessException("资产ID=" + assetId + " 已在未完成的拆分单中");
            }
        }

        String orderNo = generateOrderNo();

        AssetMergeOrder order = new AssetMergeOrder();
        order.setOrderNo(orderNo);
        order.setSourceAssetType(dto.getSourceAssetType());
        order.setSourceCount(dto.getSourceAssetIds().size());
        order.setIsAdjacent(dto.getIsAdjacent() != null ? dto.getIsAdjacent() : 1);
        order.setTargetCode(dto.getTargetCode());
        order.setTargetName(dto.getTargetName());
        order.setTargetArea(dto.getTargetArea());
        order.setTargetPosition(dto.getTargetPosition());
        order.setEffectiveDate(dto.getEffectiveDate());
        order.setStatus("DRAFT");
        order.setReason(dto.getReason());
        order.setBuildingId(dto.getBuildingId());
        order.setFloorId(dto.getFloorId());
        order.setSourceSnapshot(dto.getSourceSnapshot());
        this.save(order);

        int sortOrder = 0;
        for (Long assetId : dto.getSourceAssetIds()) {
            AssetMergeOrderItem item = new AssetMergeOrderItem();
            item.setOrderId(order.getId());
            item.setSourceAssetId(assetId);
            item.setSortOrder(sortOrder++);
            mergeOrderItemMapper.insert(item);
        }

        return order;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AssetMergeOrder updateOrder(AssetMergeOrderDTO dto) {
        AssetMergeOrder order = this.getById(dto.getId());
        if (order == null) {
            throw new BusinessException("合并单不存在");
        }
        if (!"DRAFT".equals(order.getStatus())) {
            throw new BusinessException("只有草稿状态的合并单可以修改");
        }

        order.setTargetCode(dto.getTargetCode());
        order.setTargetName(dto.getTargetName());
        order.setTargetArea(dto.getTargetArea());
        order.setTargetPosition(dto.getTargetPosition());
        order.setEffectiveDate(dto.getEffectiveDate());
        order.setIsAdjacent(dto.getIsAdjacent());
        order.setReason(dto.getReason());
        order.setSourceCount(dto.getSourceAssetIds().size());
        if (dto.getSourceSnapshot() != null) {
            order.setSourceSnapshot(dto.getSourceSnapshot());
        }
        this.updateById(order);

        LambdaQueryWrapper<AssetMergeOrderItem> deleteWrapper = new LambdaQueryWrapper<AssetMergeOrderItem>();
        deleteWrapper.eq(AssetMergeOrderItem::getOrderId, order.getId());
        mergeOrderItemMapper.delete(deleteWrapper);

        int sortOrder = 0;
        for (Long assetId : dto.getSourceAssetIds()) {
            AssetMergeOrderItem item = new AssetMergeOrderItem();
            item.setOrderId(order.getId());
            item.setSourceAssetId(assetId);
            item.setSortOrder(sortOrder++);
            mergeOrderItemMapper.insert(item);
        }

        return order;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void submitOrder(Long id) {
        AssetMergeOrder order = this.getById(id);
        if (order == null) {
            throw new BusinessException("合并单不存在");
        }
        if (!"DRAFT".equals(order.getStatus())) {
            throw new BusinessException("只有草稿状态可以提交审核");
        }
        order.setStatus("PENDING");
        this.updateById(order);
        notificationHelper.notify("ASSET_MERGE_SUBMITTED", order.getId(), order.getOrderNo());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void approveOrder(Long id, String comment) {
        AssetMergeOrder order = this.getById(id);
        if (order == null) {
            throw new BusinessException("合并单不存在");
        }
        if (!"DRAFT".equals(order.getStatus()) && !"PENDING".equals(order.getStatus())) {
            throw new BusinessException("只有草稿或待审核状态可以审核");
        }
        order.setStatus("APPROVED");
        order.setApprovedBy(getCurrentUsername());
        order.setApprovedTime(LocalDateTime.now());
        this.updateById(order);
        notificationHelper.notify("ASSET_MERGE_APPROVED", order.getId(), order.getOrderNo(), order.getCreateBy());

        if (!order.getEffectiveDate().isAfter(LocalDate.now())) {
            log.info("合并单 {} 生效日期已到，立即执行", order.getOrderNo());
            assetChangeExecutor.executeMergeOrder(order.getId());
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void rejectOrder(Long id, String comment) {
        AssetMergeOrder order = this.getById(id);
        if (order == null) {
            throw new BusinessException("合并单不存在");
        }
        if (!"DRAFT".equals(order.getStatus()) && !"PENDING".equals(order.getStatus())) {
            throw new BusinessException("只有草稿或待审核状态可以驳回");
        }
        order.setStatus("DRAFT");
        this.updateById(order);
        notificationHelper.notify("ASSET_MERGE_REJECTED", order.getId(), order.getOrderNo(), order.getCreateBy());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void cancelOrder(Long id) {
        AssetMergeOrder order = this.getById(id);
        if (order == null) {
            throw new BusinessException("合并单不存在");
        }
        if ("EFFECTIVE".equals(order.getStatus()) || "CANCELLED".equals(order.getStatus())) {
            throw new BusinessException("已生效或已取消的单据不可取消");
        }
        order.setStatus("CANCELLED");
        this.updateById(order);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteOrder(Long id) {
        AssetMergeOrder order = this.getById(id);
        if (order == null) {
            throw new BusinessException("合并单不存在");
        }
        if (!"DRAFT".equals(order.getStatus())) {
            throw new BusinessException("只有草稿状态可以删除");
        }
        LambdaQueryWrapper<AssetMergeOrderItem> wrapper = new LambdaQueryWrapper<AssetMergeOrderItem>();
        wrapper.eq(AssetMergeOrderItem::getOrderId, id);
        mergeOrderItemMapper.delete(wrapper);
        this.removeById(id);
    }

    @Override
    public PageResult<AssetMergeOrder> pageOrders(Long floorId, String status, int pageNum, int pageSize) {
        LambdaQueryWrapper<AssetMergeOrder> wrapper = new LambdaQueryWrapper<AssetMergeOrder>();
        if (floorId != null) {
            wrapper.eq(AssetMergeOrder::getFloorId, floorId);
        }
        if (status != null && !status.isEmpty()) {
            wrapper.eq(AssetMergeOrder::getStatus, status);
        }
        wrapper.orderByDesc(AssetMergeOrder::getCreateTime);
        IPage<AssetMergeOrder> page = this.page(new Page<AssetMergeOrder>(pageNum, pageSize), wrapper);
        return PageResult.of(page);
    }

    @Override
    public AssetMergeOrder getDetail(Long id) {
        AssetMergeOrder order = this.getById(id);
        if (order == null) {
            return null;
        }
        LambdaQueryWrapper<AssetMergeOrderItem> wrapper = new LambdaQueryWrapper<AssetMergeOrderItem>();
        wrapper.eq(AssetMergeOrderItem::getOrderId, id);
        wrapper.orderByAsc(AssetMergeOrderItem::getSortOrder);
        order.setItems(mergeOrderItemMapper.selectList(wrapper));
        return order;
    }

    private String generateOrderNo() {
        String prefix = "HB-" + LocalDate.now().format(DATE_FMT) + "-";
        Integer maxSeq = mergeOrderMapper.selectMaxSeqByDate(prefix);
        int nextSeq = (maxSeq == null ? 0 : maxSeq) + 1;
        return prefix + String.format("%03d", nextSeq);
    }

    private String getCurrentUsername() {
        try {
            org.springframework.security.core.Authentication auth =
                    org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication();
            return auth != null ? auth.getName() : "system";
        } catch (Exception e) {
            return "system";
        }
    }

    /**
     * 校验资产ID对应的实际类型是否与期望类型一致
     */
    private boolean checkAssetType(Long assetId, String expectedType) {
        if (assetId == null || expectedType == null) return false;
        try {
            switch (expectedType) {
                case "SHOP":
                    AssetShop shop = assetShopMapper.selectById(assetId);
                    return shop != null && shop.getDeleted() == 0;
                case "SHARED_SPACE":
                    AssetSharedSpace space = assetSharedSpaceMapper.selectById(assetId);
                    return space != null && space.getDeleted() == 0;
                case "WAREHOUSE":
                    AssetWarehouse wh = assetWarehouseMapper.selectById(assetId);
                    return wh != null && wh.getDeleted() == 0;
                case "OFFICE_SPACE":
                    AssetOfficeSpace of = assetOfficeSpaceMapper.selectById(assetId);
                    return of != null && of.getDeleted() == 0;
                default:
                    return false;
            }
        } catch (Exception e) {
            return false;
        }
    }
}
