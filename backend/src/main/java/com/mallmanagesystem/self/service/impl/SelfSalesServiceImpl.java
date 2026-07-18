package com.mallmanagesystem.self.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.entity.SalesItem;
import com.mallmanagesystem.entity.SalesPayment;
import com.mallmanagesystem.entity.SalesRecord;
import com.mallmanagesystem.mapper.SalesItemMapper;
import com.mallmanagesystem.mapper.SalesPaymentMapper;
import com.mallmanagesystem.mapper.SalesRecordMapper;
import com.mallmanagesystem.self.dto.CostingResult;
import com.mallmanagesystem.self.dto.SelfSalesOrderItemDTO;
import com.mallmanagesystem.self.dto.SelfSalesPaymentDTO;
import com.mallmanagesystem.self.dto.SelfSalesOrderDTO;
import com.mallmanagesystem.self.dto.SelfSalesOrderQueryDTO;
import com.mallmanagesystem.self.dto.SelfSalesReturnDTO;
import com.mallmanagesystem.self.service.ISelfSalesService;
import com.mallmanagesystem.self.vo.SelfSalesOrderItemVO;
import com.mallmanagesystem.self.vo.SelfSalesPaymentVO;
import com.mallmanagesystem.self.service.ISelfStockService;
import com.mallmanagesystem.self.service.SelfCostingEngine;
import com.mallmanagesystem.self.vo.SelfSalesOrderVO;
import com.mallmanagesystem.voucher.core.model.VoucherDraftParams;
import com.mallmanagesystem.voucher.core.model.VoucherEventType;
import com.mallmanagesystem.voucher.core.service.VoucherDraftHelper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 自营销售服务实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SelfSalesServiceImpl extends ServiceImpl<SalesRecordMapper, SalesRecord>
        implements ISelfSalesService {

    private final SalesItemMapper salesItemMapper;
    private final SalesPaymentMapper salesPaymentMapper;
    private final SelfCostingEngine costingEngine;
    private final ISelfStockService stockService;
    private final VoucherDraftHelper voucherDraftHelper;

    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final DateTimeFormatter SSO_DATE = DateTimeFormatter.ofPattern("yyyyMMdd");
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    private static final Map<String, String> STATUS_LABELS = new HashMap<String, String>();
    static {
        STATUS_LABELS.put("DRAFT", "草稿");
        STATUS_LABELS.put("CONFIRMED", "已确认");
        STATUS_LABELS.put("CANCELLED", "已取消");
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<Long> create(SelfSalesOrderDTO dto) {
        log.info("Creating self-operated sales order, warehouseId: {}", dto.getWarehouseId());

        // 验证仓库ID
        if (dto.getWarehouseId() == null) {
            return Result.error("仓库ID不能为空");
        }

        // 生成交易单号
        String transactionNo = generateTransactionNo("SSO");

        // 解析交易时间
        LocalDateTime transactionTime;
        if (dto.getTransactionTime() != null && !dto.getTransactionTime().trim().isEmpty()) {
            try {
                transactionTime = LocalDateTime.parse(dto.getTransactionTime(), FORMATTER);
            } catch (Exception e) {
                log.warn("Failed to parse transactionTime: {}, using now", dto.getTransactionTime());
                transactionTime = LocalDateTime.now();
            }
        } else {
            transactionTime = LocalDateTime.now();
        }

        // 创建销售记录
        SalesRecord record = new SalesRecord();
        record.setTransactionNo(transactionNo);
        record.setBusinessType("SELF_OPERATED");
        record.setSource("MANUAL");
        record.setTerminalNo("");
        record.setTransactionTime(transactionTime);
        record.setWarehouseId(dto.getWarehouseId());
        record.setMerchantId(0L);
        record.setShopId(0L);
        record.setStatus("DRAFT");
        record.setStatusFlag(1);
        record.setDeleted(0);
        record.setRemark(dto.getRemark());

        // 计算金额
        BigDecimal originalAmount = BigDecimal.ZERO;
        BigDecimal discountAmount = BigDecimal.ZERO;
        BigDecimal totalAmount = BigDecimal.ZERO;
        BigDecimal totalQuantity = BigDecimal.ZERO;
        BigDecimal grossAmount = BigDecimal.ZERO;
        BigDecimal taxAmount = BigDecimal.ZERO;
        BigDecimal netAmount = BigDecimal.ZERO;

        // 先插入记录获取ID
        baseMapper.insert(record);

        // 处理商品明细
        int rowNo = 1;
        for (SelfSalesOrderItemDTO itemDto : dto.getItems()) {
            SalesItem item = new SalesItem();
            item.setReportId(record.getId());
            item.setOrgId(record.getOrgId());
            item.setSkuId(itemDto.getSkuId());
            item.setSkuCode(itemDto.getSkuCode());
            item.setProductName(itemDto.getProductName());
            item.setUnitPrice(itemDto.getUnitPrice());
            item.setQuantity(itemDto.getQuantity());
            item.setDiscountRate(itemDto.getDiscountRate());
            item.setTaxRate(itemDto.getTaxRate());
            item.setRowNo(rowNo++);
            item.setSalesType("OTHER");
            item.setWarehouseId(dto.getWarehouseId());

            // 计算金额
            BigDecimal subtotal = itemDto.getUnitPrice()
                    .multiply(new BigDecimal(itemDto.getQuantity()));
            BigDecimal discountMultiplier = BigDecimal.valueOf(100).subtract(itemDto.getDiscountRate())
                    .divide(BigDecimal.valueOf(100), 4, RoundingMode.HALF_UP);
            BigDecimal itemDiscount = subtotal.multiply(discountMultiplier).setScale(2, RoundingMode.HALF_UP);
            BigDecimal afterDiscount = subtotal.subtract(itemDiscount);

            item.setDiscountAmount(itemDiscount);
            item.setSubtotal(afterDiscount);

            BigDecimal taxRateVal = itemDto.getTaxRate().divide(BigDecimal.valueOf(100), 4, RoundingMode.HALF_UP);
            BigDecimal netAmt = afterDiscount.divide(BigDecimal.ONE.add(taxRateVal), 2, RoundingMode.HALF_UP);
            BigDecimal taxAmt = afterDiscount.subtract(netAmt);

            item.setGrossAmount(afterDiscount);
            item.setTaxAmount(taxAmt);
            item.setNetAmount(netAmt);

            salesItemMapper.insert(item);

            originalAmount = originalAmount.add(subtotal);
            discountAmount = discountAmount.add(itemDiscount);
            totalAmount = totalAmount.add(afterDiscount);
            totalQuantity = totalQuantity.add(new BigDecimal(itemDto.getQuantity()));
            grossAmount = grossAmount.add(afterDiscount);
            taxAmount = taxAmount.add(taxAmt);
            netAmount = netAmount.add(netAmt);
        }

        record.setOriginalAmount(originalAmount);
        record.setDiscountAmount(discountAmount);
        record.setTotalAmount(totalAmount);
        record.setTotalQuantity(totalQuantity.intValue());
        record.setGrossAmount(grossAmount);
        record.setTaxAmount(taxAmount);
        record.setNetAmount(netAmount);

        baseMapper.updateById(record);

        for (SelfSalesPaymentDTO paymentDto : dto.getPayments()) {
            SalesPayment payment = new SalesPayment();
            payment.setReportId(record.getId());
            payment.setOrgId(record.getOrgId());
            payment.setPaymentMethodCode(paymentDto.getPaymentMethodCode());
            payment.setPaymentMethodName(paymentDto.getPaymentMethodName());
            payment.setAmount(paymentDto.getAmount());
            payment.setCreateTime(LocalDateTime.now());
            salesPaymentMapper.insert(payment);
        }

        log.info("Created self-operated sales order: id={}, no={}", record.getId(), transactionNo);
        return Result.success(record.getId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<Void> update(SelfSalesOrderDTO dto) {
        log.info("Updating self-operated sales order: id={}", dto.getId());

        if (dto.getId() == null) {
            return Result.error("ID不能为空");
        }

        SalesRecord record = baseMapper.selectById(dto.getId());
        if (record == null) {
            return Result.error("销售单不存在");
        }

        if (!"DRAFT".equals(record.getStatus())) {
            return Result.error("只能修改草稿状态的销售单");
        }

        // 删除旧明细
        LambdaQueryWrapper<SalesItem> itemWrapper = new LambdaQueryWrapper<>();
        itemWrapper.eq(SalesItem::getReportId, dto.getId());
        salesItemMapper.delete(itemWrapper);

        LambdaQueryWrapper<SalesPayment> paymentWrapper = new LambdaQueryWrapper<>();
        paymentWrapper.eq(SalesPayment::getReportId, dto.getId());
        salesPaymentMapper.delete(paymentWrapper);

        // 更新主单
        record.setWarehouseId(dto.getWarehouseId());
        record.setRemark(dto.getRemark());

        if (dto.getTransactionTime() != null && !dto.getTransactionTime().trim().isEmpty()) {
            try {
                record.setTransactionTime(LocalDateTime.parse(dto.getTransactionTime(), FORMATTER));
            } catch (Exception e) {
                log.warn("Failed to parse transactionTime: {}", dto.getTransactionTime());
            }
        }

        // 重新计算金额
        BigDecimal originalAmount = BigDecimal.ZERO;
        BigDecimal discountAmount = BigDecimal.ZERO;
        BigDecimal totalAmount = BigDecimal.ZERO;
        BigDecimal totalQuantity = BigDecimal.ZERO;
        BigDecimal grossAmount = BigDecimal.ZERO;
        BigDecimal taxAmount = BigDecimal.ZERO;
        BigDecimal netAmount = BigDecimal.ZERO;

        int rowNo = 1;
        for (SelfSalesOrderItemDTO itemDto : dto.getItems()) {
            SalesItem item = new SalesItem();
            item.setReportId(record.getId());
            item.setOrgId(record.getOrgId());
            item.setSkuId(itemDto.getSkuId());
            item.setSkuCode(itemDto.getSkuCode());
            item.setProductName(itemDto.getProductName());
            item.setUnitPrice(itemDto.getUnitPrice());
            item.setQuantity(itemDto.getQuantity());
            item.setDiscountRate(itemDto.getDiscountRate());
            item.setTaxRate(itemDto.getTaxRate());
            item.setRowNo(rowNo++);
            item.setSalesType("OTHER");
            item.setWarehouseId(dto.getWarehouseId());

            BigDecimal subtotal = itemDto.getUnitPrice()
                    .multiply(new BigDecimal(itemDto.getQuantity()));
            BigDecimal itemDiscount = subtotal.multiply(
                    BigDecimal.valueOf(100).subtract(itemDto.getDiscountRate())
                            .divide(BigDecimal.valueOf(100), 4, RoundingMode.HALF_UP));
            BigDecimal afterDiscount = subtotal.subtract(itemDiscount);

            item.setDiscountAmount(itemDiscount);
            item.setSubtotal(afterDiscount);

            BigDecimal taxRateVal = itemDto.getTaxRate()
                    .divide(BigDecimal.valueOf(100), 4, RoundingMode.HALF_UP);
            BigDecimal netAmt = afterDiscount.divide(BigDecimal.ONE.add(taxRateVal), 2, RoundingMode.HALF_UP);
            BigDecimal taxAmt = afterDiscount.subtract(netAmt);

            item.setGrossAmount(afterDiscount);
            item.setTaxAmount(taxAmt);
            item.setNetAmount(netAmt);

            salesItemMapper.insert(item);

            originalAmount = originalAmount.add(subtotal);
            discountAmount = discountAmount.add(itemDiscount);
            totalAmount = totalAmount.add(afterDiscount);
            totalQuantity = totalQuantity.add(new BigDecimal(itemDto.getQuantity()));
            grossAmount = grossAmount.add(afterDiscount);
            taxAmount = taxAmount.add(taxAmt);
            netAmount = netAmount.add(netAmt);
        }

        record.setOriginalAmount(originalAmount);
        record.setDiscountAmount(discountAmount);
        record.setTotalAmount(totalAmount);
        record.setTotalQuantity(totalQuantity.intValue());
        record.setGrossAmount(grossAmount);
        record.setTaxAmount(taxAmount);
        record.setNetAmount(netAmount);

        baseMapper.updateById(record);

        for (SelfSalesPaymentDTO paymentDto : dto.getPayments()) {
            SalesPayment payment = new SalesPayment();
            payment.setReportId(record.getId());
            payment.setOrgId(record.getOrgId());
            payment.setPaymentMethodCode(paymentDto.getPaymentMethodCode());
            payment.setPaymentMethodName(paymentDto.getPaymentMethodName());
            payment.setAmount(paymentDto.getAmount());
            payment.setCreateTime(LocalDateTime.now());
            salesPaymentMapper.insert(payment);
        }

        log.info("Updated self-operated sales order: id={}", dto.getId());
        return Result.success();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<Void> delete(Long id) {
        log.info("Deleting self-operated sales order: id={}", id);

        SalesRecord record = baseMapper.selectById(id);
        if (record == null) {
            return Result.error("销售单不存在");
        }

        if (!"DRAFT".equals(record.getStatus())) {
            return Result.error("只能删除草稿状态的销售单");
        }

        // 删除明细
        LambdaQueryWrapper<SalesItem> itemWrapper = new LambdaQueryWrapper<>();
        itemWrapper.eq(SalesItem::getReportId, id);
        salesItemMapper.delete(itemWrapper);

        LambdaQueryWrapper<SalesPayment> paymentWrapper = new LambdaQueryWrapper<>();
        paymentWrapper.eq(SalesPayment::getReportId, id);
        salesPaymentMapper.delete(paymentWrapper);

        // 删除主单
        baseMapper.deleteById(id);

        log.info("Deleted self-operated sales order: id={}", id);
        return Result.success();
    }

    @Override
    public Result<SelfSalesOrderVO> detail(Long id) {
        log.info("Fetching self-operated sales order detail: id={}", id);

        SalesRecord record = baseMapper.selectById(id);
        if (record == null) {
            return Result.error("销售单不存在");
        }

        SelfSalesOrderVO vo = convertToVO(record);

        // 加载明细
        LambdaQueryWrapper<SalesItem> itemWrapper = new LambdaQueryWrapper<>();
        itemWrapper.eq(SalesItem::getReportId, id);
        List<SalesItem> items = salesItemMapper.selectList(itemWrapper);

        List<SelfSalesOrderItemVO> itemVOs = new ArrayList<SelfSalesOrderItemVO>();
        for (SalesItem si : items) {
            SelfSalesOrderItemVO itemVO = new SelfSalesOrderItemVO();
            BeanUtils.copyProperties(si, itemVO);
            itemVOs.add(itemVO);
        }
        vo.setItems(itemVOs);

        // 加载支付方式
        LambdaQueryWrapper<SalesPayment> paymentWrapper = new LambdaQueryWrapper<>();
        paymentWrapper.eq(SalesPayment::getReportId, id);
        List<SalesPayment> payments = salesPaymentMapper.selectList(paymentWrapper);

        List<SelfSalesPaymentVO> paymentVOs = new ArrayList<SelfSalesPaymentVO>();
        for (SalesPayment sp : payments) {
            SelfSalesPaymentVO paymentVO = new SelfSalesPaymentVO();
            BeanUtils.copyProperties(sp, paymentVO);
            paymentVOs.add(paymentVO);
        }
        vo.setPayments(paymentVOs);

        return Result.success(vo);
    }

    @Override
    public Result<PageResult<SelfSalesOrderVO>> page(SelfSalesOrderQueryDTO dto) {
        log.info("Querying self-operated sales orders: {}", dto);

        LambdaQueryWrapper<SalesRecord> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(SalesRecord::getBusinessType, "SELF_OPERATED");

        if (dto.getKeyword() != null && !dto.getKeyword().trim().isEmpty()) {
            wrapper.and(w -> w.like(SalesRecord::getTransactionNo, dto.getKeyword())
                    .or().like(SalesRecord::getRemark, dto.getKeyword()));
        }

        if (dto.getWarehouseId() != null) {
            wrapper.eq(SalesRecord::getWarehouseId, dto.getWarehouseId());
        }

        if (dto.getStatus() != null && !dto.getStatus().trim().isEmpty()) {
            wrapper.eq(SalesRecord::getStatus, dto.getStatus());
        }

        if (dto.getStartDate() != null && !dto.getStartDate().trim().isEmpty()) {
            try {
                LocalDateTime start = LocalDate.parse(dto.getStartDate(), DATE_FMT).atStartOfDay();
                wrapper.ge(SalesRecord::getTransactionTime, start);
            } catch (Exception e) {
                log.warn("Failed to parse startDate: {}", dto.getStartDate());
            }
        }

        if (dto.getEndDate() != null && !dto.getEndDate().trim().isEmpty()) {
            try {
                LocalDateTime end = LocalDate.parse(dto.getEndDate(), DATE_FMT).atTime(23, 59, 59);
                wrapper.le(SalesRecord::getTransactionTime, end);
            } catch (Exception e) {
                log.warn("Failed to parse endDate: {}", dto.getEndDate());
            }
        }

        wrapper.orderByDesc(SalesRecord::getCreateTime);

        Page<SalesRecord> page = new Page<>(dto.getPageNum(), dto.getPageSize());
        Page<SalesRecord> result = baseMapper.selectPage(page, wrapper);

        List<SelfSalesOrderVO> vos = new ArrayList<SelfSalesOrderVO>();
        for (SalesRecord record : result.getRecords()) {
            vos.add(convertToVO(record));
        }

        PageResult<SelfSalesOrderVO> pageResult = new PageResult<SelfSalesOrderVO>(
                vos, result.getTotal(), result.getSize(), result.getCurrent());

        return Result.success(pageResult);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<Void> confirm(Long id) {
        log.info("Confirming self-operated sales order: id={}", id);

        SalesRecord record = baseMapper.selectById(id);
        if (record == null) {
            return Result.error("销售单不存在");
        }

        if (!"DRAFT".equals(record.getStatus())) {
            return Result.error("只能确认草稿状态的销售单");
        }

        // 加载明细
        LambdaQueryWrapper<SalesItem> itemWrapper = new LambdaQueryWrapper<>();
        itemWrapper.eq(SalesItem::getReportId, id);
        List<SalesItem> items = salesItemMapper.selectList(itemWrapper);

        BigDecimal costTotalAmount = BigDecimal.ZERO;

        // 对每个商品进行成本计算和库存扣减
        for (SalesItem item : items) {
            CostingResult costingResult = costingEngine.resolveCost(
                    record.getWarehouseId(),
                    item.getSkuId(),
                    item.getQuantity()
            );

            if (costingResult.getLines() == null || costingResult.getLines().isEmpty()) {
                log.error("No stock available for skuId={}, quantity={}", item.getSkuId(), item.getQuantity());
                return Result.error("商品[" + item.getProductName() + "]库存不足");
            }

            // 设置成本信息
            CostingResult.CostingLine firstLine = costingResult.getLines().get(0);
            item.setCostAmount(firstLine.getUnitCost());
            item.setTotalCost(costingResult.getTotalCost());
            item.setCostingMethodUsed(costingResult.getCostingMethodUsed());
            item.setWarehouseId(record.getWarehouseId());

            // 扣减库存
            for (CostingResult.CostingLine line : costingResult.getLines()) {
                stockService.decreaseStock(
                        record.getOrgId(),
                        record.getDeptId(),
                        record.getWarehouseId(),
                        item.getSkuId(),
                        line.getQty(),
                        line.getUnitCost(),
                        line.getBatchNo()
                );
            }

            salesItemMapper.updateById(item);
            costTotalAmount = costTotalAmount.add(costingResult.getTotalCost());
        }

        // 设置成本和毛利
        record.setCostTotalAmount(costTotalAmount);
        record.setGrossProfit(record.getTotalAmount().subtract(costTotalAmount));
        record.setStatus("CONFIRMED");

        baseMapper.updateById(record);

        // 异步推送凭证
        voucherDraftHelper.pushDraft(VoucherEventType.SELF_SALES_CONFIRM,
                VoucherDraftParams.builder()
                        .bizId(id)
                        .bizNo(record.getTransactionNo())
                        .amount(record.getTotalAmount())
                        .build());

        voucherDraftHelper.pushDraft(VoucherEventType.SELF_COST_CARRY_FORWARD,
                VoucherDraftParams.builder()
                        .bizId(id)
                        .bizNo(record.getTransactionNo())
                        .amount(record.getCostTotalAmount())
                        .build());

        log.info("Confirmed self-operated sales order: id={}, costTotalAmount={}, grossProfit={}",
                id, costTotalAmount, record.getGrossProfit());

        return Result.success();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<Void> cancel(Long id) {
        log.info("Cancelling self-operated sales order: id={}", id);

        SalesRecord record = baseMapper.selectById(id);
        if (record == null) {
            return Result.error("销售单不存在");
        }

        if (!"DRAFT".equals(record.getStatus())) {
            return Result.error("只能取消草稿状态的销售单");
        }

        record.setStatus("CANCELLED");
        baseMapper.updateById(record);

        log.info("Cancelled self-operated sales order: id={}", id);
        return Result.success();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<Long> createReturn(SelfSalesReturnDTO dto) {
        log.info("Creating sales return: originalRecordId={}", dto.getOriginalRecordId());

        // 加载原销售单
        SalesRecord originalRecord = baseMapper.selectById(dto.getOriginalRecordId());
        if (originalRecord == null) {
            return Result.error("原销售单不存在");
        }

        if (!"CONFIRMED".equals(originalRecord.getStatus())) {
            return Result.error("只能对已确认的销售单进行退货");
        }

        if (!"SELF_OPERATED".equals(originalRecord.getBusinessType())) {
            return Result.error("只能对自营销售单进行退货");
        }

        // 加载原明细
        LambdaQueryWrapper<SalesItem> itemWrapper = new LambdaQueryWrapper<>();
        itemWrapper.eq(SalesItem::getReportId, dto.getOriginalRecordId());
        List<SalesItem> originalItems = salesItemMapper.selectList(itemWrapper);

        // 生成退货单号
        String transactionNo = generateTransactionNo("RET");

        // 创建退货记录
        SalesRecord returnRecord = new SalesRecord();
        BeanUtils.copyProperties(originalRecord, returnRecord);

        returnRecord.setId(null);
        returnRecord.setTransactionNo(transactionNo);
        returnRecord.setOriginalRecordId(dto.getOriginalRecordId());
        returnRecord.setBusinessType("SELF_OPERATED");
        returnRecord.setSource("MANUAL");
        returnRecord.setStatus("CONFIRMED");
        returnRecord.setStatusFlag(1);
        returnRecord.setDeleted(0);
        returnRecord.setRemark(dto.getRemark());
        returnRecord.setCreateTime(LocalDateTime.now());
        returnRecord.setUpdateTime(null);

        // 金额取负
        returnRecord.setOriginalAmount(originalRecord.getOriginalAmount().negate());
        returnRecord.setDiscountAmount(originalRecord.getDiscountAmount().negate());
        returnRecord.setTotalAmount(originalRecord.getTotalAmount().negate());
        returnRecord.setTotalQuantity(-originalRecord.getTotalQuantity());
        returnRecord.setGrossAmount(originalRecord.getGrossAmount().negate());
        returnRecord.setTaxAmount(originalRecord.getTaxAmount().negate());
        returnRecord.setNetAmount(originalRecord.getNetAmount().negate());
        returnRecord.setCostTotalAmount(originalRecord.getCostTotalAmount().negate());
        returnRecord.setGrossProfit(originalRecord.getGrossProfit().negate());

        baseMapper.insert(returnRecord);

        // 处理退货明细
        for (SelfSalesReturnDTO.SelfSalesReturnItemDTO returnItemDto : dto.getItems()) {
            // 查找对应的原明细
            SalesItem originalItem = null;
            for (SalesItem oi : originalItems) {
                if (oi.getSkuId().equals(returnItemDto.getSkuId())) {
                    originalItem = oi;
                    break;
                }
            }

            if (originalItem == null) {
                log.error("Original item not found for skuId={}", returnItemDto.getSkuId());
                return Result.error("找不到原销售明细: skuId=" + returnItemDto.getSkuId());
            }

            SalesItem returnItem = new SalesItem();
            BeanUtils.copyProperties(originalItem, returnItem);

            returnItem.setId(null);
            returnItem.setReportId(returnRecord.getId());
            returnItem.setQuantity(returnItemDto.getQuantity());
            returnItem.setRowNo(originalItem.getRowNo());

            // 计算退货金额（按退货数量比例）
            BigDecimal ratio = new BigDecimal(returnItemDto.getQuantity())
                    .divide(new BigDecimal(originalItem.getQuantity()), 4, RoundingMode.HALF_UP);

            returnItem.setDiscountAmount(originalItem.getDiscountAmount().multiply(ratio).setScale(2, RoundingMode.HALF_UP).negate());
            returnItem.setSubtotal(originalItem.getSubtotal().multiply(ratio).setScale(2, RoundingMode.HALF_UP).negate());
            returnItem.setGrossAmount(originalItem.getGrossAmount().multiply(ratio).setScale(2, RoundingMode.HALF_UP).negate());
            returnItem.setTaxAmount(originalItem.getTaxAmount().multiply(ratio).setScale(2, RoundingMode.HALF_UP).negate());
            returnItem.setNetAmount(originalItem.getNetAmount().multiply(ratio).setScale(2, RoundingMode.HALF_UP).negate());
            returnItem.setTotalCost(originalItem.getTotalCost().multiply(ratio).setScale(2, RoundingMode.HALF_UP).negate());

            salesItemMapper.insert(returnItem);

            // 恢复库存
            stockService.increaseStock(
                    returnRecord.getOrgId(),
                    returnRecord.getDeptId(),
                    returnRecord.getWarehouseId(),
                    returnItem.getSkuId(),
                    returnItemDto.getQuantity(),
                    originalItem.getCostAmount(),
                    originalItem.getBatchNo(),
                    null,
                    null,
                    null
            );
        }

        // 异步推送红字凭证
        voucherDraftHelper.pushDraft(VoucherEventType.SELF_SALES_CONFIRM,
                VoucherDraftParams.builder()
                        .bizId(returnRecord.getId())
                        .bizNo(returnRecord.getTransactionNo())
                        .amount(returnRecord.getTotalAmount())
                        .build());

        voucherDraftHelper.pushDraft(VoucherEventType.SELF_COST_CARRY_FORWARD,
                VoucherDraftParams.builder()
                        .bizId(returnRecord.getId())
                        .bizNo(returnRecord.getTransactionNo())
                        .amount(returnRecord.getCostTotalAmount())
                        .build());

        log.info("Created sales return: id={}, originalRecordId={}", returnRecord.getId(), dto.getOriginalRecordId());
        return Result.success(returnRecord.getId());
    }

    /**
     * 生成交易单号
     */
    private String generateTransactionNo(String prefix) {
        String dateStr = LocalDate.now().format(SSO_DATE);

        LambdaQueryWrapper<SalesRecord> wrapper = new LambdaQueryWrapper<>();
        wrapper.likeRight(SalesRecord::getTransactionNo, prefix + dateStr);
        wrapper.orderByDesc(SalesRecord::getTransactionNo);
        wrapper.last("LIMIT 1");

        SalesRecord lastRecord = baseMapper.selectOne(wrapper);

        int seq = 1;
        if (lastRecord != null && lastRecord.getTransactionNo() != null) {
            String lastNo = lastRecord.getTransactionNo();
            try {
                String seqStr = lastNo.substring(prefix.length() + 8);
                seq = Integer.parseInt(seqStr) + 1;
            } catch (Exception e) {
                log.warn("Failed to parse sequence from transactionNo: {}", lastNo);
            }
        }

        return String.format("%s%s%04d", prefix, dateStr, seq);
    }

    /**
     * 转换为VO
     */
    private SelfSalesOrderVO convertToVO(SalesRecord record) {
        SelfSalesOrderVO vo = new SelfSalesOrderVO();
        BeanUtils.copyProperties(record, vo);

        vo.setStatusLabel(STATUS_LABELS.get(record.getStatus()));

        if (record.getTransactionTime() != null) {
            vo.setTransactionTime(record.getTransactionTime().format(FORMATTER));
        }

        if (record.getCreateTime() != null) {
            vo.setCreateTime(record.getCreateTime().format(FORMATTER));
        }

        return vo;
    }
}
