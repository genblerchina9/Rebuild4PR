package com.mallmanagesystem.self.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.entity.Bill;
import com.mallmanagesystem.mapper.BillMapper;
import com.mallmanagesystem.self.dto.SelfPurchaseReturnDTO;
import com.mallmanagesystem.self.dto.SelfPurchaseReturnItemDTO;
import com.mallmanagesystem.self.dto.SelfPurchaseReturnQueryDTO;
import com.mallmanagesystem.self.entity.SelfPurchaseReturn;
import com.mallmanagesystem.self.entity.SelfPurchaseReturnItem;
import com.mallmanagesystem.self.entity.SelfStockBatch;
import com.mallmanagesystem.self.mapper.SelfPurchaseReturnItemMapper;
import com.mallmanagesystem.self.mapper.SelfPurchaseReturnMapper;
import com.mallmanagesystem.self.mapper.SelfStockBatchMapper;
import com.mallmanagesystem.self.entity.SelfPurchaseContract;
import com.mallmanagesystem.self.entity.SelfInbound;
import com.mallmanagesystem.self.entity.SelfInboundItem;
import com.mallmanagesystem.self.mapper.SelfInboundItemMapper;
import com.mallmanagesystem.self.mapper.SelfInboundMapper;
import com.mallmanagesystem.self.mapper.SelfPurchaseContractMapper;
import com.mallmanagesystem.mapper.MerchantProductSkuMapper;
import com.mallmanagesystem.entity.MerchantProductSku;
import com.mallmanagesystem.entity.SysDept;
import com.mallmanagesystem.entity.SysOrganization;
import com.mallmanagesystem.mapper.SysDeptMapper;
import com.mallmanagesystem.mapper.SysOrganizationMapper;
import com.mallmanagesystem.self.entity.SelfWarehouse;
import com.mallmanagesystem.self.mapper.SelfWarehouseMapper;
import com.mallmanagesystem.self.service.ISelfPurchaseReturnService;
import com.mallmanagesystem.self.service.ISelfStockService;
import com.mallmanagesystem.self.vo.SelfPurchaseReturnItemVO;
import com.mallmanagesystem.self.vo.SelfPurchaseReturnVO;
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
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 自营采购退货 Service 实现
 *
 * @author system
 * @since 2026-05-04
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SelfPurchaseReturnServiceImpl extends ServiceImpl<SelfPurchaseReturnMapper, SelfPurchaseReturn>
        implements ISelfPurchaseReturnService {

    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static final DateTimeFormatter RETURN_NO_DATE = DateTimeFormatter.ofPattern("yyyyMMdd");
    private static final BigDecimal HUNDRED = new BigDecimal("100");

    /** 退货状态中文标签映射 */
    private static final Map<String, String> STATUS_LABELS = new HashMap<>();
    static {
        STATUS_LABELS.put("DRAFT", "草稿");
        STATUS_LABELS.put("APPROVED", "已审核");
        STATUS_LABELS.put("CONFIRMED", "已确认");
        STATUS_LABELS.put("CANCELLED", "已取消");
    }

    private final SelfPurchaseReturnItemMapper returnItemMapper;
    private final SelfStockBatchMapper stockBatchMapper;
    private final ISelfStockService stockService;
    private final BillMapper billMapper;
    private final SelfPurchaseContractMapper contractMapper;
    private final MerchantProductSkuMapper skuMapper;
    private final SelfInboundItemMapper inboundItemMapper;
    private final SelfInboundMapper inboundMapper;
    private final SysOrganizationMapper orgMapper;
    private final SysDeptMapper deptMapper;
    private final SelfWarehouseMapper warehouseMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<Long> create(SelfPurchaseReturnDTO dto) {
        SelfPurchaseReturn entity = new SelfPurchaseReturn();
        BeanUtils.copyProperties(dto, entity);

        // 生成退货单号: RET + yyyyMMdd + 4位序号
        entity.setReturnNo(generateReturnNo());
        entity.setStatus("DRAFT");
        entity.setOrgId(SecurityUtils.getCurrentOrgId());
        entity.setCreateBy(SecurityUtils.getCurrentUsername());
        entity.setUpdateBy(SecurityUtils.getCurrentUsername());

        // 解析退货日期
        if (StringUtils.hasText(dto.getReturnDate())) {
            entity.setReturnDate(LocalDate.parse(dto.getReturnDate(), DATE_FORMATTER));
        }

        // 计算明细金额并汇总
        calculateTotals(entity, dto.getItems());

        baseMapper.insert(entity);

        // 插入退货单明细
        if (dto.getItems() != null && !dto.getItems().isEmpty()) {
            for (SelfPurchaseReturnItemDTO itemDTO : dto.getItems()) {
                SelfPurchaseReturnItem item = buildReturnItem(entity.getId(), itemDTO);
                returnItemMapper.insert(item);
            }
        }

        return Result.success(entity.getId());
    }

    @Override
    public Result<SelfPurchaseReturnVO> detail(Long id) {
        SelfPurchaseReturn entity = baseMapper.selectById(id);
        if (entity == null) {
            return Result.error("退货单不存在");
        }

        SelfPurchaseReturnVO vo = convertToVO(entity);

        // 查询退货单明细
        List<SelfPurchaseReturnItem> items = returnItemMapper.selectList(
                new LambdaQueryWrapper<SelfPurchaseReturnItem>()
                        .eq(SelfPurchaseReturnItem::getReturnId, id));
        List<SelfPurchaseReturnItemVO> itemVOs = new ArrayList<>();
        for (SelfPurchaseReturnItem item : items) {
            SelfPurchaseReturnItemVO itemVO = new SelfPurchaseReturnItemVO();
            BeanUtils.copyProperties(item, itemVO);
            // 回填缺失字段：通过批次号+入库单查
            SelfInboundItem inboundItem = null;
            SelfInbound inbound = null;
            // 优先用 inboundItemId 查，否则用 batchNo+skuId 从批次表查入库单
            if (item.getInboundItemId() != null) {
                inboundItem = inboundItemMapper.selectById(item.getInboundItemId());
                if (inboundItem != null && inboundItem.getInboundId() != null) {
                    inbound = inboundMapper.selectById(inboundItem.getInboundId());
                }
            }
            if (inbound == null && item.getBatchNo() != null) {
                SelfStockBatch batch = stockBatchMapper.selectOne(
                        new LambdaQueryWrapper<SelfStockBatch>()
                                .eq(SelfStockBatch::getBatchNo, item.getBatchNo())
                                .eq(SelfStockBatch::getSkuId, item.getSkuId())
                                .last("LIMIT 1"));
                if (batch != null && batch.getInboundId() != null) {
                    inbound = inboundMapper.selectById(batch.getInboundId());
                }
            }
            // 补条码
            if (itemVO.getSkuBarcode() == null) {
                if (inboundItem != null && inboundItem.getSkuBarcode() != null) {
                    itemVO.setSkuBarcode(inboundItem.getSkuBarcode());
                } else if (item.getSkuId() != null) {
                    MerchantProductSku sku = skuMapper.selectOne(
                            new LambdaQueryWrapper<MerchantProductSku>()
                                    .eq(MerchantProductSku::getProductId, item.getSkuId())
                                    .eq(MerchantProductSku::getIsDefault, 1)
                                    .last("LIMIT 1"));
                    if (sku != null) {
                        itemVO.setSkuBarcode(sku.getSkuBarcode());
                    }
                }
            }
            // 补来源入库单号、入库日期、部门名、仓库名
            if (inbound != null) {
                if (itemVO.getInboundNo() == null) {
                    itemVO.setInboundNo(inbound.getInboundNo());
                }
                if (itemVO.getInboundDate() == null && inbound.getInboundDate() != null) {
                    itemVO.setInboundDate(inbound.getInboundDate().toString());
                }
                if (itemVO.getDeptName() == null) {
                    if (inbound.getDeptName() != null) {
                        itemVO.setDeptName(inbound.getDeptName());
                    } else if (inbound.getDeptId() != null) {
                        SysDept dept = deptMapper.selectById(inbound.getDeptId());
                        if (dept != null) {
                            itemVO.setDeptName(dept.getDeptName());
                        }
                    }
                }
                if (itemVO.getWarehouseName() == null && inbound.getWarehouseId() != null) {
                    SelfWarehouse wh = warehouseMapper.selectById(inbound.getWarehouseId());
                    if (wh != null) {
                        itemVO.setWarehouseName(wh.getWarehouseName());
                    }
                }
            }
            // 补规格
            if (itemVO.getSpecValues() == null && inboundItem != null) {
                itemVO.setSpecValues(inboundItem.getSpecValues());
            }
            itemVOs.add(itemVO);
        }
        vo.setItems(itemVOs);

        return Result.success(vo);
    }

    @Override
    public Result<PageResult<SelfPurchaseReturnVO>> page(SelfPurchaseReturnQueryDTO dto) {
        Page<SelfPurchaseReturn> page = new Page<>(dto.getPageNum(), dto.getPageSize());

        LambdaQueryWrapper<SelfPurchaseReturn> wrapper = new LambdaQueryWrapper<>();
        // 关键字搜索（退货单号或供应商名称）
        if (StringUtils.hasText(dto.getKeyword())) {
            wrapper.and(w -> w
                    .like(SelfPurchaseReturn::getReturnNo, dto.getKeyword())
                    .or()
                    .like(SelfPurchaseReturn::getSupplierName, dto.getKeyword())
            );
        }
        if (dto.getSupplierId() != null) {
            wrapper.eq(SelfPurchaseReturn::getSupplierId, dto.getSupplierId());
        }
        if (StringUtils.hasText(dto.getStatus())) {
            wrapper.eq(SelfPurchaseReturn::getStatus, dto.getStatus());
        }
        // 日期范围筛选
        if (StringUtils.hasText(dto.getStartDate())) {
            wrapper.ge(SelfPurchaseReturn::getReturnDate, LocalDate.parse(dto.getStartDate(), DATE_FORMATTER));
        }
        if (StringUtils.hasText(dto.getEndDate())) {
            wrapper.le(SelfPurchaseReturn::getReturnDate, LocalDate.parse(dto.getEndDate(), DATE_FORMATTER));
        }
        wrapper.orderByDesc(SelfPurchaseReturn::getCreateTime);

        baseMapper.selectPage(page, wrapper);

        List<SelfPurchaseReturnVO> voList = page.getRecords().stream()
                .map(this::convertToVO)
                .collect(Collectors.toList());

        PageResult<SelfPurchaseReturnVO> pageResult = new PageResult<>(
                voList, page.getTotal(), page.getSize(), page.getCurrent()
        );
        return Result.success(pageResult);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<Void> confirm(Long id) {
        SelfPurchaseReturn returnEntity = baseMapper.selectById(id);
        if (returnEntity == null) {
            return Result.error("退货单不存在");
        }
        if (!"APPROVED".equals(returnEntity.getStatus())) {
            return Result.error("仅已审核状态可确认退货");
        }

        // 查询所有明细
        List<SelfPurchaseReturnItem> items = returnItemMapper.selectList(
                new LambdaQueryWrapper<SelfPurchaseReturnItem>()
                        .eq(SelfPurchaseReturnItem::getReturnId, id));

        // 校验每个退货行的批次剩余量（在执行库存扣减之前）
        for (SelfPurchaseReturnItem item : items) {
            if (item.getBatchNo() == null || item.getBatchNo().trim().isEmpty()) {
                continue; // 无批次的跳过（兼容旧数据）
            }
            List<SelfStockBatch> batchList = stockBatchMapper.selectList(
                    new LambdaQueryWrapper<SelfStockBatch>()
                            .eq(SelfStockBatch::getBatchNo, item.getBatchNo())
                            .eq(SelfStockBatch::getSkuId, item.getSkuId())
                            .eq(SelfStockBatch::getStatus, "ACTIVE")
            );
            if (batchList.isEmpty()) {
                throw new RuntimeException("批次 " + item.getBatchNo() + " 不存在或已失效");
            }
            int totalRemaining = 0;
            for (SelfStockBatch b : batchList) {
                totalRemaining += b.getRemainingQty();
            }
            if (totalRemaining < item.getQty()) {
                throw new RuntimeException("批次 " + item.getBatchNo() + " 可退数量不足，可退: "
                        + totalRemaining + "，申请: " + item.getQty());
            }
        }

        // 更新退货单状态
        SelfPurchaseReturn updateEntity = new SelfPurchaseReturn();
        updateEntity.setId(id);
        updateEntity.setStatus("CONFIRMED");
        updateEntity.setUpdateBy(SecurityUtils.getCurrentUsername());
        baseMapper.updateById(updateEntity);

        // 汇总金额（用于生成红字账单）
        BigDecimal totalGross = BigDecimal.ZERO;
        BigDecimal totalTax = BigDecimal.ZERO;
        BigDecimal totalNet = BigDecimal.ZERO;

        // 处理每个明细：减少库存
        for (SelfPurchaseReturnItem item : items) {
            // 减少库存（使用退货单的退货日期作为业务日期）
            stockService.decreaseStock(
                    returnEntity.getOrgId(),
                    returnEntity.getDeptId(),
                    returnEntity.getWarehouseId(),
                    item.getSkuId(),
                    item.getQty(),
                    item.getTaxInclusivePrice(),  // 含税单价作为单位成本
                    item.getBatchNo()
            );

            // 累加金额
            totalGross = totalGross.add(item.getGrossAmount());
            totalTax = totalTax.add(item.getTaxAmount());
            totalNet = totalNet.add(item.getNetAmount());
        }

        // 生成红字应付账单（金额为负数）
        Bill bill = new Bill();
        bill.setOrgId(returnEntity.getOrgId());
        bill.setContractId(returnEntity.getContractId());
        bill.setDeptId(returnEntity.getDeptId());
        bill.setDirection("PAYABLE");
        bill.setBillSource("SELF_PURCHASE");
        bill.setFeeSource("CONTRACT");
        bill.setPartnerId(returnEntity.getSupplierId());
        bill.setFeeType("NORMAL");
        bill.setBillDate(returnEntity.getReturnDate());
        bill.setOriginalAmount(totalGross.negate());  // 负数金额
        bill.setActualAmount(totalGross.negate());
        bill.setGrossAmount(totalGross.negate());
        bill.setTaxAmount(totalTax.negate());
        bill.setNetAmount(totalNet.negate());
        bill.setStatus("DRAFT");
        bill.setIsRefundable(0);
        bill.setPaidAmount(BigDecimal.ZERO);
        bill.setYearMonth(returnEntity.getReturnDate().format(DateTimeFormatter.ofPattern("yyyy-MM")));
        bill.setRemark("采购退货自动生成: " + returnEntity.getReturnNo());
        bill.setCreateBy(SecurityUtils.getCurrentUsername());
        bill.setUpdateBy(SecurityUtils.getCurrentUsername());
        bill.setDeleted(0);
        billMapper.insert(bill);

        return Result.success();
    }

    @Override
    public Result<Void> submit(Long id) {
        SelfPurchaseReturn entity = baseMapper.selectById(id);
        if (entity == null) {
            return Result.error("退货单不存在");
        }
        if (!"DRAFT".equals(entity.getStatus())) {
            return Result.error("仅草稿状态可提交审核");
        }
        SelfPurchaseReturn update = new SelfPurchaseReturn();
        update.setId(id);
        update.setStatus("APPROVED");
        update.setUpdateBy(SecurityUtils.getCurrentUsername());
        baseMapper.updateById(update);
        return Result.success();
    }

    @Override
    public Result<Void> cancel(Long id) {
        SelfPurchaseReturn entity = baseMapper.selectById(id);
        if (entity == null) {
            return Result.error("退货单不存在");
        }
        if (!"APPROVED".equals(entity.getStatus())) {
            return Result.error("仅已审核状态可取消");
        }
        SelfPurchaseReturn update = new SelfPurchaseReturn();
        update.setId(id);
        update.setStatus("CANCELLED");
        update.setUpdateBy(SecurityUtils.getCurrentUsername());
        baseMapper.updateById(update);
        return Result.success();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<Void> delete(Long id) {
        SelfPurchaseReturn existing = baseMapper.selectById(id);
        if (existing == null) {
            return Result.error("退货单不存在");
        }
        if (!"DRAFT".equals(existing.getStatus())) {
            return Result.error("仅草稿状态可删除");
        }

        // 先删除明细，再删除退货单
        returnItemMapper.delete(new LambdaQueryWrapper<SelfPurchaseReturnItem>()
                .eq(SelfPurchaseReturnItem::getReturnId, id));
        baseMapper.deleteById(id);
        return Result.success();
    }

    // =================== 私有辅助方法 ===================

    /**
     * 生成退货单号: RET + yyyyMMdd + 4位序号
     */
    private String generateReturnNo() {
        String datePart = LocalDate.now().format(RETURN_NO_DATE);
        String prefix = "RET" + datePart;

        // 查询当天最大编号
        LambdaQueryWrapper<SelfPurchaseReturn> wrapper = new LambdaQueryWrapper<>();
        wrapper.likeRight(SelfPurchaseReturn::getReturnNo, prefix)
                .orderByDesc(SelfPurchaseReturn::getReturnNo)
                .last("LIMIT 1");
        SelfPurchaseReturn last = baseMapper.selectOne(wrapper);

        int seq = 1;
        if (last != null && last.getReturnNo() != null) {
            String lastNo = last.getReturnNo();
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
     * 计算明细金额并汇总到退货单
     */
    private void calculateTotals(SelfPurchaseReturn returnEntity, List<SelfPurchaseReturnItemDTO> items) {
        if (items == null || items.isEmpty()) {
            returnEntity.setTotalAmount(BigDecimal.ZERO);
            returnEntity.setTotalQty(0);
            return;
        }

        BigDecimal totalAmount = BigDecimal.ZERO;
        int totalQty = 0;

        for (SelfPurchaseReturnItemDTO itemDTO : items) {
            BigDecimal qty = new BigDecimal(itemDTO.getQty());
            BigDecimal taxInclusivePrice = itemDTO.getTaxInclusivePrice() != null
                    ? itemDTO.getTaxInclusivePrice() : BigDecimal.ZERO;
            BigDecimal grossAmount = qty.multiply(taxInclusivePrice).setScale(2, RoundingMode.HALF_UP);
            BigDecimal taxRate = itemDTO.getTaxRate() != null ? itemDTO.getTaxRate() : BigDecimal.ZERO;
            BigDecimal taxRateFactor = taxRate.divide(HUNDRED, 4, RoundingMode.HALF_UP);
            BigDecimal netAmount = grossAmount.divide(BigDecimal.ONE.add(taxRateFactor), 2, RoundingMode.HALF_UP);

            totalAmount = totalAmount.add(grossAmount);
            totalQty += itemDTO.getQty();
        }

        returnEntity.setTotalAmount(totalAmount.setScale(2, RoundingMode.HALF_UP));
        returnEntity.setTotalQty(totalQty);
    }

    /**
     * 构建退货单明细实体
     */
    private SelfPurchaseReturnItem buildReturnItem(Long returnId, SelfPurchaseReturnItemDTO itemDTO) {
        SelfPurchaseReturnItem item = new SelfPurchaseReturnItem();
        item.setReturnId(returnId);
        item.setInboundItemId(itemDTO.getInboundItemId());
        item.setSkuId(itemDTO.getSkuId());
        item.setSkuCode(itemDTO.getSkuCode());
        item.setSkuName(itemDTO.getSkuName());
        item.setSpecValues(itemDTO.getSpecValues());
        item.setSkuBarcode(itemDTO.getSkuBarcode());
        item.setQty(itemDTO.getQty());
        item.setTaxInclusivePrice(itemDTO.getTaxInclusivePrice());
        item.setTaxRate(itemDTO.getTaxRate());
        item.setBatchNo(itemDTO.getBatchNo());
        item.setInboundDate(itemDTO.getInboundDate());
        item.setDeptName(itemDTO.getDeptName());
        item.setWarehouseName(itemDTO.getWarehouseName());

        // 反向拆税计算
        BigDecimal qty = new BigDecimal(itemDTO.getQty());
        BigDecimal taxInclusivePrice = itemDTO.getTaxInclusivePrice() != null
                ? itemDTO.getTaxInclusivePrice() : BigDecimal.ZERO;
        BigDecimal taxRate = itemDTO.getTaxRate() != null ? itemDTO.getTaxRate() : BigDecimal.ZERO;
        BigDecimal taxRateFactor = taxRate.divide(HUNDRED, 4, RoundingMode.HALF_UP);

        BigDecimal taxExclusivePrice = taxInclusivePrice.divide(
                BigDecimal.ONE.add(taxRateFactor), 4, RoundingMode.HALF_UP);
        item.setTaxExclusivePrice(taxExclusivePrice);

        BigDecimal grossAmount = qty.multiply(taxInclusivePrice).setScale(2, RoundingMode.HALF_UP);
        BigDecimal netAmount = grossAmount.divide(BigDecimal.ONE.add(taxRateFactor), 2, RoundingMode.HALF_UP);
        BigDecimal taxAmount = grossAmount.subtract(netAmount);

        item.setGrossAmount(grossAmount);
        item.setTaxAmount(taxAmount);
        item.setNetAmount(netAmount);

        return item;
    }

    /**
     * 实体转 VO
     */
    private SelfPurchaseReturnVO convertToVO(SelfPurchaseReturn entity) {
        SelfPurchaseReturnVO vo = new SelfPurchaseReturnVO();
        BeanUtils.copyProperties(entity, vo);
        // 状态标签
        vo.setStatusLabel(STATUS_LABELS.get(entity.getStatus()));
        // 日期格式化
        if (entity.getReturnDate() != null) {
            vo.setReturnDate(entity.getReturnDate().format(DATE_FORMATTER));
        }
        // 创建时间格式化
        if (entity.getCreateTime() != null) {
            vo.setCreateTime(entity.getCreateTime().format(FORMATTER));
        }
        // 关联合同信息
        if (entity.getContractId() != null) {
            SelfPurchaseContract contract = contractMapper.selectById(entity.getContractId());
            if (contract != null) {
                vo.setContractNo(contract.getContractNo());
            }
        }
        // 门店名称
        if (entity.getOrgId() != null) {
            SysOrganization org = orgMapper.selectById(entity.getOrgId());
            if (org != null) {
                vo.setStoreName(org.getOrgName());
            }
        }
        // 汇总明细税额
        if (entity.getId() != null) {
            List<SelfPurchaseReturnItem> items = returnItemMapper.selectList(
                    new LambdaQueryWrapper<SelfPurchaseReturnItem>()
                            .eq(SelfPurchaseReturnItem::getReturnId, entity.getId()));
            BigDecimal totalTax = BigDecimal.ZERO;
            BigDecimal totalNet = BigDecimal.ZERO;
            for (SelfPurchaseReturnItem item : items) {
                if (item.getTaxAmount() != null) totalTax = totalTax.add(item.getTaxAmount());
                if (item.getNetAmount() != null) totalNet = totalNet.add(item.getNetAmount());
            }
            vo.setTotalTaxAmount(totalTax.setScale(2, RoundingMode.HALF_UP));
            vo.setTotalNetAmount(totalNet.setScale(2, RoundingMode.HALF_UP));
        }
        return vo;
    }
}
