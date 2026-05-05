package com.mallmanagesystem.self.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.entity.Bill;
import com.mallmanagesystem.mapper.BillMapper;
import com.mallmanagesystem.self.dto.SelfInboundDTO;
import com.mallmanagesystem.self.dto.SelfInboundItemDTO;
import com.mallmanagesystem.self.dto.SelfInboundQueryDTO;
import com.mallmanagesystem.self.entity.SelfInbound;
import com.mallmanagesystem.self.entity.SelfInboundItem;
import com.mallmanagesystem.self.entity.SelfPurchaseOrder;
import com.mallmanagesystem.self.entity.SelfPurchaseOrderItem;
import com.mallmanagesystem.self.mapper.SelfInboundItemMapper;
import com.mallmanagesystem.self.mapper.SelfInboundMapper;
import com.mallmanagesystem.self.mapper.SelfPurchaseOrderItemMapper;
import com.mallmanagesystem.self.mapper.SelfPurchaseOrderMapper;
import com.mallmanagesystem.self.service.ISelfInboundService;
import com.mallmanagesystem.self.service.ISelfStockService;
import com.mallmanagesystem.self.vo.SelfInboundItemVO;
import com.mallmanagesystem.self.vo.SelfInboundVO;
import com.mallmanagesystem.util.SecurityUtils;
import com.mallmanagesystem.voucher.core.model.VoucherDraftParams;
import com.mallmanagesystem.voucher.core.model.VoucherEventType;
import com.mallmanagesystem.voucher.core.service.VoucherDraftHelper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 自营采购入库 Service 实现
 *
 * @author system
 * @since 2026-05-04
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SelfInboundServiceImpl extends ServiceImpl<SelfInboundMapper, SelfInbound>
        implements ISelfInboundService {

    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static final DateTimeFormatter INBOUND_NO_DATE = DateTimeFormatter.ofPattern("yyyyMMdd");

    /** 入库状态中文标签映射 */
    private static final Map<String, String> STATUS_LABELS = new HashMap<>();
    static {
        STATUS_LABELS.put("DRAFT", "草稿");
        STATUS_LABELS.put("CONFIRMED", "已确认");
        STATUS_LABELS.put("CANCELLED", "已取消");
    }

    private final SelfInboundItemMapper inboundItemMapper;
    private final SelfPurchaseOrderItemMapper orderItemMapper;
    private final SelfPurchaseOrderMapper orderMapper;
    private final ISelfStockService stockService;
    private final BillMapper billMapper;
    private final VoucherDraftHelper voucherDraftHelper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<Long> create(SelfInboundDTO dto) {
        SelfInbound entity = new SelfInbound();
        BeanUtils.copyProperties(dto, entity);

        // 生成入库单号: INB + yyyyMMdd + 4位序号
        entity.setInboundNo(generateInboundNo());
        entity.setStatus("DRAFT");
        entity.setCreateBy(SecurityUtils.getCurrentUsername());
        entity.setUpdateBy(SecurityUtils.getCurrentUsername());

        // 解析入库日期
        if (StringUtils.hasText(dto.getInboundDate())) {
            entity.setInboundDate(LocalDate.parse(dto.getInboundDate(), DATE_FORMATTER));
        }

        // 计算明细金额并汇总
        calculateTotals(entity, dto.getItems());

        baseMapper.insert(entity);

        // 插入入库单明细
        if (dto.getItems() != null && !dto.getItems().isEmpty()) {
            for (SelfInboundItemDTO itemDTO : dto.getItems()) {
                SelfInboundItem item = buildInboundItem(entity.getId(), itemDTO);
                inboundItemMapper.insert(item);
            }
        }

        return Result.success(entity.getId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<Void> update(SelfInboundDTO dto) {
        if (dto.getId() == null) {
            return Result.error("入库单ID不能为空");
        }
        SelfInbound existing = baseMapper.selectById(dto.getId());
        if (existing == null) {
            return Result.error("入库单不存在");
        }
        if (!"DRAFT".equals(existing.getStatus())) {
            return Result.error("仅草稿状态可修改");
        }

        SelfInbound entity = new SelfInbound();
        BeanUtils.copyProperties(dto, entity);
        entity.setUpdateBy(SecurityUtils.getCurrentUsername());

        // 解析入库日期
        if (StringUtils.hasText(dto.getInboundDate())) {
            entity.setInboundDate(LocalDate.parse(dto.getInboundDate(), DATE_FORMATTER));
        }

        // 重新计算明细金额并汇总
        calculateTotals(entity, dto.getItems());

        baseMapper.updateById(entity);

        // 删除旧明细，插入新明细
        inboundItemMapper.delete(new LambdaQueryWrapper<SelfInboundItem>()
                .eq(SelfInboundItem::getInboundId, dto.getId()));
        if (dto.getItems() != null && !dto.getItems().isEmpty()) {
            for (SelfInboundItemDTO itemDTO : dto.getItems()) {
                SelfInboundItem item = buildInboundItem(dto.getId(), itemDTO);
                inboundItemMapper.insert(item);
            }
        }

        return Result.success();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<Void> delete(Long id) {
        SelfInbound existing = baseMapper.selectById(id);
        if (existing == null) {
            return Result.error("入库单不存在");
        }
        if (!"DRAFT".equals(existing.getStatus())) {
            return Result.error("仅草稿状态可删除");
        }

        // 先删除明细，再删除入库单
        inboundItemMapper.delete(new LambdaQueryWrapper<SelfInboundItem>()
                .eq(SelfInboundItem::getInboundId, id));
        baseMapper.deleteById(id);
        return Result.success();
    }

    @Override
    public Result<SelfInboundVO> detail(Long id) {
        SelfInbound entity = baseMapper.selectById(id);
        if (entity == null) {
            return Result.error("入库单不存在");
        }

        SelfInboundVO vo = convertToVO(entity);

        // 查询入库单明细
        List<SelfInboundItem> items = inboundItemMapper.selectList(
                new LambdaQueryWrapper<SelfInboundItem>()
                        .eq(SelfInboundItem::getInboundId, id));
        List<SelfInboundItemVO> itemVOs = new ArrayList<>();
        for (SelfInboundItem item : items) {
            SelfInboundItemVO itemVO = new SelfInboundItemVO();
            BeanUtils.copyProperties(item, itemVO);
            itemVOs.add(itemVO);
        }
        vo.setItems(itemVOs);

        return Result.success(vo);
    }

    @Override
    public Result<PageResult<SelfInboundVO>> page(SelfInboundQueryDTO dto) {
        Page<SelfInbound> page = new Page<>(dto.getPageNum(), dto.getPageSize());

        LambdaQueryWrapper<SelfInbound> wrapper = new LambdaQueryWrapper<>();
        // 关键字搜索（入库单号或供应商名称）
        if (StringUtils.hasText(dto.getKeyword())) {
            wrapper.and(w -> w
                    .like(SelfInbound::getInboundNo, dto.getKeyword())
                    .or()
                    .like(SelfInbound::getSupplierName, dto.getKeyword())
            );
        }
        if (dto.getSupplierId() != null) {
            wrapper.eq(SelfInbound::getSupplierId, dto.getSupplierId());
        }
        if (dto.getWarehouseId() != null) {
            wrapper.eq(SelfInbound::getWarehouseId, dto.getWarehouseId());
        }
        if (StringUtils.hasText(dto.getStatus())) {
            wrapper.eq(SelfInbound::getStatus, dto.getStatus());
        }
        // 日期范围筛选
        if (StringUtils.hasText(dto.getStartDate())) {
            wrapper.ge(SelfInbound::getInboundDate, LocalDate.parse(dto.getStartDate(), DATE_FORMATTER));
        }
        if (StringUtils.hasText(dto.getEndDate())) {
            wrapper.le(SelfInbound::getInboundDate, LocalDate.parse(dto.getEndDate(), DATE_FORMATTER));
        }
        wrapper.orderByDesc(SelfInbound::getCreateTime);

        baseMapper.selectPage(page, wrapper);

        List<SelfInboundVO> voList = page.getRecords().stream()
                .map(this::convertToVO)
                .collect(Collectors.toList());

        PageResult<SelfInboundVO> pageResult = new PageResult<>(
                voList, page.getTotal(), page.getSize(), page.getCurrent()
        );
        return Result.success(pageResult);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<Void> confirm(Long id) {
        SelfInbound inbound = baseMapper.selectById(id);
        if (inbound == null) {
            return Result.error("入库单不存在");
        }
        if (!"DRAFT".equals(inbound.getStatus())) {
            return Result.error("仅草稿状态可确认");
        }

        // 查询所有明细
        List<SelfInboundItem> items = inboundItemMapper.selectList(
                new LambdaQueryWrapper<SelfInboundItem>()
                        .eq(SelfInboundItem::getInboundId, id));

        // 更新入库单状态
        SelfInbound updateEntity = new SelfInbound();
        updateEntity.setId(id);
        updateEntity.setStatus("CONFIRMED");
        updateEntity.setUpdateBy(SecurityUtils.getCurrentUsername());
        baseMapper.updateById(updateEntity);

        // 入库日期字符串
        String inboundDateStr = inbound.getInboundDate().format(INBOUND_NO_DATE);

        // 明细序号（用于生成批次号）
        int itemSeq = 1;

        // 汇总金额（用于生成账单）
        BigDecimal totalGross = BigDecimal.ZERO;
        BigDecimal totalTax = BigDecimal.ZERO;
        BigDecimal totalNet = BigDecimal.ZERO;

        // 处理每个明细：生成批次号、更新库存
        for (SelfInboundItem item : items) {
            // 生成批次号: INB + yyyyMMdd + 4位明细序号
            String batchNo = "INB" + inboundDateStr + String.format("%04d", itemSeq);

            // 更新明细的批次号
            SelfInboundItem updateItem = new SelfInboundItem();
            updateItem.setId(item.getId());
            updateItem.setBatchNo(batchNo);
            inboundItemMapper.updateById(updateItem);

            // 增加库存
            stockService.increaseStock(
                    inbound.getOrgId(),
                    inbound.getWarehouseId(),
                    item.getSkuId(),
                    item.getQty(),
                    item.getUnitPrice(),  // 成本价
                    batchNo,
                    inbound.getId(),
                    item.getId(),
                    inbound.getInboundDate()
            );

            // 累加金额
            totalGross = totalGross.add(item.getGrossAmount());
            totalTax = totalTax.add(item.getTaxAmount());
            totalNet = totalNet.add(item.getNetAmount());

            itemSeq++;
        }

        // 生成应付账单
        Bill bill = new Bill();
        bill.setOrgId(inbound.getOrgId());
        bill.setContractId(inbound.getContractId());
        bill.setDeptId(inbound.getDeptId());
        bill.setDirection("PAYABLE");
        bill.setBillSource("SELF_PURCHASE");
        bill.setFeeSource("CONTRACT");
        bill.setPartnerId(inbound.getSupplierId());
        bill.setFeeType("NORMAL");
        bill.setBillDate(inbound.getInboundDate());
        bill.setOriginalAmount(inbound.getTotalAmount());
        bill.setActualAmount(inbound.getTotalAmount());
        bill.setGrossAmount(totalGross);
        bill.setTaxAmount(totalTax);
        bill.setNetAmount(totalNet);
        bill.setStatus("DRAFT");
        bill.setIsRefundable(0);
        bill.setPaidAmount(BigDecimal.ZERO);
        bill.setRemark("采购入库自动生成: " + inbound.getInboundNo());
        bill.setCreateBy(SecurityUtils.getCurrentUsername());
        bill.setUpdateBy(SecurityUtils.getCurrentUsername());
        bill.setDeleted(0);
        billMapper.insert(bill);

        // 如果关联了采购订单，更新订单的已收货数量
        if (inbound.getOrderId() != null) {
            updateOrderReceivedQty(inbound.getOrderId(), items);
        }

        // 推送采购入库凭证草稿
        voucherDraftHelper.pushDraft(VoucherEventType.SELF_PURCHASE_IN,
                VoucherDraftParams.builder()
                        .bizId(inbound.getId())
                        .bizNo(inbound.getInboundNo())
                        .amount(totalGross)
                        .build());

        return Result.success();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<Void> cancel(Long id) {
        SelfInbound existing = baseMapper.selectById(id);
        if (existing == null) {
            return Result.error("入库单不存在");
        }
        if (!"CONFIRMED".equals(existing.getStatus())) {
            return Result.error("仅已确认状态可取消");
        }

        // 更新状态为已取消
        SelfInbound entity = new SelfInbound();
        entity.setId(id);
        entity.setStatus("CANCELLED");
        entity.setUpdateBy(SecurityUtils.getCurrentUsername());
        baseMapper.updateById(entity);

        return Result.success();
    }

    // =================== 私有辅助方法 ===================

    /**
     * 生成入库单号: INB + yyyyMMdd + 4位序号
     */
    private String generateInboundNo() {
        String datePart = LocalDate.now().format(INBOUND_NO_DATE);
        String prefix = "INB" + datePart;

        // 查询当天最大编号
        LambdaQueryWrapper<SelfInbound> wrapper = new LambdaQueryWrapper<>();
        wrapper.likeRight(SelfInbound::getInboundNo, prefix)
                .orderByDesc(SelfInbound::getInboundNo)
                .last("LIMIT 1");
        SelfInbound last = baseMapper.selectOne(wrapper);

        int seq = 1;
        if (last != null && last.getInboundNo() != null) {
            String lastNo = last.getInboundNo();
            String seqStr = lastNo.substring(prefix.length());
            try {
                seq = Integer.parseInt(seqStr) + 1;
            } catch (NumberFormatException e) {
                seq = 1;
            }
        }
        return prefix + String.format("%04d", seq);
    }

    /**
     * 计算明细金额并汇总到入库单
     */
    private void calculateTotals(SelfInbound inbound, List<SelfInboundItemDTO> items) {
        if (items == null || items.isEmpty()) {
            inbound.setTotalAmount(BigDecimal.ZERO);
            inbound.setTotalQty(0);
            return;
        }

        BigDecimal totalAmount = BigDecimal.ZERO;
        int totalQty = 0;

        for (SelfInboundItemDTO itemDTO : items) {
            BigDecimal qty = new BigDecimal(itemDTO.getQty());
            BigDecimal grossAmount = qty.multiply(itemDTO.getUnitPrice());
            BigDecimal taxAmount = grossAmount.multiply(itemDTO.getTaxRate());
            BigDecimal netAmount = grossAmount.subtract(taxAmount);

            totalAmount = totalAmount.add(grossAmount);
            totalQty += itemDTO.getQty();
        }

        inbound.setTotalAmount(totalAmount);
        inbound.setTotalQty(totalQty);
    }

    /**
     * 构建入库单明细实体
     */
    private SelfInboundItem buildInboundItem(Long inboundId, SelfInboundItemDTO itemDTO) {
        SelfInboundItem item = new SelfInboundItem();
        item.setInboundId(inboundId);
        item.setOrderItemId(itemDTO.getOrderItemId());
        item.setSkuId(itemDTO.getSkuId());
        item.setSkuCode(itemDTO.getSkuCode());
        item.setSkuName(itemDTO.getSkuName());
        item.setSpecValues(itemDTO.getSpecValues());
        item.setQty(itemDTO.getQty());
        item.setUnitPrice(itemDTO.getUnitPrice());
        item.setTaxRate(itemDTO.getTaxRate());

        // 计算金额
        BigDecimal qty = new BigDecimal(itemDTO.getQty());
        BigDecimal grossAmount = qty.multiply(itemDTO.getUnitPrice());
        BigDecimal taxAmount = grossAmount.multiply(itemDTO.getTaxRate());
        BigDecimal netAmount = grossAmount.subtract(taxAmount);

        item.setGrossAmount(grossAmount);
        item.setTaxAmount(taxAmount);
        item.setNetAmount(netAmount);
        item.setBatchNo(null);  // 确认时生成

        return item;
    }

    /**
     * 实体转 VO
     */
    private SelfInboundVO convertToVO(SelfInbound entity) {
        SelfInboundVO vo = new SelfInboundVO();
        BeanUtils.copyProperties(entity, vo);
        // 状态标签
        vo.setStatusLabel(STATUS_LABELS.get(entity.getStatus()));
        // 日期格式化
        if (entity.getInboundDate() != null) {
            vo.setInboundDate(entity.getInboundDate().format(DATE_FORMATTER));
        }
        // 创建时间格式化
        if (entity.getCreateTime() != null) {
            vo.setCreateTime(entity.getCreateTime().format(FORMATTER));
        }
        return vo;
    }

    /**
     * 更新采购订单的已收货数量
     */
    private void updateOrderReceivedQty(Long orderId, List<SelfInboundItem> inboundItems) {
        // 查询订单的所有明细
        List<SelfPurchaseOrderItem> orderItems = orderItemMapper.selectList(
                new LambdaQueryWrapper<SelfPurchaseOrderItem>()
                        .eq(SelfPurchaseOrderItem::getOrderId, orderId));

        // 构建订单明细ID → 明细的映射
        Map<Long, SelfPurchaseOrderItem> orderItemMap = new HashMap<>();
        for (SelfPurchaseOrderItem orderItem : orderItems) {
            orderItemMap.put(orderItem.getId(), orderItem);
        }

        // 更新每个订单明细的已收货数量
        for (SelfInboundItem inboundItem : inboundItems) {
            if (inboundItem.getOrderItemId() != null) {
                SelfPurchaseOrderItem orderItem = orderItemMap.get(inboundItem.getOrderItemId());
                if (orderItem != null) {
                    int newReceivedQty = orderItem.getReceivedQty() + inboundItem.getQty();
                    SelfPurchaseOrderItem updateItem = new SelfPurchaseOrderItem();
                    updateItem.setId(orderItem.getId());
                    updateItem.setReceivedQty(newReceivedQty);
                    orderItemMapper.updateById(updateItem);
                }
            }
        }

        // 重新查询订单明细，检查是否全部收货
        List<SelfPurchaseOrderItem> updatedOrderItems = orderItemMapper.selectList(
                new LambdaQueryWrapper<SelfPurchaseOrderItem>()
                        .eq(SelfPurchaseOrderItem::getOrderId, orderId));

        boolean allFullyReceived = true;
        boolean hasAnyReceived = false;
        for (SelfPurchaseOrderItem orderItem : updatedOrderItems) {
            if (orderItem.getReceivedQty() < orderItem.getQty()) {
                allFullyReceived = false;
            }
            if (orderItem.getReceivedQty() > 0) {
                hasAnyReceived = true;
            }
        }

        // 更新订单状态
        String newStatus;
        if (allFullyReceived) {
            newStatus = "FULLY_RECEIVED";
        } else if (hasAnyReceived) {
            newStatus = "PARTIAL_RECEIVED";
        } else {
            newStatus = "APPROVED";  // 理论上不会走到这里
        }

        SelfPurchaseOrder updateOrder = new SelfPurchaseOrder();
        updateOrder.setId(orderId);
        updateOrder.setStatus(newStatus);
        orderMapper.updateById(updateOrder);
    }
}
