package com.mallmanagesystem.self.report;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.entity.Bill;
import com.mallmanagesystem.mapper.BillMapper;
import com.mallmanagesystem.self.report.dto.R18QueryDTO;
import com.mallmanagesystem.self.report.vo.R18PayableSummaryVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class R18PayableSummaryService {

    private final BillMapper billMapper;

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    public PageResult<R18PayableSummaryVO> query(R18QueryDTO dto) {
        LambdaQueryWrapper<Bill> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Bill::getDirection, "PAYABLE");
        wrapper.eq(Bill::getBillSource, "SELF_PURCHASE");
        wrapper.eq(Bill::getDeleted, 0);

        if (dto.getSupplierId() != null) {
            wrapper.eq(Bill::getPartnerId, dto.getSupplierId());
        }
        if (dto.getStartDate() != null) {
            wrapper.ge(Bill::getBillDate, LocalDate.parse(dto.getStartDate(), DATE_FMT));
        }
        if (dto.getEndDate() != null) {
            wrapper.le(Bill::getBillDate, LocalDate.parse(dto.getEndDate(), DATE_FMT));
        }

        List<Bill> bills = billMapper.selectList(wrapper);
        LocalDate today = LocalDate.now();

        // Group by supplier (partnerId)
        Map<Long, List<Bill>> supplierMap = new HashMap<Long, List<Bill>>();
        for (Bill bill : bills) {
            Long partnerId = bill.getPartnerId();
            if (!supplierMap.containsKey(partnerId)) {
                supplierMap.put(partnerId, new ArrayList<Bill>());
            }
            supplierMap.get(partnerId).add(bill);
        }

        List<R18PayableSummaryVO> vos = new ArrayList<R18PayableSummaryVO>();
        for (Map.Entry<Long, List<Bill>> entry : supplierMap.entrySet()) {
            BigDecimal totalPayable = BigDecimal.ZERO;
            BigDecimal totalPaid = BigDecimal.ZERO;
            BigDecimal overdueAmount = BigDecimal.ZERO;
            BigDecimal aging0to30 = BigDecimal.ZERO;
            BigDecimal aging31to60 = BigDecimal.ZERO;
            BigDecimal aging61to90 = BigDecimal.ZERO;
            BigDecimal agingOver90 = BigDecimal.ZERO;
            String supplierName = null;

            for (Bill bill : entry.getValue()) {
                BigDecimal gross = bill.getGrossAmount() != null ? bill.getGrossAmount() : BigDecimal.ZERO;
                BigDecimal paid = bill.getPaidAmount() != null ? bill.getPaidAmount() : BigDecimal.ZERO;
                totalPayable = totalPayable.add(gross);
                totalPaid = totalPaid.add(paid);

                BigDecimal unpaid = gross.subtract(paid);
                if (unpaid.compareTo(BigDecimal.ZERO) > 0 && bill.getDueDate() != null) {
                    long overdueDays = ChronoUnit.DAYS.between(bill.getDueDate(), today);
                    if (overdueDays > 0) {
                        overdueAmount = overdueAmount.add(unpaid);
                        if (overdueDays <= 30) aging0to30 = aging0to30.add(unpaid);
                        else if (overdueDays <= 60) aging31to60 = aging31to60.add(unpaid);
                        else if (overdueDays <= 90) aging61to90 = aging61to90.add(unpaid);
                        else agingOver90 = agingOver90.add(unpaid);
                    }
                }

                if (bill.getSignCompanyName() != null) {
                    supplierName = bill.getSignCompanyName();
                }
            }

            R18PayableSummaryVO vo = new R18PayableSummaryVO();
            vo.setSupplierId(entry.getKey());
            vo.setSupplierName(supplierName);
            vo.setTotalPayable(totalPayable);
            vo.setTotalPaid(totalPaid);
            vo.setTotalUnpaid(totalPayable.subtract(totalPaid));
            vo.setOverdueAmount(overdueAmount);
            vo.setAging0to30(aging0to30.toPlainString());
            vo.setAging31to60(aging31to60.toPlainString());
            vo.setAging61to90(aging61to90.toPlainString());
            vo.setAgingOver90(agingOver90.toPlainString());
            vos.add(vo);
        }

        int start = (dto.getPageNum() - 1) * dto.getPageSize();
        int end = Math.min(start + dto.getPageSize(), vos.size());
        List<R18PayableSummaryVO> pageData = start < vos.size() ? vos.subList(start, end) : new ArrayList<R18PayableSummaryVO>();

        return new PageResult<>(pageData, (long) vos.size(), (long) dto.getPageSize(), (long) dto.getPageNum());
    }
}
