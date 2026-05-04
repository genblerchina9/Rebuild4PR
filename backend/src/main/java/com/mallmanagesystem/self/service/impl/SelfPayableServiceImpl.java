package com.mallmanagesystem.self.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.entity.Bill;
import com.mallmanagesystem.mapper.BillMapper;
import com.mallmanagesystem.self.dto.SelfPayableQueryDTO;
import com.mallmanagesystem.self.service.ISelfPayableService;
import com.mallmanagesystem.self.vo.SelfPayableSummaryVO;
import com.mallmanagesystem.self.vo.SelfPayableVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class SelfPayableServiceImpl implements ISelfPayableService {

    private final BillMapper billMapper;

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static final DateTimeFormatter DATETIME_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private static final Map<String, String> STATUS_LABELS = new HashMap<String, String>();
    static {
        STATUS_LABELS.put("DRAFT", "草稿");
        STATUS_LABELS.put("CONFIRMED", "已确认");
        STATUS_LABELS.put("PENDING", "待付款");
        STATUS_LABELS.put("PARTIAL", "部分付款");
        STATUS_LABELS.put("PAID", "已付款");
        STATUS_LABELS.put("OVERDUE", "逾期");
    }

    @Override
    public Result<PageResult<SelfPayableVO>> page(SelfPayableQueryDTO dto) {
        LambdaQueryWrapper<Bill> wrapper = buildBaseWrapper(dto);
        wrapper.orderByDesc(Bill::getCreateTime);

        Page<Bill> page = new Page<>(dto.getPageNum(), dto.getPageSize());
        Page<Bill> result = billMapper.selectPage(page, wrapper);

        java.util.List<SelfPayableVO> vos = new ArrayList<SelfPayableVO>();
        for (Bill bill : result.getRecords()) {
            vos.add(convertToVO(bill));
        }

        return Result.success(new PageResult<SelfPayableVO>(
                vos, result.getTotal(), result.getSize(), result.getCurrent()));
    }

    @Override
    public Result<SelfPayableSummaryVO> summary() {
        LambdaQueryWrapper<Bill> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Bill::getDirection, "PAYABLE");
        wrapper.eq(Bill::getBillSource, "SELF_PURCHASE");

        java.util.List<Bill> bills = billMapper.selectList(wrapper);

        SelfPayableSummaryVO vo = new SelfPayableSummaryVO();
        BigDecimal totalPayable = BigDecimal.ZERO;
        BigDecimal totalPaid = BigDecimal.ZERO;
        BigDecimal overdueAmount = BigDecimal.ZERO;

        for (Bill bill : bills) {
            if (bill.getGrossAmount() != null) {
                totalPayable = totalPayable.add(bill.getGrossAmount());
            }
            if (bill.getPaidAmount() != null) {
                totalPaid = totalPaid.add(bill.getPaidAmount());
            }
            if ("OVERDUE".equals(bill.getStatus()) && bill.getGrossAmount() != null) {
                overdueAmount = overdueAmount.add(
                        bill.getGrossAmount().subtract(bill.getPaidAmount() != null ? bill.getPaidAmount() : BigDecimal.ZERO));
            }
        }

        vo.setTotalPayable(totalPayable);
        vo.setTotalPaid(totalPaid);
        vo.setTotalUnpaid(totalPayable.subtract(totalPaid));
        vo.setOverdueAmount(overdueAmount);

        return Result.success(vo);
    }

    @Override
    public Result<PageResult<SelfPayableVO>> aging() {
        LambdaQueryWrapper<Bill> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Bill::getDirection, "PAYABLE");
        wrapper.eq(Bill::getBillSource, "SELF_PURCHASE");
        wrapper.ne(Bill::getStatus, "PAID");
        wrapper.orderByAsc(Bill::getDueDate);

        java.util.List<Bill> bills = billMapper.selectList(wrapper);

        java.util.List<SelfPayableVO> vos = new ArrayList<SelfPayableVO>();
        for (Bill bill : bills) {
            vos.add(convertToVO(bill));
        }

        return Result.success(new PageResult<SelfPayableVO>(vos, (long) vos.size(), (long) vos.size(), 1L));
    }

    @Override
    public Result<PageResult<SelfPayableVO>> overdue() {
        LambdaQueryWrapper<Bill> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Bill::getDirection, "PAYABLE");
        wrapper.eq(Bill::getBillSource, "SELF_PURCHASE");
        wrapper.lt(Bill::getDueDate, LocalDate.now());
        wrapper.ne(Bill::getStatus, "PAID");
        wrapper.orderByAsc(Bill::getDueDate);

        java.util.List<Bill> bills = billMapper.selectList(wrapper);

        java.util.List<SelfPayableVO> vos = new ArrayList<SelfPayableVO>();
        for (Bill bill : bills) {
            vos.add(convertToVO(bill));
        }

        return Result.success(new PageResult<SelfPayableVO>(vos, (long) vos.size(), (long) vos.size(), 1L));
    }

    private LambdaQueryWrapper<Bill> buildBaseWrapper(SelfPayableQueryDTO dto) {
        LambdaQueryWrapper<Bill> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Bill::getDirection, "PAYABLE");
        wrapper.eq(Bill::getBillSource, "SELF_PURCHASE");

        if (dto.getKeyword() != null && !dto.getKeyword().trim().isEmpty()) {
            wrapper.and(w -> w.like(Bill::getFeeItemName, dto.getKeyword())
                    .or().like(Bill::getRemark, dto.getKeyword()));
        }
        if (dto.getSupplierId() != null) {
            wrapper.eq(Bill::getPartnerId, dto.getSupplierId());
        }
        if (dto.getStatus() != null && !dto.getStatus().trim().isEmpty()) {
            wrapper.eq(Bill::getStatus, dto.getStatus());
        }
        if (dto.getStartDate() != null && !dto.getStartDate().trim().isEmpty()) {
            wrapper.ge(Bill::getBillDate, LocalDate.parse(dto.getStartDate(), DATE_FMT));
        }
        if (dto.getEndDate() != null && !dto.getEndDate().trim().isEmpty()) {
            wrapper.le(Bill::getBillDate, LocalDate.parse(dto.getEndDate(), DATE_FMT));
        }
        return wrapper;
    }

    private SelfPayableVO convertToVO(Bill bill) {
        SelfPayableVO vo = new SelfPayableVO();
        BeanUtils.copyProperties(bill, vo);

        vo.setPartnerName(bill.getSignCompanyName());
        BigDecimal paid = bill.getPaidAmount() != null ? bill.getPaidAmount() : BigDecimal.ZERO;
        BigDecimal gross = bill.getGrossAmount() != null ? bill.getGrossAmount() : BigDecimal.ZERO;
        vo.setUnpaidAmount(gross.subtract(paid));
        vo.setStatusLabel(STATUS_LABELS.get(bill.getStatus()));

        if (bill.getBillDate() != null) {
            vo.setBillDate(bill.getBillDate().format(DATE_FMT));
        }
        if (bill.getDueDate() != null) {
            vo.setDueDate(bill.getDueDate().format(DATE_FMT));
        }
        if (bill.getCreateTime() != null) {
            vo.setCreateTime(bill.getCreateTime().format(DATETIME_FMT));
        }
        return vo;
    }
}
