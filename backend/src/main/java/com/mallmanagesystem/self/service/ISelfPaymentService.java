package com.mallmanagesystem.self.service;

import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.self.dto.SelfPaymentQueryDTO;
import com.mallmanagesystem.self.dto.SelfPaymentSubmitDTO;
import com.mallmanagesystem.self.vo.SelfPaymentVO;

public interface ISelfPaymentService {

    Result<PageResult<SelfPaymentVO>> page(SelfPaymentQueryDTO dto);

    Result<Long> submitPayment(SelfPaymentSubmitDTO dto);

    Result<Void> confirmPayment(Long paymentRecordId);

    Result<Void> rejectPayment(Long paymentRecordId, String reason);
}
