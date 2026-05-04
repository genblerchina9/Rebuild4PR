package com.mallmanagesystem.service;

import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.dto.InputInvoiceCreateDTO;
import com.mallmanagesystem.dto.InputInvoiceDiscrepancyDTO;
import com.mallmanagesystem.dto.InputInvoiceQueryDTO;
import com.mallmanagesystem.vo.InputInvoiceVO;
import com.mallmanagesystem.vo.InvoiceVerifyResultVO;

import java.util.List;

public interface IInputInvoiceService {

    Result<Long> create(InputInvoiceCreateDTO dto);

    Result<PageResult<InputInvoiceVO>> page(InputInvoiceQueryDTO dto);

    Result<InputInvoiceVO> detail(Long id);

    Result<InvoiceVerifyResultVO> verify(Long id);

    Result<Void> handleDiscrepancy(Long id, InputInvoiceDiscrepancyDTO dto);

    Result<Void> delete(Long id);

    Result<List<InputInvoiceVO>> getAvailableBills(Long partnerId);
}
