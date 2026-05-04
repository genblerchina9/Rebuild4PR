package com.mallmanagesystem.self.service;

import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.self.dto.SelfPayableQueryDTO;
import com.mallmanagesystem.self.vo.SelfPayableSummaryVO;
import com.mallmanagesystem.self.vo.SelfPayableVO;

public interface ISelfPayableService {

    Result<PageResult<SelfPayableVO>> page(SelfPayableQueryDTO dto);

    Result<SelfPayableSummaryVO> summary();

    Result<PageResult<SelfPayableVO>> aging();

    Result<PageResult<SelfPayableVO>> overdue();
}
