package com.mallmanagesystem.self.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.self.dto.SelfInputInvoiceDTO;
import com.mallmanagesystem.self.dto.SelfInputInvoiceQueryDTO;
import com.mallmanagesystem.self.entity.SelfInputInvoice;
import com.mallmanagesystem.self.vo.SelfInputInvoiceVO;

public interface ISelfInputInvoiceService extends IService<SelfInputInvoice> {

    Result<Long> create(SelfInputInvoiceDTO dto);

    Result<SelfInputInvoiceVO> detail(Long id);

    Result<PageResult<SelfInputInvoiceVO>> page(SelfInputInvoiceQueryDTO dto);

    Result<SelfInputInvoiceVO> verify(Long id);

    Result<Void> cancel(Long id);

    Result<Void> delete(Long id);
}
