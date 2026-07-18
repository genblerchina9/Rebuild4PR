package com.mallmanagesystem.self.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.entity.Bill;
import com.mallmanagesystem.entity.SysDept;
import com.mallmanagesystem.mapper.BillMapper;
import com.mallmanagesystem.mapper.SysDeptMapper;
import com.mallmanagesystem.mapper.SysOrganizationMapper;
import com.mallmanagesystem.entity.SysOrganization;
import com.mallmanagesystem.self.dto.SelfInboundDTO;
import com.mallmanagesystem.self.dto.SelfInboundItemDTO;
import com.mallmanagesystem.self.dto.SelfInboundQueryDTO;
import com.mallmanagesystem.self.entity.SelfInbound;
import com.mallmanagesystem.self.entity.SelfInboundItem;
import com.mallmanagesystem.self.entity.SelfPurchaseOrder;
import com.mallmanagesystem.self.entity.SelfPurchaseOrderItem;
import com.mallmanagesystem.self.entity.SelfStockBatch;
import com.mallmanagesystem.self.mapper.SelfInboundItemMapper;
import com.mallmanagesystem.self.mapper.SelfInboundMapper;
import com.mallmanagesystem.self.mapper.SelfStockBatchMapper;
import com.mallmanagesystem.self.mapper.SelfPurchaseOrderItemMapper;
import com.mallmanagesystem.self.mapper.SelfPurchaseOrderMapper;
import com.mallmanagesystem.self.mapper.SelfWarehouseMapper;
import com.mallmanagesystem.self.entity.SelfWarehouse;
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
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class SelfInboundServiceImpl extends ServiceImpl<SelfInboundMapper, SelfInbound>
        implements ISelfInboundService {

    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static final DateTimeFormatter INBOUND_NO_DATE = DateTimeFormatter.ofPattern("yyyyMMdd");

    private static final BigDecimal HUNDRED = new BigDecimal("100");

    private static final Map<String, String> STATUS_LABELS = new HashMap<>();
    static {
        STATUS_LABELS.put("DRAFT", "草稿");
        STATUS_LABELS.put("APPROVED", "已审核");
        STATUS_LABELS.put("CONFIRMED", "已确认");
        STATUS_LABELS.put("CANCELLED", "已取消");
    }

    private final SelfInboundItemMapper inboundItemMapper;
    private final SelfPurchaseOrderItemMapper orderItemMapper;
    private final SelfPurchaseOrderMapper orderMapper;
    private final SelfWarehouseMapper warehouseMapper;
    private final SelfStockBatchMapper batchMapper;
    private final SysDeptMapper deptMapper;
    private final SysOrganizationMapper orgMapper;
    private final ISelfStockService stockService;
    private final BillMapper billMapper;
    private final VoucherDraftHelper voucherDraftHelper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<Long> create(SelfInboundDTO dto) {
        // 校验明细行收货数量（仅关联采购订单时校验，直接入库跳过）
        if (dto.getItems() != null && dto.getOrderId() != null) {
            for (SelfInboundItemDTO item : dto.getItems()) {
                if (item.getQty() != null && item.getOrderQty() != null && item.getOrderQty() > 0 && item.getQty() > item.getOrderQty()) {
                    return Result.error("商品【" + (item.getSkuName() != null ? item.getSkuName() : item.getSkuCode()) + "】收货数量不能超过订货数量");
                }
            }
        }

        SelfInbound entity = new SelfInbound();
        BeanUtils.copyProperties(dto, entity);

        entity.setInboundNo(generateInboundNo());
        entity.setStatus("DRAFT");
        entity.setOrgId(SecurityUtils.getCurrentOrgId());
        entity.setCreateBy(SecurityUtils.getCurrentUsername());
        entity.setUpdateBy(SecurityUtils.getCurrentUsername());

        // 补充订单编号
        if (entity.getOrderId() != null && !StringUtils.hasText(entity.getOrderNo())) {
            SelfPurchaseOrder order = orderMapper.selectById(entity.getOrderId());
            if (order != null) {
                entity.setOrderNo(order.getOrderNo());
            }
        }

        if (StringUtils.hasText(dto.getInboundDate())) {
            entity.setInboundDate(LocalDate.parse(dto.getInboundDate(), DATE_FORMATTER));
        }
        if (StringUtils.hasText(dto.getValidDateStart())) {
            entity.setValidDateStart(LocalDate.parse(dto.getValidDateStart(), DATE_FORMATTER));
        }
        if (StringUtils.hasText(dto.getValidDateEnd())) {
            entity.setValidDateEnd(LocalDate.parse(dto.getValidDateEnd(), DATE_FORMATTER));
        }

        calculateTotals(entity, dto.getItems());

        baseMapper.insert(entity);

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
        // 校验明细行收货数量（仅关联采购订单时校验，直接入库跳过）
        if (dto.getItems() != null && dto.getOrderId() != null) {
            for (SelfInboundItemDTO item : dto.getItems()) {
                if (item.getQty() != null && item.getOrderQty() != null && item.getOrderQty() > 0 && item.getQty() > item.getOrderQty()) {
                    return Result.error("商品【" + (item.getSkuName() != null ? item.getSkuName() : item.getSkuCode()) + "】收货数量不能超过订货数量");
                }
            }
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

        if (StringUtils.hasText(dto.getInboundDate())) {
            entity.setInboundDate(LocalDate.parse(dto.getInboundDate(), DATE_FORMATTER));
        }
        if (StringUtils.hasText(dto.getValidDateStart())) {
            entity.setValidDateStart(LocalDate.parse(dto.getValidDateStart(), DATE_FORMATTER));
        }
        if (StringUtils.hasText(dto.getValidDateEnd())) {
            entity.setValidDateEnd(LocalDate.parse(dto.getValidDateEnd(), DATE_FORMATTER));
        }

        calculateTotals(entity, dto.getItems());

        baseMapper.updateById(entity);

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
        if (dto.getStoreId() != null) {
            wrapper.eq(SelfInbound::getStoreId, dto.getStoreId());
        }
        if (dto.getDeptId() != null) {
            wrapper.eq(SelfInbound::getDeptId, dto.getDeptId());
        }
        if (StringUtils.hasText(dto.getOrderType())) {
            wrapper.eq(SelfInbound::getOrderType, dto.getOrderType());
        }
        if (StringUtils.hasText(dto.getStatus())) {
            wrapper.eq(SelfInbound::getStatus, dto.getStatus());
        }
        if (StringUtils.hasText(dto.getStartDate())) {
            wrapper.ge(SelfInbound::getInboundDate, LocalDate.parse(dto.getStartDate(), DATE_FORMATTER));
        }
        if (StringUtils.hasText(dto.getEndDate())) {
            wrapper.le(SelfInbound::getInboundDate, LocalDate.parse(dto.getEndDate(), DATE_FORMATTER));
        }
        // 排除冲红类型记录
        wrapper.and(w -> w.isNull(SelfInbound::getInboundType).or().eq(SelfInbound::getInboundType, "NORMAL"));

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
    public Result<Void> submit(Long id) {
        SelfInbound existing = baseMapper.selectById(id);
        if (existing == null) {
            return Result.error("入库单不存在");
        }
        if (!"DRAFT".equals(existing.getStatus())) {
            return Result.error("仅草稿状态可提交审核");
        }
        if (existing.getTotalQty() == null || existing.getTotalQty() <= 0) {
            return Result.error("入库单明细不能为空");
        }

        SelfInbound entity = new SelfInbound();
        entity.setId(id);
        entity.setStatus("APPROVED");
        entity.setUpdateBy(SecurityUtils.getCurrentUsername());
        entity.setApproveBy(SecurityUtils.getCurrentUsername());
        entity.setApproveTime(LocalDateTime.now());
        baseMapper.updateById(entity);
        return Result.success();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<Void> confirm(Long id) {
        SelfInbound inbound = baseMapper.selectById(id);
        if (inbound == null) {
            return Result.error("入库单不存在");
        }
        if (!"APPROVED".equals(inbound.getStatus())) {
            return Result.error("仅已审核状态可确认收货");
        }

        List<SelfInboundItem> items = inboundItemMapper.selectList(
                new LambdaQueryWrapper<SelfInboundItem>()
                        .eq(SelfInboundItem::getInboundId, id));

        SelfInbound updateEntity = new SelfInbound();
        updateEntity.setId(id);
        updateEntity.setStatus("CONFIRMED");
        updateEntity.setUpdateBy(SecurityUtils.getCurrentUsername());
        baseMapper.updateById(updateEntity);

        String inboundDateStr = inbound.getInboundDate().format(INBOUND_NO_DATE);
        String batchPrefix = "BAT" + inboundDateStr;

        // 查询当天最大批次号，获取全局序号
        int batchSeq = 1;
        SelfStockBatch lastBatch = batchMapper.selectOne(
                new LambdaQueryWrapper<SelfStockBatch>()
                        .likeRight(SelfStockBatch::getBatchNo, batchPrefix)
                        .orderByDesc(SelfStockBatch::getBatchNo)
                        .last("LIMIT 1")
        );
        if (lastBatch != null && lastBatch.getBatchNo() != null) {
            String lastNo = lastBatch.getBatchNo();
            String seqStr = lastNo.substring(batchPrefix.length());
            try {
                batchSeq = Integer.parseInt(seqStr) + 1;
            } catch (NumberFormatException e) {
                batchSeq = 1;
            }
        }

        BigDecimal totalGross = BigDecimal.ZERO;
        BigDecimal totalTax = BigDecimal.ZERO;
        BigDecimal totalNet = BigDecimal.ZERO;

        for (SelfInboundItem item : items) {
            String batchNo = batchPrefix + String.format("%04d", batchSeq);

            SelfInboundItem updateItem = new SelfInboundItem();
            updateItem.setId(item.getId());
            updateItem.setBatchNo(batchNo);
            inboundItemMapper.updateById(updateItem);

            stockService.increaseStock(
                    inbound.getOrgId(),
                    inbound.getDeptId(),
                    inbound.getWarehouseId(),
                    item.getSkuId(),
                    item.getQty(),
                    item.getTaxInclusivePrice() != null ? item.getTaxInclusivePrice() : item.getUnitPrice(),
                    batchNo,
                    inbound.getId(),
                    item.getId(),
                    inbound.getInboundDate(),
                    item.getIsGift() != null && item.getIsGift() == 1 ? "GIFT" : "NORMAL",
                    item.getProductionDate(),
                    item.getExpiryDate(),
                    inbound.getSupplierId(),
                    item.getTaxRate()
            );

            totalGross = totalGross.add(item.getGrossAmount() != null ? item.getGrossAmount() : BigDecimal.ZERO);
            totalTax = totalTax.add(item.getTaxAmount() != null ? item.getTaxAmount() : BigDecimal.ZERO);
            totalNet = totalNet.add(item.getNetAmount() != null ? item.getNetAmount() : BigDecimal.ZERO);
            batchSeq++;
        }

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
        if (inbound.getInboundDate() != null) {
            bill.setYearMonth(inbound.getInboundDate().format(DateTimeFormatter.ofPattern("yyyy-MM")));
        }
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

        if (inbound.getOrderId() != null) {
            updateOrderReceivedQty(inbound.getOrderId(), items);
        }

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
        if (!"APPROVED".equals(existing.getStatus())) {
            return Result.error("仅已审核状态可取消");
        }

        SelfInbound entity = new SelfInbound();
        entity.setId(id);
        entity.setStatus("CANCELLED");
        entity.setUpdateBy(SecurityUtils.getCurrentUsername());
        baseMapper.updateById(entity);
        return Result.success();
    }

    // =================== 私有辅助方法 ===================

    private String generateInboundNo() {
        String datePart = LocalDate.now().format(INBOUND_NO_DATE);
        String prefix = "INB" + datePart;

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

    private void calculateTotals(SelfInbound inbound, List<SelfInboundItemDTO> items) {
        if (items == null || items.isEmpty()) {
            inbound.setTotalAmount(BigDecimal.ZERO);
            inbound.setTotalQty(0);
            inbound.setTotalRetailAmount(BigDecimal.ZERO);
            inbound.setTotalTaxAmount(BigDecimal.ZERO);
            inbound.setTotalNetAmount(BigDecimal.ZERO);
            return;
        }

        BigDecimal totalAmount = BigDecimal.ZERO;
        BigDecimal totalRetailAmount = BigDecimal.ZERO;
        BigDecimal totalTaxAmount = BigDecimal.ZERO;
        BigDecimal totalNetAmount = BigDecimal.ZERO;
        int totalQty = 0;

        for (SelfInboundItemDTO itemDTO : items) {
            int qty = itemDTO.getQty() != null ? itemDTO.getQty() : 0;
            BigDecimal taxInclusivePrice = itemDTO.getTaxInclusivePrice();
            BigDecimal taxRate = itemDTO.getTaxRate() != null ? itemDTO.getTaxRate() : BigDecimal.ZERO;
            BigDecimal retailPrice = itemDTO.getRetailPrice();

            // 含税进价未填时，回退到 unitPrice
            if (taxInclusivePrice == null) {
                taxInclusivePrice = itemDTO.getUnitPrice() != null ? itemDTO.getUnitPrice() : BigDecimal.ZERO;
            }

            BigDecimal qtyDec = new BigDecimal(qty);
            BigDecimal grossAmount = qtyDec.multiply(taxInclusivePrice);
            BigDecimal taxRateFactor = taxRate.divide(HUNDRED, 4, RoundingMode.HALF_UP);
            BigDecimal netAmount = grossAmount.divide(BigDecimal.ONE.add(taxRateFactor), 2, RoundingMode.HALF_UP);
            BigDecimal taxAmount = grossAmount.subtract(netAmount);

            totalAmount = totalAmount.add(grossAmount);
            totalTaxAmount = totalTaxAmount.add(taxAmount);
            totalNetAmount = totalNetAmount.add(netAmount);
            totalQty += qty;

            if (retailPrice != null) {
                totalRetailAmount = totalRetailAmount.add(qtyDec.multiply(retailPrice));
            }
        }

        inbound.setTotalAmount(totalAmount);
        inbound.setTotalQty(totalQty);
        inbound.setTotalRetailAmount(totalRetailAmount);
        inbound.setTotalTaxAmount(totalTaxAmount);
        inbound.setTotalNetAmount(totalNetAmount);
    }

    private SelfInboundItem buildInboundItem(Long inboundId, SelfInboundItemDTO itemDTO) {
        SelfInboundItem item = new SelfInboundItem();
        item.setInboundId(inboundId);
        item.setOrderItemId(itemDTO.getOrderItemId());
        item.setSkuId(itemDTO.getSkuId());
        item.setSkuCode(itemDTO.getSkuCode());
        item.setSkuBarcode(itemDTO.getSkuBarcode());
        item.setSkuName(itemDTO.getSkuName());
        item.setSpecValues(itemDTO.getSpecValues());
        item.setPurchaseUom(itemDTO.getPurchaseUom());
        item.setConversionRate(itemDTO.getConversionRate());
        item.setQty(itemDTO.getQty());
        item.setOrderQty(itemDTO.getOrderQty());
        item.setOrderSubQty(itemDTO.getOrderSubQty());
        item.setReceivedSubQty(itemDTO.getReceivedSubQty());
        item.setIsGift(itemDTO.getIsGift() != null ? itemDTO.getIsGift() : 0);
        item.setTaxInclusivePrice(itemDTO.getTaxInclusivePrice());
        item.setRetailPrice(itemDTO.getRetailPrice());
        item.setTaxRate(itemDTO.getTaxRate());

        // 回退到 unitPrice
        BigDecimal taxInclusivePrice = itemDTO.getTaxInclusivePrice();
        if (taxInclusivePrice == null) {
            taxInclusivePrice = itemDTO.getUnitPrice() != null ? itemDTO.getUnitPrice() : BigDecimal.ZERO;
        }
        item.setUnitPrice(taxInclusivePrice);

        // 计算不含税价
        BigDecimal taxRate = itemDTO.getTaxRate() != null ? itemDTO.getTaxRate() : BigDecimal.ZERO;
        BigDecimal taxRateFactor = taxRate.divide(HUNDRED, 4, RoundingMode.HALF_UP);
        BigDecimal taxExclusivePrice = taxInclusivePrice.divide(
                BigDecimal.ONE.add(taxRateFactor), 4, RoundingMode.HALF_UP);
        item.setTaxExclusivePrice(taxExclusivePrice);

        // 计算金额
        BigDecimal qty = new BigDecimal(itemDTO.getQty() != null ? itemDTO.getQty() : 0);
        BigDecimal grossAmount = qty.multiply(taxInclusivePrice).setScale(2, RoundingMode.HALF_UP);
        BigDecimal netAmount = grossAmount.divide(BigDecimal.ONE.add(taxRateFactor), 2, RoundingMode.HALF_UP);
        BigDecimal taxAmount = grossAmount.subtract(netAmount);

        item.setGrossAmount(grossAmount);
        item.setTaxAmount(taxAmount);
        item.setNetAmount(netAmount);
        item.setBatchNo(null);

        return item;
    }

    private SelfInboundVO convertToVO(SelfInbound entity) {
        SelfInboundVO vo = new SelfInboundVO();
        BeanUtils.copyProperties(entity, vo);
        vo.setStatusLabel(STATUS_LABELS.get(entity.getStatus()));
        if (entity.getInboundDate() != null) {
            vo.setInboundDate(entity.getInboundDate().format(DATE_FORMATTER));
        }
        if (entity.getValidDateStart() != null) {
            vo.setValidDateStart(entity.getValidDateStart().format(DATE_FORMATTER));
        }
        if (entity.getValidDateEnd() != null) {
            vo.setValidDateEnd(entity.getValidDateEnd().format(DATE_FORMATTER));
        }
        if (entity.getCreateTime() != null) {
            vo.setCreateTime(entity.getCreateTime().format(FORMATTER));
        }
        vo.setApproveBy(entity.getApproveBy());
        if (entity.getApproveTime() != null) {
            vo.setApproveTime(entity.getApproveTime().format(FORMATTER));
        }
        // 补充库位名称
        if (entity.getWarehouseId() != null) {
            SelfWarehouse wh = warehouseMapper.selectById(entity.getWarehouseId());
            if (wh != null) {
                vo.setWarehouseName(wh.getWarehouseName());
            }
        }
        // 补充部门名称
        if (entity.getDeptId() != null) {
            SysDept dept = deptMapper.selectById(entity.getDeptId());
            if (dept != null) {
                vo.setDeptName(dept.getDeptName());
            }
        }
        // 补充门店名称
        if (entity.getStoreId() != null) {
            SysOrganization org = orgMapper.selectById(entity.getStoreId());
            if (org != null) {
                vo.setStoreName(org.getOrgName());
            }
        }
        return vo;
    }

    private void updateOrderReceivedQty(Long orderId, List<SelfInboundItem> inboundItems) {
        List<SelfPurchaseOrderItem> orderItems = orderItemMapper.selectList(
                new LambdaQueryWrapper<SelfPurchaseOrderItem>()
                        .eq(SelfPurchaseOrderItem::getOrderId, orderId));

        Map<Long, SelfPurchaseOrderItem> orderItemMap = new HashMap<>();
        for (SelfPurchaseOrderItem orderItem : orderItems) {
            orderItemMap.put(orderItem.getId(), orderItem);
        }

        for (SelfInboundItem inboundItem : inboundItems) {
            SelfPurchaseOrderItem matchedOrderItem = null;

            // 优先按 orderItemId 精确匹配
            if (inboundItem.getOrderItemId() != null) {
                matchedOrderItem = orderItemMap.get(inboundItem.getOrderItemId());
            }

            // 兜底：按 skuId 匹配第一个未完全收货的订单明细
            if (matchedOrderItem == null && inboundItem.getSkuId() != null) {
                for (SelfPurchaseOrderItem orderItem : orderItems) {
                    if (inboundItem.getSkuId().equals(orderItem.getSkuId())
                            && orderItem.getReceivedQty() < orderItem.getQty()) {
                        matchedOrderItem = orderItem;
                        break;
                    }
                }
            }

            if (matchedOrderItem != null) {
                int newReceivedQty = matchedOrderItem.getReceivedQty() + inboundItem.getQty();
                SelfPurchaseOrderItem updateItem = new SelfPurchaseOrderItem();
                updateItem.setId(matchedOrderItem.getId());
                updateItem.setReceivedQty(newReceivedQty);
                orderItemMapper.updateById(updateItem);
                // 更新内存中的值，避免同 SKU 多行时重复匹配
                matchedOrderItem.setReceivedQty(newReceivedQty);
            }
        }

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

        String newStatus;
        if (allFullyReceived) {
            newStatus = "FULLY_RECEIVED";
        } else if (hasAnyReceived) {
            newStatus = "PARTIAL_RECEIVED";
        } else {
            newStatus = "APPROVED";
        }

        SelfPurchaseOrder updateOrder = new SelfPurchaseOrder();
        updateOrder.setId(orderId);
        updateOrder.setStatus(newStatus);
        orderMapper.updateById(updateOrder);
    }
}
