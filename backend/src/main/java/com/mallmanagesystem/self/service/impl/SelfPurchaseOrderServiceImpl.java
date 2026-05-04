package com.mallmanagesystem.self.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.self.dto.SelfPurchaseOrderDTO;
import com.mallmanagesystem.self.dto.SelfPurchaseOrderItemDTO;
import com.mallmanagesystem.self.dto.SelfPurchaseOrderQueryDTO;
import com.mallmanagesystem.self.entity.SelfPurchaseContract;
import com.mallmanagesystem.self.entity.SelfPurchaseOrder;
import com.mallmanagesystem.self.entity.SelfPurchaseOrderItem;
import com.mallmanagesystem.self.mapper.SelfPurchaseContractMapper;
import com.mallmanagesystem.self.mapper.SelfPurchaseOrderItemMapper;
import com.mallmanagesystem.self.mapper.SelfPurchaseOrderMapper;
import com.mallmanagesystem.self.service.ISelfPurchaseOrderService;
import com.mallmanagesystem.self.vo.SelfPurchaseOrderItemVO;
import com.mallmanagesystem.self.vo.SelfPurchaseOrderVO;
import com.mallmanagesystem.util.SecurityUtils;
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
 * 自营采购订单 Service 实现
 *
 * @author system
 * @since 2026-05-04
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SelfPurchaseOrderServiceImpl extends ServiceImpl<SelfPurchaseOrderMapper, SelfPurchaseOrder>
        implements ISelfPurchaseOrderService {

    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static final DateTimeFormatter ORDER_NO_DATE = DateTimeFormatter.ofPattern("yyyyMMdd");

    /** 订单状态中文标签映射 */
    private static final Map<String, String> STATUS_LABELS = new HashMap<>();
    static {
        STATUS_LABELS.put("DRAFT", "草稿");
        STATUS_LABELS.put("PENDING", "审批中");
        STATUS_LABELS.put("APPROVED", "已审批");
        STATUS_LABELS.put("REJECTED", "已驳回");
        STATUS_LABELS.put("CANCELLED", "已取消");
        STATUS_LABELS.put("COMPLETED", "已完成");
    }

    private final SelfPurchaseOrderItemMapper orderItemMapper;
    private final SelfPurchaseContractMapper contractMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<Long> create(SelfPurchaseOrderDTO dto) {
        // 校验关联合同
        if (dto.getContractId() != null) {
            SelfPurchaseContract contract = contractMapper.selectById(dto.getContractId());
            if (contract == null) {
                return Result.error("关联合同不存在");
            }
            if (!"ACTIVE".equals(contract.getStatus())) {
                return Result.error("关联合同未生效");
            }
        }

        SelfPurchaseOrder entity = new SelfPurchaseOrder();
        BeanUtils.copyProperties(dto, entity);

        // 生成订单编号: POD + yyyyMMdd + 4位序号
        entity.setOrderNo(generateOrderNo());
        entity.setStatus("DRAFT");
        entity.setCreateBy(SecurityUtils.getCurrentUsername());
        entity.setUpdateBy(SecurityUtils.getCurrentUsername());

        // 解析预计到货日期
        if (StringUtils.hasText(dto.getExpectedArrivalDate())) {
            entity.setExpectedArrivalDate(LocalDate.parse(dto.getExpectedArrivalDate(), DATE_FORMATTER));
        }

        // 计算明细金额并汇总
        calculateTotals(entity, dto.getItems());

        baseMapper.insert(entity);

        // 插入订单明细
        if (dto.getItems() != null && !dto.getItems().isEmpty()) {
            for (SelfPurchaseOrderItemDTO itemDTO : dto.getItems()) {
                SelfPurchaseOrderItem item = buildOrderItem(entity.getId(), itemDTO);
                orderItemMapper.insert(item);
            }
        }

        return Result.success(entity.getId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<Void> update(SelfPurchaseOrderDTO dto) {
        if (dto.getId() == null) {
            return Result.error("订单ID不能为空");
        }
        SelfPurchaseOrder existing = baseMapper.selectById(dto.getId());
        if (existing == null) {
            return Result.error("采购订单不存在");
        }
        if (!"DRAFT".equals(existing.getStatus())) {
            return Result.error("仅草稿状态可修改");
        }

        SelfPurchaseOrder entity = new SelfPurchaseOrder();
        BeanUtils.copyProperties(dto, entity);
        entity.setUpdateBy(SecurityUtils.getCurrentUsername());

        // 解析预计到货日期
        if (StringUtils.hasText(dto.getExpectedArrivalDate())) {
            entity.setExpectedArrivalDate(LocalDate.parse(dto.getExpectedArrivalDate(), DATE_FORMATTER));
        }

        // 重新计算明细金额并汇总
        calculateTotals(entity, dto.getItems());

        baseMapper.updateById(entity);

        // 删除旧明细，插入新明细
        orderItemMapper.delete(new LambdaQueryWrapper<SelfPurchaseOrderItem>()
                .eq(SelfPurchaseOrderItem::getOrderId, dto.getId()));
        if (dto.getItems() != null && !dto.getItems().isEmpty()) {
            for (SelfPurchaseOrderItemDTO itemDTO : dto.getItems()) {
                SelfPurchaseOrderItem item = buildOrderItem(dto.getId(), itemDTO);
                orderItemMapper.insert(item);
            }
        }

        return Result.success();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<Void> delete(Long id) {
        SelfPurchaseOrder existing = baseMapper.selectById(id);
        if (existing == null) {
            return Result.error("采购订单不存在");
        }
        if (!"DRAFT".equals(existing.getStatus())) {
            return Result.error("仅草稿状态可删除");
        }

        // 先删除明细，再删除订单
        orderItemMapper.delete(new LambdaQueryWrapper<SelfPurchaseOrderItem>()
                .eq(SelfPurchaseOrderItem::getOrderId, id));
        baseMapper.deleteById(id);
        return Result.success();
    }

    @Override
    public Result<SelfPurchaseOrderVO> detail(Long id) {
        SelfPurchaseOrder entity = baseMapper.selectById(id);
        if (entity == null) {
            return Result.error("采购订单不存在");
        }

        SelfPurchaseOrderVO vo = convertToVO(entity);

        // 查询订单明细
        List<SelfPurchaseOrderItem> items = orderItemMapper.selectList(
                new LambdaQueryWrapper<SelfPurchaseOrderItem>()
                        .eq(SelfPurchaseOrderItem::getOrderId, id));
        List<SelfPurchaseOrderItemVO> itemVOs = new ArrayList<>();
        for (SelfPurchaseOrderItem item : items) {
            SelfPurchaseOrderItemVO itemVO = new SelfPurchaseOrderItemVO();
            BeanUtils.copyProperties(item, itemVO);
            itemVOs.add(itemVO);
        }
        vo.setItems(itemVOs);

        return Result.success(vo);
    }

    @Override
    public Result<PageResult<SelfPurchaseOrderVO>> page(SelfPurchaseOrderQueryDTO dto) {
        Page<SelfPurchaseOrder> page = new Page<>(dto.getPageNum(), dto.getPageSize());

        LambdaQueryWrapper<SelfPurchaseOrder> wrapper = new LambdaQueryWrapper<>();
        // 关键字搜索（订单编号或供应商名称）
        if (StringUtils.hasText(dto.getKeyword())) {
            wrapper.and(w -> w
                    .like(SelfPurchaseOrder::getOrderNo, dto.getKeyword())
                    .or()
                    .like(SelfPurchaseOrder::getSupplierName, dto.getKeyword())
            );
        }
        if (dto.getContractId() != null) {
            wrapper.eq(SelfPurchaseOrder::getContractId, dto.getContractId());
        }
        if (dto.getSupplierId() != null) {
            wrapper.eq(SelfPurchaseOrder::getSupplierId, dto.getSupplierId());
        }
        if (StringUtils.hasText(dto.getStatus())) {
            wrapper.eq(SelfPurchaseOrder::getStatus, dto.getStatus());
        }
        if (StringUtils.hasText(dto.getOrderType())) {
            wrapper.eq(SelfPurchaseOrder::getOrderType, dto.getOrderType());
        }
        wrapper.orderByDesc(SelfPurchaseOrder::getCreateTime);

        baseMapper.selectPage(page, wrapper);

        List<SelfPurchaseOrderVO> voList = page.getRecords().stream()
                .map(this::convertToVO)
                .collect(Collectors.toList());

        PageResult<SelfPurchaseOrderVO> pageResult = new PageResult<>(
                voList, page.getTotal(), page.getSize(), page.getCurrent()
        );
        return Result.success(pageResult);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<Void> submit(Long id) {
        SelfPurchaseOrder existing = baseMapper.selectById(id);
        if (existing == null) {
            return Result.error("采购订单不存在");
        }
        if (!"DRAFT".equals(existing.getStatus())) {
            return Result.error("仅草稿状态可提交");
        }

        SelfPurchaseOrder entity = new SelfPurchaseOrder();
        entity.setId(id);
        entity.setStatus("APPROVED");
        entity.setUpdateBy(SecurityUtils.getCurrentUsername());
        baseMapper.updateById(entity);
        return Result.success();
    }

    // =================== 私有辅助方法 ===================

    /**
     * 生成订单编号: POD + yyyyMMdd + 4位序号
     */
    private String generateOrderNo() {
        String datePart = LocalDate.now().format(ORDER_NO_DATE);
        String prefix = "POD" + datePart;

        // 查询当天最大编号
        LambdaQueryWrapper<SelfPurchaseOrder> wrapper = new LambdaQueryWrapper<>();
        wrapper.likeRight(SelfPurchaseOrder::getOrderNo, prefix)
                .orderByDesc(SelfPurchaseOrder::getOrderNo)
                .last("LIMIT 1");
        SelfPurchaseOrder last = baseMapper.selectOne(wrapper);

        int seq = 1;
        if (last != null && last.getOrderNo() != null) {
            String lastNo = last.getOrderNo();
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
     * 计算明细金额并汇总到订单
     */
    private void calculateTotals(SelfPurchaseOrder order, List<SelfPurchaseOrderItemDTO> items) {
        if (items == null || items.isEmpty()) {
            order.setTotalAmount(BigDecimal.ZERO);
            order.setTotalQty(0);
            return;
        }

        BigDecimal totalAmount = BigDecimal.ZERO;
        int totalQty = 0;

        for (SelfPurchaseOrderItemDTO itemDTO : items) {
            BigDecimal qty = new BigDecimal(itemDTO.getQty());
            BigDecimal grossAmount = qty.multiply(itemDTO.getUnitPrice());
            BigDecimal taxAmount = grossAmount.multiply(itemDTO.getTaxRate());
            BigDecimal netAmount = grossAmount.subtract(taxAmount);

            totalAmount = totalAmount.add(grossAmount);
            totalQty += itemDTO.getQty();
        }

        order.setTotalAmount(totalAmount);
        order.setTotalQty(totalQty);
    }

    /**
     * 构建订单明细实体
     */
    private SelfPurchaseOrderItem buildOrderItem(Long orderId, SelfPurchaseOrderItemDTO itemDTO) {
        SelfPurchaseOrderItem item = new SelfPurchaseOrderItem();
        item.setOrderId(orderId);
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
        item.setReceivedQty(0);

        return item;
    }

    /**
     * 实体转 VO
     */
    private SelfPurchaseOrderVO convertToVO(SelfPurchaseOrder entity) {
        SelfPurchaseOrderVO vo = new SelfPurchaseOrderVO();
        BeanUtils.copyProperties(entity, vo);
        // 状态标签
        vo.setStatusLabel(STATUS_LABELS.get(entity.getStatus()));
        // 日期格式化
        if (entity.getExpectedArrivalDate() != null) {
            vo.setExpectedArrivalDate(entity.getExpectedArrivalDate().format(DATE_FORMATTER));
        }
        // 创建时间格式化
        if (entity.getCreateTime() != null) {
            vo.setCreateTime(entity.getCreateTime().format(FORMATTER));
        }
        return vo;
    }
}
