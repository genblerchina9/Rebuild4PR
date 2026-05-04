package com.mallmanagesystem.report;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.dto.SalesReportQueryDTO;
import com.mallmanagesystem.entity.SysUserPreference;
import com.mallmanagesystem.mapper.ReportExportLogMapper;
import com.mallmanagesystem.mapper.SalesAnalysisMapper;
import com.mallmanagesystem.mapper.SysUserPreferenceMapper;
import com.mallmanagesystem.service.impl.SalesAnalysisServiceImpl;
import com.mallmanagesystem.vo.SalesDailyReportVO;
import com.mallmanagesystem.vo.SalesRankingVO;
import com.mallmanagesystem.vo.SalesReturnVO;
import com.mallmanagesystem.vo.SalesStructureVO;
import com.mallmanagesystem.vo.SalesTrendVO;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * SalesAnalysisServiceImpl unit tests (Phase 1-C Task 7).
 * <p>
 * SecurityUtils static calls (getCurrentUserId / getCurrentUsername) throw NPE
 * in unit tests because Spring Security context is absent.
 * The service's resolveTaxMode() catches this and returns "GROSS".
 * <p>
 * setTaxMode() directly calls SecurityUtils and does NOT have a try-catch,
 * so it requires integration testing (not covered here).
 * logExport() is protected and also calls SecurityUtils; tested via reflection
 * or omitted in favour of integration test.
 */
@DisplayName("SalesAnalysisServiceImpl 单元测试")
public class SalesAnalysisServiceTest {

    private SalesAnalysisServiceImpl service;
    private SalesAnalysisMapper salesAnalysisMapper;
    private SysUserPreferenceMapper preferenceMapper;
    private ReportExportLogMapper exportLogMapper;

    @BeforeEach
    void setUp() {
        // MyBatis-Plus LambdaQueryWrapper requires TableInfo to be initialised
        MybatisConfiguration configuration = new MybatisConfiguration();
        MapperBuilderAssistant assistant = new MapperBuilderAssistant(configuration, "");
        assistant.setCurrentNamespace("com.mallmanagesystem.mapper.SysUserPreferenceMapper");
        TableInfoHelper.initTableInfo(assistant, SysUserPreference.class);

        salesAnalysisMapper = mock(SalesAnalysisMapper.class);
        preferenceMapper = mock(SysUserPreferenceMapper.class);
        exportLogMapper = mock(ReportExportLogMapper.class);
        service = new SalesAnalysisServiceImpl(salesAnalysisMapper, preferenceMapper, exportLogMapper);
    }

    // ==================== R1 日销售报表 ====================

    @Test
    @DisplayName("R1 daily: 返回分页结果")
    void r1Daily_returnsPaginatedResults() {
        List<SalesDailyReportVO> mockData = new ArrayList<SalesDailyReportVO>();
        SalesDailyReportVO vo = new SalesDailyReportVO();
        vo.setPeriod("2026-05-01");
        vo.setSalesAmount(new BigDecimal("10000.00"));
        mockData.add(vo);

        when(salesAnalysisMapper.selectR1Daily(any())).thenReturn(mockData);

        SalesReportQueryDTO dto = new SalesReportQueryDTO();
        dto.setStartDate("2026-05-01");
        dto.setEndDate("2026-05-04");

        Result<PageResult<SalesDailyReportVO>> result = service.r1Daily(dto);
        assertTrue(result.isSuccess(), "应返回成功状态");
        assertNotNull(result.getData(), "分页数据不应为null");
        assertEquals(1, result.getData().getRecords().size(), "应有1条记录");
        assertEquals("2026-05-01", result.getData().getRecords().get(0).getPeriod());
        assertEquals(new BigDecimal("10000.00"), result.getData().getRecords().get(0).getSalesAmount());
    }

    @Test
    @DisplayName("R1 daily: 空数据返回空分页")
    void r1Daily_emptyData_returnsEmptyPage() {
        when(salesAnalysisMapper.selectR1Daily(any())).thenReturn(Collections.<SalesDailyReportVO>emptyList());

        SalesReportQueryDTO dto = new SalesReportQueryDTO();
        Result<PageResult<SalesDailyReportVO>> result = service.r1Daily(dto);
        assertTrue(result.isSuccess());
        assertEquals(0, result.getData().getRecords().size());
    }

    // ==================== R4 排行榜 ====================

