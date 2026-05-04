package com.mallmanagesystem.service;

import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.dto.JointReportQueryDTO;
import com.mallmanagesystem.vo.*;

public interface IJointReportService {

    Result<PageResult<SalesCommissionVO>> r9Commission(JointReportQueryDTO dto);

    Result<PageResult<GuaranteeTrackingVO>> r10Guarantee(JointReportQueryDTO dto);

    Result<PageResult<SettlementProgressVO>> r11Settlement(JointReportQueryDTO dto);

    Result<PartnerDashboardVO> r12Dashboard(JointReportQueryDTO dto);
}
