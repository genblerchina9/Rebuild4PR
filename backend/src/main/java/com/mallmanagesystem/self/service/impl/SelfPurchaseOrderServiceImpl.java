package com.mallmanagesystem.self.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.self.dto.SelfPurchaseOrderDTO;
import com.mallmanagesystem.self.dto.SelfPurchaseOrderItemDTO;
import com.mallmanagesystem.self.dto.SelfPurchaseOrderQueryDTO;
import com.mallmanagesystem.entity.MerchantInfo;
import com.mallmanagesystem.entity.SysDept;
import com.mallmanagesystem.entity.SysOrganization;
import com.mallmanagesystem.mapper.MerchantInfoMapper;
import com.mallmanagesystem.mapper.SysDeptMapper;
import com.mallmanagesystem.mapper.SysOrganizationMapper;
import com.mallmanagesystem.self.entity.SelfPurchaseContract;
import com.mallmanagesystem.self.entity.SelfPurchaseOrder;
import com.mallmanagesystem.self.entity.SelfPurchaseOrderItem;
import com.mallmanagesystem.self.entity.SelfWarehouse;
import com.mallmanagesystem.self.mapper.SelfPurchaseContractMapper;
import com.mallmanagesystem.self.mapper.SelfPurchaseOrderItemMapper;
import com.mallmanagesystem.self.mapper.SelfPurchaseOrderMapper;
import com.mallmanagesystem.self.mapper.SelfWarehouseMapper;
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
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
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
    private static final BigDecimal HUNDRED = new BigDecimal("100");

    /** 订单状态中文标签映射 */
    private static final Map<String, String> STATUS_LABELS = new HashMap<>();
    static {
        STATUS_LABELS.put("DRAFT", "草稿");
        STATUS_LABELS.put("PENDING", "审批中");
        STATUS_LABELS.put("APPROVED", "已审批");
        STATUS_LABELS.put("REJECTED", "已驳回");
        STATUS_LABELS.put("CANCELLED", "已取消");
        STATUS_LABELS.put("PARTIAL_RECEIVED", "部分收货");
        STATUS_LABELS.put("FULLY_RECEIVED", "全部收货");
        STATUS_LABELS.put("COMPLETED", "已完成");
    }

    private final SelfPurchaseOrderItemMapper orderItemMapper;
    private final SelfPurchaseContractMapper contractMapper;
    private final MerchantInfoMapper merchantInfoMapper;
    private final SelfWarehouseMapper warehouseMapper;
    private final SysDeptMapper deptMapper;
    private final SysOrganizationMapper orgMapper;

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
        entity.setOrgId(SecurityUtils.getCurrentOrgId());
        entity.setCreateBy(SecurityUtils.getCurrentUsername());
        entity.setUpdateBy(SecurityUtils.getCurrentUsername());

        // 补充供应商名称
        if (dto.getSupplierId() != null && !StringUtils.hasText(dto.getSupplierName())) {
            MerchantInfo merchant = merchantInfoMapper.selectById(dto.getSupplierId());
            if (merchant != null) {
                entity.setSupplierName(merchant.getMerchantName());
            }
        }

        // 解析日期字段
        if (StringUtils.hasText(dto.getExpectedArrivalDate())) {
            entity.setExpectedArrivalDate(LocalDate.parse(dto.getExpectedArrivalDate(), DATE_FORMATTER));
        }
        if (StringUtils.hasText(dto.getOrderValidStart())) {
            entity.setOrderValidStart(LocalDate.parse(dto.getOrderValidStart(), DATE_FORMATTER));
        }
        if (StringUtils.hasText(dto.getOrderValidEnd())) {
            entity.setOrderValidEnd(LocalDate.parse(dto.getOrderValidEnd(), DATE_FORMATTER));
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

        // 补充供应商名称
        if (dto.getSupplierId() != null && !StringUtils.hasText(dto.getSupplierName())) {
            MerchantInfo merchant = merchantInfoMapper.selectById(dto.getSupplierId());
            if (merchant != null) {
                entity.setSupplierName(merchant.getMerchantName());
            }
        }

        // 解析日期字段
        if (StringUtils.hasText(dto.getExpectedArrivalDate())) {
            entity.setExpectedArrivalDate(LocalDate.parse(dto.getExpectedArrivalDate(), DATE_FORMATTER));
        }
        if (StringUtils.hasText(dto.getOrderValidStart())) {
            entity.setOrderValidStart(LocalDate.parse(dto.getOrderValidStart(), DATE_FORMATTER));
        }
        if (StringUtils.hasText(dto.getOrderValidEnd())) {
            entity.setOrderValidEnd(LocalDate.parse(dto.getOrderValidEnd(), DATE_FORMATTER));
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
        if (dto.getDeptId() != null) {
            wrapper.eq(SelfPurchaseOrder::getDeptId, dto.getDeptId());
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
        entity.setStatus("PENDING");
        entity.setUpdateBy(SecurityUtils.getCurrentUsername());
        baseMapper.updateById(entity);
        return Result.success();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<Void> approve(Long id) {
        SelfPurchaseOrder existing = baseMapper.selectById(id);
        if (existing == null) {
            return Result.error("采购订单不存在");
        }
        if (!"PENDING".equals(existing.getStatus())) {
            return Result.error("仅待审核状态可审批");
        }

        SelfPurchaseOrder entity = new SelfPurchaseOrder();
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
    public Result<Void> reject(Long id) {
        SelfPurchaseOrder existing = baseMapper.selectById(id);
        if (existing == null) {
            return Result.error("采购订单不存在");
        }
        if (!"PENDING".equals(existing.getStatus())) {
            return Result.error("仅待审核状态可驳回");
        }

        SelfPurchaseOrder entity = new SelfPurchaseOrder();
        entity.setId(id);
        entity.setStatus("REJECTED");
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
            order.setTotalTaxAmount(BigDecimal.ZERO);
            order.setTotalNetAmount(BigDecimal.ZERO);
            order.setTotalRetailAmount(BigDecimal.ZERO);
            order.setTotalQty(0);
            return;
        }

        BigDecimal totalAmount = BigDecimal.ZERO;
        BigDecimal totalTaxAmount = BigDecimal.ZERO;
        BigDecimal totalNetAmount = BigDecimal.ZERO;
        BigDecimal totalRetailAmount = BigDecimal.ZERO;
        int totalQty = 0;

        for (SelfPurchaseOrderItemDTO itemDTO : items) {
            BigDecimal qty = new BigDecimal(itemDTO.getQty());
            BigDecimal conversionRate = itemDTO.getConversionRate() != null
                    ? itemDTO.getConversionRate() : BigDecimal.ONE;
            BigDecimal baseQty = qty.multiply(conversionRate);
            BigDecimal taxInclusivePrice = itemDTO.getTaxInclusivePrice() != null
                    ? itemDTO.getTaxInclusivePrice() : BigDecimal.ZERO;
            // 金额 = 基本数量 × 单价
            BigDecimal grossAmount = baseQty.multiply(taxInclusivePrice).setScale(2, RoundingMode.HALF_UP);
            BigDecimal taxRate = itemDTO.getTaxRate() != null ? itemDTO.getTaxRate() : BigDecimal.ZERO;
            BigDecimal taxRateFactor = taxRate.divide(HUNDRED, 4, RoundingMode.HALF_UP);
            BigDecimal netAmount = grossAmount.divide(BigDecimal.ONE.add(taxRateFactor), 2, RoundingMode.HALF_UP);
            BigDecimal taxAmount = grossAmount.subtract(netAmount);

            // 零售金额 = 基本数量 × 零售价
            BigDecimal retailPrice = itemDTO.getRetailPrice() != null ? itemDTO.getRetailPrice() : BigDecimal.ZERO;
            BigDecimal retailAmount = baseQty.multiply(retailPrice).setScale(2, RoundingMode.HALF_UP);

            totalAmount = totalAmount.add(grossAmount);
            totalTaxAmount = totalTaxAmount.add(taxAmount);
            totalNetAmount = totalNetAmount.add(netAmount);
            totalRetailAmount = totalRetailAmount.add(retailAmount);
            totalQty += itemDTO.getQty();
        }

        order.setTotalAmount(totalAmount.setScale(2, RoundingMode.HALF_UP));
        order.setTotalTaxAmount(totalTaxAmount.setScale(2, RoundingMode.HALF_UP));
        order.setTotalNetAmount(totalNetAmount.setScale(2, RoundingMode.HALF_UP));
        order.setTotalRetailAmount(totalRetailAmount.setScale(2, RoundingMode.HALF_UP));
        order.setTotalQty(totalQty);
    }

    /**
     * 构建订单明细实体
     */
    private SelfPurchaseOrderItem buildOrderItem(Long orderId, SelfPurchaseOrderItemDTO itemDTO) {
        SelfPurchaseOrderItem item = new SelfPurchaseOrderItem();
        item.setOrderId(orderId);
        item.setSkuId(itemDTO.getSkuId());
        item.setProductCode(itemDTO.getProductCode());
        item.setRetailPrice(itemDTO.getRetailPrice());
        item.setPurchaseUom(itemDTO.getPurchaseUom());
        item.setConversionRate(itemDTO.getConversionRate());
        item.setBaseQty(itemDTO.getBaseQty());
        item.setIsGift(itemDTO.getIsGift());
        item.setSkuCode(itemDTO.getSkuCode());
        item.setSkuName(itemDTO.getSkuName());
        item.setSpecValues(itemDTO.getSpecValues());
        item.setQty(itemDTO.getQty());
        item.setTaxInclusivePrice(itemDTO.getTaxInclusivePrice());
        item.setTaxRate(itemDTO.getTaxRate());

        // 反向拆税计算
        BigDecimal qty = new BigDecimal(itemDTO.getQty());
        BigDecimal taxInclusivePrice = itemDTO.getTaxInclusivePrice() != null
                ? itemDTO.getTaxInclusivePrice() : BigDecimal.ZERO;
        BigDecimal taxRate = itemDTO.getTaxRate() != null ? itemDTO.getTaxRate() : BigDecimal.ZERO;
        BigDecimal taxRateFactor = taxRate.divide(HUNDRED, 4, RoundingMode.HALF_UP);

        BigDecimal taxExclusivePrice = taxInclusivePrice.divide(
                BigDecimal.ONE.add(taxRateFactor), 4, RoundingMode.HALF_UP);
        item.setTaxExclusivePrice(taxExclusivePrice);

        // 金额 = 基本数量 × 单价
        BigDecimal conversionRate = itemDTO.getConversionRate() != null
                ? itemDTO.getConversionRate() : BigDecimal.ONE;
        BigDecimal baseQty = qty.multiply(conversionRate);
        BigDecimal grossAmount = baseQty.multiply(taxInclusivePrice).setScale(2, RoundingMode.HALF_UP);
        BigDecimal netAmount = grossAmount.divide(BigDecimal.ONE.add(taxRateFactor), 2, RoundingMode.HALF_UP);
        BigDecimal taxAmount = grossAmount.subtract(netAmount);

        item.setGrossAmount(grossAmount);
        item.setTaxAmount(taxAmount);
        item.setNetAmount(netAmount);
        item.setReceivedQty(0);

        return item;
    }

    /**
     * 实体转 VO，并补充关联名称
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
        if (entity.getOrderValidStart() != null) {
            vo.setOrderValidStart(entity.getOrderValidStart().format(DATE_FORMATTER));
        }
        if (entity.getOrderValidEnd() != null) {
            vo.setOrderValidEnd(entity.getOrderValidEnd().format(DATE_FORMATTER));
        }
        // 创建时间格式化
        if (entity.getCreateTime() != null) {
            vo.setCreateTime(entity.getCreateTime().format(FORMATTER));
        }
        // 审核信息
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
        // 补充组织(门店)名称
        if (entity.getOrgId() != null) {
            SysOrganization org = orgMapper.selectById(entity.getOrgId());
            if (org != null) {
                vo.setOrgName(org.getOrgName());
            }
        }
        // 汇总已收货数量
        List<SelfPurchaseOrderItem> items = orderItemMapper.selectList(
                new LambdaQueryWrapper<SelfPurchaseOrderItem>()
                        .eq(SelfPurchaseOrderItem::getOrderId, entity.getId()));
        int totalReceived = 0;
        for (SelfPurchaseOrderItem item : items) {
            if (item.getReceivedQty() != null) {
                totalReceived += item.getReceivedQty();
            }
        }
        vo.setTotalReceivedQty(totalReceived);
        return vo;
    }
}