    @Test
    @DisplayName("R4 ranking: 计算排名和贡献度")
    void r4Ranking_calculatesRankAndContribution() {
        SalesRankingVO vo1 = new SalesRankingVO();
        vo1.setSalesAmount(new BigDecimal("6000.00"));

        SalesRankingVO vo2 = new SalesRankingVO();
        vo2.setSalesAmount(new BigDecimal("4000.00"));

        List<SalesRankingVO> mockData = new ArrayList<SalesRankingVO>();
        mockData.add(vo1);
        mockData.add(vo2);

        when(salesAnalysisMapper.selectR4Ranking(any())).thenReturn(mockData);
        when(salesAnalysisMapper.selectR4TotalSales(any())).thenReturn(new BigDecimal("10000.00"));

        SalesReportQueryDTO dto = new SalesReportQueryDTO();
        Result<PageResult<SalesRankingVO>> result = service.r4Ranking(dto);

        assertTrue(result.isSuccess(), "应返回成功状态");
        assertEquals(2, result.getData().getRecords().size(), "应有2条记录");

        assertEquals(Integer.valueOf(1), result.getData().getRecords().get(0).getRank(), "排名第一应为1");
        assertEquals(new BigDecimal("60.0000"), result.getData().getRecords().get(0).getContribution(), "贡献度应为60%");

        assertEquals(Integer.valueOf(2), result.getData().getRecords().get(1).getRank(), "排名第二应为2");
        assertEquals(new BigDecimal("40.0000"), result.getData().getRecords().get(1).getContribution(), "贡献度应为40%");
    }

    @Test
    @DisplayName("R4 ranking: totalSales为零时不设置贡献度")
    void r4Ranking_zeroTotalSales_noContribution() {
        SalesRankingVO vo = new SalesRankingVO();
        vo.setSalesAmount(new BigDecimal("5000.00"));
        List<SalesRankingVO> mockData = new ArrayList<SalesRankingVO>();
        mockData.add(vo);

        when(salesAnalysisMapper.selectR4Ranking(any())).thenReturn(mockData);
        when(salesAnalysisMapper.selectR4TotalSales(any())).thenReturn(BigDecimal.ZERO);

        SalesReportQueryDTO dto = new SalesReportQueryDTO();
        Result<PageResult<SalesRankingVO>> result = service.r4Ranking(dto);

        assertTrue(result.isSuccess());
        assertNull(result.getData().getRecords().get(0).getContribution(), "totalSales为零时不应设置贡献度");
    }

    // ==================== R5 销售结构 ====================

    @Test
    @DisplayName("R5 structure: 计算销售占比")
    void r5Structure_calculatesProportion() {
        SalesStructureVO vo1 = new SalesStructureVO();
        vo1.setSalesAmount(new BigDecimal("6000.00"));
        SalesStructureVO vo2 = new SalesStructureVO();
        vo2.setSalesAmount(new BigDecimal("4000.00"));

        List<SalesStructureVO> mockData = new ArrayList<SalesStructureVO>();
        mockData.add(vo1);
        mockData.add(vo2);

        when(salesAnalysisMapper.selectR5Structure(any())).thenReturn(mockData);

        SalesReportQueryDTO dto = new SalesReportQueryDTO();
        Result<PageResult<SalesStructureVO>> result = service.r5Structure(dto);

        assertTrue(result.isSuccess(), "应返回成功状态");
        assertEquals(new BigDecimal("60.0000"), result.getData().getRecords().get(0).getSalesProportion(), "占比应为60%");
        assertEquals(new BigDecimal("40.0000"), result.getData().getRecords().get(1).getSalesProportion(), "占比应为40%");
    }

    // ==================== R7 退货分析 ====================

    @Test
    @DisplayName("R7 return: 返回退货分析结果")
    void r7Return_returnsResults() {
        List<SalesReturnVO> mockData = new ArrayList<SalesReturnVO>();
        SalesReturnVO vo = new SalesReturnVO();
        vo.setPeriod("2026-05-01");
        vo.setReturnAmount(new BigDecimal("500.00"));
        vo.setSalesAmount(new BigDecimal("5000.00"));
        vo.setReturnRate(new BigDecimal("10.00"));
        mockData.add(vo);

        when(salesAnalysisMapper.selectR7Return(any())).thenReturn(mockData);

        SalesReportQueryDTO dto = new SalesReportQueryDTO();
        dto.setStartDate("2026-05-01");
        dto.setEndDate("2026-05-04");

        Result<PageResult<SalesReturnVO>> result = service.r7Return(dto);
        assertTrue(result.isSuccess(), "应返回成功状态");
        assertEquals(1, result.getData().getRecords().size(), "应有1条记录");
        assertEquals(new BigDecimal("500.00"), result.getData().getRecords().get(0).getReturnAmount());
    }

    // ==================== R8 趋势分析 ====================

    @Test
    @DisplayName("R8 trend: 基本返回结果（无日期范围，不计算同比）")
    void r8Trend_basicReturnsResults() {
        List<SalesTrendVO> mockData = new ArrayList<SalesTrendVO>();
        SalesTrendVO vo = new SalesTrendVO();
        vo.setPeriod("2026-05-01");
        vo.setNetSalesAmount(new BigDecimal("8000.00"));
        mockData.add(vo);

        when(salesAnalysisMapper.selectR8Trend(any())).thenReturn(mockData);

        // No startDate/endDate set -> YoY branch is skipped
        SalesReportQueryDTO dto = new SalesReportQueryDTO();

        Result<PageResult<SalesTrendVO>> result = service.r8Trend(dto);
        assertTrue(result.isSuccess(), "应返回成功状态");
        assertEquals(1, result.getData().getRecords().size(), "应有1条记录");
    }

