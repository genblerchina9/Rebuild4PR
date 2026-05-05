package com.mallmanagesystem.self.service;

import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.self.dto.SelfPaymentSubmitDTO;

public interface ISelfPaymentService {

    Result<Long> submitPayment(SelfPaymentSubmitDTO dto);

    Result<Void> confirmPayment(Long paymentRecordId);

    Result<Void> rejectPayment(Long paymentRecordId, String reason);
}
