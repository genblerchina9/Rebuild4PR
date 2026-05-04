package com.mallmanagesystem.service;

import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.dto.SalesReportQueryDTO;
import com.mallmanagesystem.vo.*;

import java.util.List;
import java.util.Map;

public interface ISalesAnalysisService {

    Result<PageResult<SalesDailyReportVO>> r1Daily(SalesReportQueryDTO dto);

    Result<PageResult<SalesDailyReportVO>> r2Monthly(SalesReportQueryDTO dto);

    Result<PageResult<Map<String, Object>>> r3Detail(SalesReportQueryDTO dto);

    Result<PageResult<SalesRankingVO>> r4Ranking(SalesReportQueryDTO dto);

    Result<PageResult<SalesStructureVO>> r5Structure(SalesReportQueryDTO dto);

    Result<PageResult<SalesCustomerVO>> r6Customer(SalesReportQueryDTO dto);

    Result<PageResult<SalesReturnVO>> r7Return(SalesReportQueryDTO dto);

    Result<PageResult<SalesTrendVO>> r8Trend(SalesReportQueryDTO dto);

    Result<String> getTaxMode();

    Result<Void> setTaxMode(String taxMode);
}