    @Test
    @DisplayName("R8 trend: 有日期范围时计算同比和YTD")
    void r8Trend_withDateRange_calculatesYoyAndYtd() {
        // Current period data
        SalesTrendVO curr = new SalesTrendVO();
        curr.setPeriod("2026-05-01");
        curr.setNetSalesAmount(new BigDecimal("12000.00"));
        List<SalesTrendVO> currentList = new ArrayList<SalesTrendVO>();
        currentList.add(curr);

        // Previous year data
        SalesTrendVO prev = new SalesTrendVO();
        prev.setPeriod("2025-05-01");
        prev.setNetSalesAmount(new BigDecimal("10000.00"));
        List<SalesTrendVO> prevList = new ArrayList<SalesTrendVO>();
        prevList.add(prev);

        // YTD data
        List<SalesTrendVO> ytdList = new ArrayList<SalesTrendVO>();
        ytdList.add(curr);

        // Mock returns different lists for different calls:
        // 1st call: current period
        // 2nd call: previous year (for YoY)
        // 3rd call: YTD
        when(salesAnalysisMapper.selectR8Trend(any()))
                .thenReturn(currentList)
                .thenReturn(prevList)
                .thenReturn(ytdList);

        SalesReportQueryDTO dto = new SalesReportQueryDTO();
        dto.setStartDate("2026-05-01");
        dto.setEndDate("2026-05-04");

        Result<PageResult<SalesTrendVO>> result = service.r8Trend(dto);
        assertTrue(result.isSuccess(), "应返回成功状态");
        assertEquals(1, result.getData().getRecords().size(), "应有1条记录");

        SalesTrendVO resultVo = result.getData().getRecords().get(0);
        assertEquals(new BigDecimal("20.0000"), resultVo.getYoyRate(), "同比增长率应为20%");
        assertEquals(new BigDecimal("10000.00"), resultVo.getPrevSalesAmount(), "上年同期应为10000");
        assertEquals(new BigDecimal("12000.00"), resultVo.getYtdAmount(), "YTD应为12000");
    }

    // ==================== 税务模式偏好 ====================

    @Test
    @DisplayName("getTaxMode: 无偏好时默认返回GROSS")
    void getTaxMode_defaultsToGross() {
        // SecurityUtils.getCurrentUserId() returns null (no Spring Security context).
        // resolveTaxMode catches exceptions and returns "GROSS" as default.
        // Stub preferenceMapper in case resolveTaxMode reaches the DB query
        when(preferenceMapper.selectOne(any())).thenReturn(null);

        Result<String> result = service.getTaxMode();
        assertTrue(result.isSuccess(), "应返回成功状态, code=" + result.getCode());
        assertEquals("GROSS", result.getData(), "默认应为GROSS");
    }

    // ==================== 分页边界 ====================

    @Test
    @DisplayName("分页: 第二页超出范围时返回空列表")
    void pagination_secondPageOutOfRange_returnsEmpty() {
        when(salesAnalysisMapper.selectR1Daily(any())).thenReturn(Collections.<SalesDailyReportVO>emptyList());

        SalesReportQueryDTO dto = new SalesReportQueryDTO();
        dto.setPageNum(2);
        dto.setPageSize(20);

        Result<PageResult<SalesDailyReportVO>> result = service.r1Daily(dto);
        assertTrue(result.isSuccess());
        assertEquals(0, result.getData().getRecords().size());
        assertEquals(0, result.getData().getTotal());
    }

    // ==================== R3 明细报表 ====================

    @Test
    @DisplayName("R3 detail: 返回明细数据")
    void r3Detail_returnsResults() {
        List<java.util.Map<String, Object>> mockData = new ArrayList<java.util.Map<String, Object>>();
        java.util.Map<String, Object> row = new java.util.HashMap<String, Object>();
        row.put("period", "2026-05-01");
        row.put("salesAmount", new BigDecimal("10000.00"));
        mockData.add(row);

        when(salesAnalysisMapper.selectR3Detail(any())).thenReturn(mockData);

        SalesReportQueryDTO dto = new SalesReportQueryDTO();
        dto.setStartDate("2026-05-01");
        dto.setEndDate("2026-05-04");

        Result<PageResult<java.util.Map<String, Object>>> result = service.r3Detail(dto);
        assertTrue(result.isSuccess(), "应返回成功状态");
        assertEquals(1, result.getData().getRecords().size(), "应有1条记录");
    }
}
