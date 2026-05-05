package com.mallmanagesystem.self.report;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.entity.Bill;
import com.mallmanagesystem.mapper.BillMapper;
import com.mallmanagesystem.self.report.dto.R19QueryDTO;
import com.mallmanagesystem.self.report.vo.R19SupplierReconciliationVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class R19SupplierReconciliationService {

    private final BillMapper billMapper;

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    public PageResult<R19SupplierReconciliationVO> query(R19QueryDTO dto) {
        // 期初: 月初之前的所有应付 - 已付
        // 本期采购: 当月的应付
        // 本期退货: 当月的应付(负)
        // 本期付款: 当月PaymentRecord中确认的
        // 期末 = 期初 + 本期采购 - 本期退货 - 本期付款

        String month = dto.getSettlementMonth() != null ? dto.getSettlementMonth() : LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy-MM"));
        LocalDate monthStart = LocalDate.parse(month + "-01");
        LocalDate monthEnd = monthStart.withDayOfMonth(monthStart.lengthOfMonth());

        LambdaQueryWrapper<Bill> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Bill::getDirection, "PAYABLE");
        wrapper.eq(Bill::getBillSource, "SELF_PURCHASE");
        wrapper.eq(Bill::getDeleted, 0);
        if (dto.getSupplierId() != null) {
            wrapper.eq(Bill::getPartnerId, dto.getSupplierId());
        }

        List<Bill> allBills = billMapper.selectList(wrapper);

        // Group by supplier
        Map<Long, List<Bill>> supplierMap = new HashMap<Long, List<Bill>>();
        for (Bill bill : allBills) {
            Long partnerId = bill.getPartnerId();
            if (!supplierMap.containsKey(partnerId)) {
                supplierMap.put(partnerId, new ArrayList<Bill>());
            }
            supplierMap.get(partnerId).add(bill);
        }

        List<R19SupplierReconciliationVO> vos = new ArrayList<R19SupplierReconciliationVO>();
        for (Map.Entry<Long, List<Bill>> entry : supplierMap.entrySet()) {
            BigDecimal openingBalance = BigDecimal.ZERO;
            BigDecimal purchaseAmount = BigDecimal.ZERO;
            BigDecimal returnAmount = BigDecimal.ZERO;
            BigDecimal paymentAmount = BigDecimal.ZERO;
            String supplierName = null;

            for (Bill bill : entry.getValue()) {
                BigDecimal gross = bill.getGrossAmount() != null ? bill.getGrossAmount() : BigDecimal.ZERO;
                BigDecimal paid = bill.getPaidAmount() != null ? bill.getPaidAmount() : BigDecimal.ZERO;
                LocalDate billDate = bill.getBillDate();

                if (billDate != null && billDate.isBefore(monthStart)) {
                    // 期前
                    openingBalance = openingBalance.add(gross).subtract(paid);
                } else if (billDate != null && !billDate.isAfter(monthEnd)) {
                    // 当月
                    if (gross.compareTo(BigDecimal.ZERO) >= 0) {
                        purchaseAmount = purchaseAmount.add(gross);
                    } else {
                        returnAmount = returnAmount.add(gross.negate());
                    }
                    paymentAmount = paymentAmount.add(paid);
                }

                if (bill.getSignCompanyName() != null) {
                    supplierName = bill.getSignCompanyName();
                }
            }

            BigDecimal closingBalance = openingBalance.add(purchaseAmount).subtract(returnAmount).subtract(paymentAmount);

            R19SupplierReconciliationVO vo = new R19SupplierReconciliationVO();
            vo.setSupplierId(entry.getKey());
            vo.setSupplierName(supplierName);
            vo.setOpeningBalance(openingBalance);
            vo.setPurchaseAmount(purchaseAmount);
            vo.setReturnAmount(returnAmount);
            vo.setPaymentAmount(paymentAmount);
            vo.setClosingBalance(closingBalance);
            vos.add(vo);
        }

        int start = (dto.getPageNum() - 1) * dto.getPageSize();
        int end = Math.min(start + dto.getPageSize(), vos.size());
        List<R19SupplierReconciliationVO> pageData = start < vos.size() ? vos.subList(start, end) : new ArrayList<R19SupplierReconciliationVO>();

        return new PageResult<>(pageData, (long) vos.size(), (long) dto.getPageSize(), (long) dto.getPageNum());
    }
}
