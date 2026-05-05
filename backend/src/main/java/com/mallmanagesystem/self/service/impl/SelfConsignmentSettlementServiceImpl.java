package com.mallmanagesystem.self.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.entity.Bill;
import com.mallmanagesystem.joint.entity.BusinessSettlement;
import com.mallmanagesystem.joint.mapper.BusinessSettlementMapper;
import com.mallmanagesystem.mapper.BillMapper;
import com.mallmanagesystem.self.dto.SelfConsignmentSettlementDTO;
import com.mallmanagesystem.self.dto.SelfConsignmentSettlementQueryDTO;
import com.mallmanagesystem.self.service.ISelfConsignmentSettlementService;
import com.mallmanagesystem.self.vo.SelfConsignmentSettlementVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class SelfConsignmentSettlementServiceImpl extends ServiceImpl<BusinessSettlementMapper, BusinessSettlement>
        implements ISelfConsignmentSettlementService {

    private final BillMapper billMapper;

    private static final DateTimeFormatter DATETIME_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private static final Map<String, String> STATUS_LABELS = new HashMap<String, String>();
    static {
        STATUS_LABELS.put("DRAFT", "草稿");
        STATUS_LABELS.put("CONFIRMED", "已确认");
        STATUS_LABELS.put("SETTLED", "已结算");
        STATUS_LABELS.put("PAID", "已付款");
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<Long> create(SelfConsignmentSettlementDTO dto) {
        log.info("Creating consignment settlement: supplierId={}, month={}", dto.getSupplierId(), dto.getSettlementMonth());

        if (dto.getSupplierId() == null) {
            return Result.error("供应商ID不能为空");
        }
        if (dto.getSettlementMonth() == null || dto.getSettlementMonth().trim().isEmpty()) {
            return Result.error("结算月份不能为空");
        }

        BusinessSettlement settlement = new BusinessSettlement();
        settlement.setBusinessMode("CONSIGNMENT");
        settlement.setSupplierId(dto.getSupplierId());
        settlement.setSupplierName(dto.getSupplierName());
        settlement.setSettlementMonth(dto.getSettlementMonth());
        settlement.setSettlementNo(generateSettlementNo());
        settlement.setStatus("DRAFT");
        settlement.setApprovalStatus("PENDING");

        // 结算逻辑：销售数量 × 代销协议价 = 应付供应商
        BigDecimal totalQty = dto.getTotalQuantity() != null ? dto.getTotalQuantity() : BigDecimal.ZERO;
        BigDecimal agreementPrice = dto.getAgreementPrice() != null ? dto.getAgreementPrice() : BigDecimal.ZERO;
        BigDecimal payable = totalQty.multiply(agreementPrice);

        BigDecimal adjustment = dto.getAdjustmentAmount() != null ? dto.getAdjustmentAmount() : BigDecimal.ZERO;
        payable = payable.add(adjustment);

        settlement.setTotalSales(dto.getTotalSales());
        settlement.setAdjustmentAmount(adjustment);
        settlement.setPayableAmount(payable);
        settlement.setRemark(dto.getRemark());

        // Parse settlement month for dates
        settlement.setSettlementStartDate(parseMonthStart(dto.getSettlementMonth()));
        settlement.setSettlementEndDate(parseMonthEnd(dto.getSettlementMonth()));

        baseMapper.insert(settlement);

        log.info("Created consignment settlement: id={}, payableAmount={}", settlement.getId(), payable);
        return Result.success(settlement.getId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<Void> confirm(Long id) {
        log.info("Confirming consignment settlement: id={}", id);

        BusinessSettlement settlement = baseMapper.selectById(id);
        if (settlement == null) {
            return Result.error("结算单不存在");
        }
        if (!"DRAFT".equals(settlement.getStatus())) {
            return Result.error("只能确认草稿状态的结算单");
        }

        settlement.setStatus("CONFIRMED");
        baseMapper.updateById(settlement);

        // 生成应付 Bill
        Bill bill = new Bill();
        bill.setDirection("PAYABLE");
        bill.setBillSource("SELF_PURCHASE");
        bill.setPartnerId(settlement.getSupplierId());
        bill.setGrossAmount(settlement.getPayableAmount());
        bill.setNetAmount(settlement.getPayableAmount());
        bill.setTaxAmount(BigDecimal.ZERO);
        bill.setOriginalAmount(settlement.getPayableAmount());
        bill.setActualAmount(settlement.getPayableAmount());
        bill.setPaidAmount(BigDecimal.ZERO);
        bill.setStatus("PENDING");
        bill.setFeeItemName("代销月结应付");
        bill.setBillDate(LocalDate.now());
        bill.setYearMonth(settlement.getSettlementMonth());
        bill.setRemark("代销月结自动生成: " + settlement.getSettlementNo());
        bill.setDeleted(0);
        billMapper.insert(bill);

        // 回写 bill_id
        settlement.setStatus("SETTLED");
        baseMapper.updateById(settlement);

        log.info("Confirmed consignment settlement: id={}, billId={}", id, bill.getId());
        return Result.success();
    }

    @Override
    public Result<PageResult<SelfConsignmentSettlementVO>> page(SelfConsignmentSettlementQueryDTO dto) {
        LambdaQueryWrapper<BusinessSettlement> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(BusinessSettlement::getBusinessMode, "CONSIGNMENT");

        if (dto.getSupplierId() != null) {
            wrapper.eq(BusinessSettlement::getSupplierId, dto.getSupplierId());
        }
        if (dto.getSettlementMonth() != null && !dto.getSettlementMonth().trim().isEmpty()) {
            wrapper.eq(BusinessSettlement::getSettlementMonth, dto.getSettlementMonth());
        }
        if (dto.getStatus() != null && !dto.getStatus().trim().isEmpty()) {
            wrapper.eq(BusinessSettlement::getStatus, dto.getStatus());
        }
        wrapper.orderByDesc(BusinessSettlement::getCreateTime);

        Page<BusinessSettlement> page = new Page<>(dto.getPageNum(), dto.getPageSize());
        Page<BusinessSettlement> result = baseMapper.selectPage(page, wrapper);

        java.util.List<SelfConsignmentSettlementVO> vos = new ArrayList<SelfConsignmentSettlementVO>();
        for (BusinessSettlement bs : result.getRecords()) {
            vos.add(convertToVO(bs));
        }

        return Result.success(new PageResult<SelfConsignmentSettlementVO>(
                vos, result.getTotal(), result.getSize(), result.getCurrent()));
    }

    @Override
    public Result<SelfConsignmentSettlementVO> detail(Long id) {
        BusinessSettlement settlement = baseMapper.selectById(id);
        if (settlement == null) {
            return Result.error("结算单不存在");
        }
        return Result.success(convertToVO(settlement));
    }

    private String generateSettlementNo() {
        return "CS" + LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"))
                + String.format("%04d", System.currentTimeMillis() % 10000);
    }

    private LocalDate parseMonthStart(String month) {
        try {
            return LocalDate.parse(month + "-01");
        } catch (Exception e) {
            return LocalDate.now().withDayOfMonth(1);
        }
    }

    private LocalDate parseMonthEnd(String month) {
        try {
            LocalDate start = LocalDate.parse(month + "-01");
            return start.withDayOfMonth(start.lengthOfMonth());
        } catch (Exception e) {
            return LocalDate.now();
        }
    }

    private SelfConsignmentSettlementVO convertToVO(BusinessSettlement bs) {
        SelfConsignmentSettlementVO vo = new SelfConsignmentSettlementVO();
        vo.setId(bs.getId());
        vo.setSettlementNo(bs.getSettlementNo());
        vo.setSupplierId(bs.getSupplierId());
        vo.setSupplierName(bs.getSupplierName());
        vo.setSettlementMonth(bs.getSettlementMonth());
        vo.setTotalSales(bs.getTotalSales());
        vo.setPayableAmount(bs.getPayableAmount());
        vo.setAdjustmentAmount(bs.getAdjustmentAmount());
        vo.setStatus(bs.getStatus());
        vo.setStatusLabel(STATUS_LABELS.get(bs.getStatus()));
        vo.setRemark(bs.getRemark());
        vo.setCreateBy(bs.getCreateBy());
        if (bs.getCreateTime() != null) {
            vo.setCreateTime(bs.getCreateTime().format(DATETIME_FMT));
        }
        return vo;
    }
}
