package com.mallmanagesystem.service;

import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.dto.PayableBillDTO;
import com.mallmanagesystem.dto.PaymentOutDTO;
import com.mallmanagesystem.dto.PaymentWriteOffDTO;
import com.mallmanagesystem.vo.PayableBillVO;
import com.mallmanagesystem.vo.PaymentWriteOffVO;

import java.util.List;

public interface IPaymentWriteOffService {
    PageResult<PayableBillVO> getPayableBills(PayableBillDTO dto);
    Result<Long> createPaymentOut(PaymentOutDTO dto);
    Result<Void> submitPaymentApproval(Long paymentRecordId);
    Result<Void> confirmPayment(Long paymentRecordId);
    Result<PaymentWriteOffVO> writeOff(PaymentWriteOffDTO dto);
    Result<List<PayableBillVO>> getAvailableBillsForWriteOff(Long paymentRecordId);
}
