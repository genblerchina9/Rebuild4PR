package com.mallmanagesystem.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.mallmanagesystem.common.BusinessException;
import com.mallmanagesystem.dto.BatchPaymentRegisterDTO;
import com.mallmanagesystem.entity.MerchantPrepayment;
import com.mallmanagesystem.entity.PrepaymentOffsetRecord;
import com.mallmanagesystem.mapper.MerchantPrepaymentMapper;
import com.mallmanagesystem.mapper.PrepaymentOffsetRecordMapper;
import com.mallmanagesystem.service.IMerchantPrepaymentService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * 商户预收款Service实现类
 *
 * @author system
 * @version 1.0.0
 * @since 2026-03-23
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MerchantPrepaymentServiceImpl extends ServiceImpl<MerchantPrepaymentMapper, MerchantPrepayment> implements IMerchantPrepaymentService {

    private final PrepaymentOffsetRecordMapper offsetRecordMapper;

    @Override
    public BigDecimal getBalanceByMerchantId(Long merchantId) {
        if (merchantId == null) {
            return BigDecimal.ZERO;
        }
        BigDecimal balance = baseMapper.selectBalanceByMerchantId(merchantId);
        return balance != null ? balance : BigDecimal.ZERO;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deductForOffset(Long merchantId, BigDecimal totalOffsetAmount, String batchNo,
                                List<BatchPaymentRegisterDTO.BillPaymentItem> billPayments, String paymentDate) {
        // 1. Check total available balance
        BigDecimal available = getBalanceByMerchantId(merchantId);
        if (available.compareTo(totalOffsetAmount) < 0) {
            throw BusinessException.badRequest("预收款余额不足，可用余额: " + available.toPlainString() + "，需冲抵: " + totalOffsetAmount.toPlainString());
        }

        // 2. Get available prepayments sorted by receive_date ASC
        List<MerchantPrepayment> prepayments = baseMapper.selectAvailableByMerchantId(merchantId);
        if (prepayments == null || prepayments.isEmpty()) {
            throw BusinessException.badRequest("没有可用的预收款记录");
        }

        // 3. Deduct from prepayments using FIFO
        BigDecimal remaining = totalOffsetAmount;
        for (MerchantPrepayment prepayment : prepayments) {
            if (remaining.compareTo(BigDecimal.ZERO) <= 0) {
                break;
            }
            BigDecimal balance = prepayment.getBalance() != null ? prepayment.getBalance() : BigDecimal.ZERO;
            if (balance.compareTo(BigDecimal.ZERO) <= 0) {
                continue;
            }
            BigDecimal deductAmount = remaining.compareTo(balance) <= 0 ? remaining : balance;

            int rows = baseMapper.deductBalance(prepayment.getId(), deductAmount);
            if (rows == 0) {
                throw BusinessException.badRequest("预收款冲抵失败（并发冲突），请重试");
            }
            remaining = remaining.subtract(deductAmount);
        }

        // 4. Create offset records for each bill that has offsetAmount > 0
        LocalDate offsetDate = paymentDate != null ? LocalDate.parse(paymentDate) : LocalDate.now();
        for (BatchPaymentRegisterDTO.BillPaymentItem item : billPayments) {
            BigDecimal offsetAmount = item.getOffsetAmount();
            if (offsetAmount == null || offsetAmount.compareTo(BigDecimal.ZERO) <= 0) {
                continue;
            }
            PrepaymentOffsetRecord record = new PrepaymentOffsetRecord();
            // prepaymentId is not tracked per-bill in this batch flow; use null
            record.setPrepaymentId(null);
            record.setPlanId(item.getPlanId());
            record.setOffsetAmount(offsetAmount);
            record.setOffsetDate(offsetDate);
            record.setBatchNo(batchNo);
            record.setRemark("批量收款登记冲抵");
            offsetRecordMapper.insert(record);
        }

        log.info("预收款冲抵完成, merchantId: {}, totalOffsetAmount: {}, batchNo: {}",
                merchantId, totalOffsetAmount, batchNo);
    }
}
