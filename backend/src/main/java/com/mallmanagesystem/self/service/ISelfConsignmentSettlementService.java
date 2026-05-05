package com.mallmanagesystem.self.service;

import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.self.dto.SelfConsignmentSettlementDTO;
import com.mallmanagesystem.self.dto.SelfConsignmentSettlementQueryDTO;
import com.mallmanagesystem.self.vo.SelfConsignmentSettlementVO;

public interface ISelfConsignmentSettlementService {

    Result<Long> create(SelfConsignmentSettlementDTO dto);

    Result<Void> confirm(Long id);

    Result<PageResult<SelfConsignmentSettlementVO>> page(SelfConsignmentSettlementQueryDTO dto);

    Result<SelfConsignmentSettlementVO> detail(Long id);
}
