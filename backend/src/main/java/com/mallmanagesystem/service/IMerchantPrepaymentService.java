package com.mallmanagesystem.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.mallmanagesystem.dto.BatchPaymentRegisterDTO;
import com.mallmanagesystem.entity.MerchantPrepayment;

import java.math.BigDecimal;
import java.util.List;

public interface IMerchantPrepaymentService extends IService<MerchantPrepayment> {
    BigDecimal getBalanceByMerchantId(Long merchantId);
    void deductForOffset(Long merchantId, BigDecimal totalOffsetAmount, String batchNo,
                         List<BatchPaymentRegisterDTO.BillPaymentItem> billPayments, String paymentDate);
}
