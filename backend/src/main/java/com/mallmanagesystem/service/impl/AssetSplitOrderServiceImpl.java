package com.mallmanagesystem.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.common.exception.BusinessException;
import com.mallmanagesystem.dto.AssetSplitOrderDTO;
import com.mallmanagesystem.entity.AssetSplitOrder;
import com.mallmanagesystem.entity.AssetSplitOrderItem;
import com.mallmanagesystem.mapper.AssetMergeOrderItemMapper;
import com.mallmanagesystem.mapper.AssetSplitOrderItemMapper;
import com.mallmanagesystem.mapper.AssetSplitOrderMapper;
import com.mallmanagesystem.notification.NotificationHelper;
import com.mallmanagesystem.service.IAssetSplitOrderService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Slf4j
@Service
@RequiredArgsConstructor
public class AssetSplitOrderServiceImpl extends ServiceImpl<AssetSplitOrderMapper, AssetSplitOrder>
        implements IAssetSplitOrderService {

    private final AssetSplitOrderMapper splitOrderMapper;
    private final AssetSplitOrderItemMapper splitOrderItemMapper;
    private final AssetMergeOrderItemMapper mergeOrderItemMapper;
    private final NotificationHelper notificationHelper;
    private final AssetChangeExecutor assetChangeExecutor;

    private static final Set<String> SPLITTABLE_TYPES = new HashSet<String>(Arrays.asList("SHOP", "SHARED_SPACE", "WAREHOUSE", "OFFICE_SPACE"));
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyyMMdd");

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AssetSplitOrder createOrder(AssetSplitOrderDTO dto) {
        if (!SPLITTABLE_TYPES.contains(dto.getSourceAssetType())) {
            throw new BusinessException("该资产类型不支持拆分");
        }

        int pendingSplit = splitOrderMapper.countPendingByAsset(dto.getSourceAssetType(), dto.getSourceAssetId());
        if (pendingSplit > 0) {
            throw new BusinessException("该资产已有未完成的拆分单");
        }

        int pendingMerge = mergeOrderItemMapper.countPendingByAssetId(dto.getSourceAssetId());
        if (pendingMerge > 0) {
            throw new BusinessException("该资产已在未完成的合并单中");
        }

        String orderNo = generateOrderNo();

        AssetSplitOrder order = new AssetSplitOrder();
        order.setOrderNo(orderNo);
        order.setSourceAssetType(dto.getSourceAssetType());
        order.setSourceAssetId(dto.getSourceAssetId());
        order.setSplitCount(dto.getItems().size());
        order.setSplitMethod(dto.getSplitMethod() != null ? dto.getSplitMethod() : "FORM");
        order.setEffectiveDate(dto.getEffectiveDate());
        order.setStatus("DRAFT");
        order.setReason(dto.getReason());
        order.setBuildingId(dto.getBuildingId());
        order.setFloorId(dto.getFloorId());
        order.setSourceSnapshot(dto.getSourceSnapshot());
        this.save(order);

        saveItems(order.getId(), dto.getItems());
        return order;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AssetSplitOrder updateOrder(AssetSplitOrderDTO dto) {
        AssetSplitOrder order = this.getById(dto.getId());
        if (order == null) {
            throw new BusinessException("拆分单不存在");
        }
        if (!"DRAFT".equals(order.getStatus())) {
            throw new BusinessException("只有草稿状态的拆分单可以修改");
        }

        order.setSplitCount(dto.getItems().size());
        order.setSplitMethod(dto.getSplitMethod());
        order.setEffectiveDate(dto.getEffectiveDate());
        order.setReason(dto.getReason());
        if (dto.getSourceSnapshot() != null) {
            order.setSourceSnapshot(dto.getSourceSnapshot());
        }
        this.updateById(order);

        LambdaQueryWrapper<AssetSplitOrderItem> deleteWrapper = new LambdaQueryWrapper<AssetSplitOrderItem>();
        deleteWrapper.eq(AssetSplitOrderItem::getOrderId, order.getId());
        splitOrderItemMapper.delete(deleteWrapper);
        saveItems(order.getId(), dto.getItems());

        return order;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void submitOrder(Long id) {
        AssetSplitOrder order = this.getById(id);
        if (order == null) {
            throw new BusinessException("拆分单不存在");
        }
        if (!"DRAFT".equals(order.getStatus())) {
            throw new BusinessException("只有草稿状态可以提交审核");
        }
        order.setStatus("PENDING");
        this.updateById(order);

        notificationHelper.notify("ASSET_SPLIT_SUBMITTED", order.getId(), order.getOrderNo());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void approveOrder(Long id, String comment) {
        AssetSplitOrder order = this.getById(id);
        if (order == null) {
            throw new BusinessException("拆分单不存在");
        }
        if (!"DRAFT".equals(order.getStatus()) && !"PENDING".equals(order.getStatus())) {
            throw new BusinessException("只有草稿或待审核状态可以审核");
        }
        order.setStatus("APPROVED");
        order.setApprovedBy(getCurrentUsername());
        order.setApprovedTime(LocalDateTime.now());
        this.updateById(order);

        notificationHelper.notify("ASSET_SPLIT_APPROVED", order.getId(), order.getOrderNo(), order.getCreateBy());

        if (!order.getEffectiveDate().isAfter(LocalDate.now())) {
            log.info("拆分单 {} 生效日期已到，立即执行", order.getOrderNo());
            assetChangeExecutor.executeSplitOrder(order.getId());
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void rejectOrder(Long id, String comment) {
        AssetSplitOrder order = this.getById(id);
        if (order == null) {
            throw new BusinessException("拆分单不存在");
        }
        if (!"DRAFT".equals(order.getStatus()) && !"PENDING".equals(order.getStatus())) {
            throw new BusinessException("只有草稿或待审核状态可以驳回");
        }
        order.setStatus("DRAFT");
        this.updateById(order);

        notificationHelper.notify("ASSET_SPLIT_REJECTED", order.getId(), order.getOrderNo(), order.getCreateBy());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void cancelOrder(Long id) {
        AssetSplitOrder order = this.getById(id);
        if (order == null) {
            throw new BusinessException("拆分单不存在");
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
        AssetSplitOrder order = this.getById(id);
        if (order == null) {
            throw new BusinessException("拆分单不存在");
        }
        if (!"DRAFT".equals(order.getStatus())) {
            throw new BusinessException("只有草稿状态可以删除");
        }
        LambdaQueryWrapper<AssetSplitOrderItem> wrapper = new LambdaQueryWrapper<AssetSplitOrderItem>();
        wrapper.eq(AssetSplitOrderItem::getOrderId, id);
        splitOrderItemMapper.delete(wrapper);
        this.removeById(id);
    }

    @Override
    public PageResult<AssetSplitOrder> pageOrders(Long floorId, String status, int pageNum, int pageSize) {
        LambdaQueryWrapper<AssetSplitOrder> wrapper = new LambdaQueryWrapper<AssetSplitOrder>();
        if (floorId != null) {
            wrapper.eq(AssetSplitOrder::getFloorId, floorId);
        }
        if (status != null && !status.isEmpty()) {
            wrapper.eq(AssetSplitOrder::getStatus, status);
        }
        wrapper.orderByDesc(AssetSplitOrder::getCreateTime);
        IPage<AssetSplitOrder> page = this.page(new Page<AssetSplitOrder>(pageNum, pageSize), wrapper);
        return PageResult.of(page);
    }

    @Override
    public AssetSplitOrder getDetail(Long id) {
        AssetSplitOrder order = this.getById(id);
        if (order == null) {
            return null;
        }
        LambdaQueryWrapper<AssetSplitOrderItem> wrapper = new LambdaQueryWrapper<AssetSplitOrderItem>();
        wrapper.eq(AssetSplitOrderItem::getOrderId, id);
        wrapper.orderByAsc(AssetSplitOrderItem::getSortOrder);
        order.setItems(splitOrderItemMapper.selectList(wrapper));
        return order;
    }

    private String generateOrderNo() {
        String prefix = "CF-" + LocalDate.now().format(DATE_FMT) + "-";
        Integer maxSeq = splitOrderMapper.selectMaxSeqByDate(prefix);
        int nextSeq = (maxSeq == null ? 0 : maxSeq) + 1;
        return prefix + String.format("%03d", nextSeq);
    }

    private void saveItems(Long orderId, List<AssetSplitOrderDTO.SplitItem> dtoItems) {
        int sortOrder = 0;
        for (AssetSplitOrderDTO.SplitItem item : dtoItems) {
            AssetSplitOrderItem entity = new AssetSplitOrderItem();
            entity.setOrderId(orderId);
            entity.setNewCode(item.getNewCode());
            entity.setNewName(item.getNewName());
            entity.setNewArea(item.getNewArea());
            entity.setNewRentableArea(item.getNewRentableArea());
            entity.setNewPosition(item.getNewPosition());
            entity.setSortOrder(sortOrder++);
            splitOrderItemMapper.insert(entity);
        }
    }

    @Override
    public Map<String, Object> checkAssetEligible(String assetType, Long assetId) {
        Map<String, Object> result = new HashMap<String, Object>();
        List<Map<String, Object>> conflicts = new ArrayList<Map<String, Object>>();

        List<AssetSplitOrder> pendingSplits = splitOrderMapper.selectPendingByAsset(assetType, assetId);
        for (AssetSplitOrder order : pendingSplits) {
            Map<String, Object> item = new HashMap<String, Object>();
            item.put("orderNo", order.getOrderNo());
            item.put("status", order.getStatus());
            item.put("type", "split");
            conflicts.add(item);
        }

        List<Map<String, Object>> pendingMerges = mergeOrderItemMapper.selectPendingOrderNosByAssetId(assetId);
        for (Map<String, Object> order : pendingMerges) {
            Map<String, Object> item = new HashMap<String, Object>();
            item.put("orderNo", order.get("orderNo"));
            item.put("status", order.get("status"));
            item.put("type", "merge");
            conflicts.add(item);
        }

        result.put("assetId", assetId);
        result.put("eligible", conflicts.isEmpty());
        result.put("conflicts", conflicts);
        return result;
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
}
