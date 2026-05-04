package com.mallmanagesystem.report;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.dto.JointReportQueryDTO;
import com.mallmanagesystem.entity.SysUserPreference;
import com.mallmanagesystem.joint.entity.JointContract;
import com.mallmanagesystem.joint.mapper.JointContractMapper;
import com.mallmanagesystem.mapper.JointReportMapper;
import com.mallmanagesystem.mapper.SysUserPreferenceMapper;
import com.mallmanagesystem.service.impl.JointReportServiceImpl;
import com.mallmanagesystem.vo.*;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.Before;
import org.junit.Test;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

import static org.junit.Assert.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

public class JointReportServiceTest {

    private JointReportServiceImpl service;
    private JointReportMapper jointReportMapper;
    private JointContractMapper jointContractMapper;
    private SysUserPreferenceMapper preferenceMapper;

    @Before
    public void setUp() {
        MybatisConfiguration configuration = new MybatisConfiguration();
        MapperBuilderAssistant prefAssistant = new MapperBuilderAssistant(configuration, "");
        prefAssistant.setCurrentNamespace("com.mallmanagesystem.mapper.SysUserPreferenceMapper");
        TableInfoHelper.initTableInfo(prefAssistant, SysUserPreference.class);
        MapperBuilderAssistant contractAssistant = new MapperBuilderAssistant(configuration, "");
        contractAssistant.setCurrentNamespace("com.mallmanagesystem.joint.mapper.JointContractMapper");
        TableInfoHelper.initTableInfo(contractAssistant, JointContract.class);

        jointReportMapper = mock(JointReportMapper.class);
        jointContractMapper = mock(JointContractMapper.class);
        preferenceMapper = mock(SysUserPreferenceMapper.class);
        service = new JointReportServiceImpl(jointReportMapper, jointContractMapper, preferenceMapper);
    }

    @Test
    public void testR9Commission_ReturnsPaginatedResults() {
        List<SalesCommissionVO> mockData = new ArrayList<SalesCommissionVO>();
        SalesCommissionVO vo = new SalesCommissionVO();
        vo.setPeriod("2026-05");
        vo.setCommissionAmount(new BigDecimal("3000.00"));
        mockData.add(vo);

        when(jointReportMapper.selectR9Commission(any())).thenReturn(mockData);
        when(preferenceMapper.selectOne(any())).thenReturn(null);

        JointReportQueryDTO dto = new JointReportQueryDTO();
        dto.setStartDate("2026-05-01");
        dto.setEndDate("2026-05-31");

        Result<PageResult<SalesCommissionVO>> result = service.r9Commission(dto);
        assertTrue("应返回成功状态", result.isSuccess());
        assertNotNull("分页数据不应为null", result.getData());
        assertEquals("应有1条记录", 1, result.getData().getRecords().size());
    }

    @Test
    public void testR10Guarantee_CalculatesConsecutiveMisses() {
        List<GuaranteeTrackingVO> mockData = new ArrayList<GuaranteeTrackingVO>();
        GuaranteeTrackingVO vo1 = new GuaranteeTrackingVO();
        vo1.setYearMonth("202604");
        vo1.setContractId(1L);
        vo1.setGuaranteeMet(false);
        GuaranteeTrackingVO vo2 = new GuaranteeTrackingVO();
        vo2.setYearMonth("202605");
        vo2.setContractId(1L);
        vo2.setGuaranteeMet(false);
        mockData.add(vo2); // DESC order
        mockData.add(vo1);

        when(jointReportMapper.selectR10Guarantee(any())).thenReturn(mockData);
        when(preferenceMapper.selectOne(any())).thenReturn(null);

        JointReportQueryDTO dto = new JointReportQueryDTO();
        dto.setStartMonth("2026-04");
        dto.setEndMonth("2026-05");

        Result<PageResult<GuaranteeTrackingVO>> result = service.r10Guarantee(dto);
        assertTrue("应返回成功状态", result.isSuccess());
        GuaranteeTrackingVO latestVo = result.getData().getRecords().get(0);
        assertEquals("连续未达应为2", Integer.valueOf(2), latestVo.getConsecutiveMisses());
    }

    @Test
    public void testR10Guarantee_GuaranteeMet_NoConsecutiveMisses() {
        List<GuaranteeTrackingVO> mockData = new ArrayList<GuaranteeTrackingVO>();
        GuaranteeTrackingVO vo = new GuaranteeTrackingVO();
        vo.setYearMonth("202605");
        vo.setContractId(1L);
        vo.setGuaranteeMet(true);
        mockData.add(vo);

        when(jointReportMapper.selectR10Guarantee(any())).thenReturn(mockData);
        when(preferenceMapper.selectOne(any())).thenReturn(null);

        JointReportQueryDTO dto = new JointReportQueryDTO();
        Result<PageResult<GuaranteeTrackingVO>> result = service.r10Guarantee(dto);
        GuaranteeTrackingVO resultVo = result.getData().getRecords().get(0);
        assertEquals("连续未达应为0", Integer.valueOf(0), resultVo.getConsecutiveMisses());
    }

    @Test
    public void testR11Settlement_ResolveProgressStatus() {
        List<SettlementProgressVO> mockData = new ArrayList<SettlementProgressVO>();
        SettlementProgressVO vo = new SettlementProgressVO();
        vo.setSettlementMonth("2026-04");
        vo.setSettlementStatus("CONFIRMED");
        vo.setApprovalStatus("APPROVED");
        vo.setBillStatus("CONFIRMED");
        mockData.add(vo);

        when(jointReportMapper.selectR11Settlement(any())).thenReturn(mockData);
        when(preferenceMapper.selectOne(any())).thenReturn(null);

        JointReportQueryDTO dto = new JointReportQueryDTO();
        dto.setStartMonth("2026-04");
        dto.setEndMonth("2026-04");

        Result<PageResult<SettlementProgressVO>> result = service.r11Settlement(dto);
        assertTrue("应返回成功状态", result.isSuccess());
        SettlementProgressVO resultVo = result.getData().getRecords().get(0);
        assertEquals("进度应为待付款", "待付款", resultVo.getProgressStatus());
        assertEquals("灯应为NORMAL", "NORMAL", resultVo.getLightStatus());
    }

    @Test
    public void testR11Settlement_Overdue_RedLight() {
        List<SettlementProgressVO> mockData = new ArrayList<SettlementProgressVO>();
        SettlementProgressVO vo = new SettlementProgressVO();
        vo.setSettlementMonth("2026-03");
        vo.setSettlementStatus("CONFIRMED");
        vo.setApprovalStatus("APPROVED");
        vo.setBillStatus("OVERDUE");
        mockData.add(vo);

        when(jointReportMapper.selectR11Settlement(any())).thenReturn(mockData);
        when(preferenceMapper.selectOne(any())).thenReturn(null);

        JointReportQueryDTO dto = new JointReportQueryDTO();
        Result<PageResult<SettlementProgressVO>> result = service.r11Settlement(dto);
        SettlementProgressVO resultVo = result.getData().getRecords().get(0);
        assertEquals("进度应为逾期", "逾期", resultVo.getProgressStatus());
        assertEquals("灯应为RED", "RED", resultVo.getLightStatus());
    }

    @Test
    public void testR11Settlement_Paid_GreenLight() {
        List<SettlementProgressVO> mockData = new ArrayList<SettlementProgressVO>();
        SettlementProgressVO vo = new SettlementProgressVO();
        vo.setSettlementMonth("2026-04");
        vo.setSettlementStatus("CONFIRMED");
        vo.setApprovalStatus("APPROVED");
        vo.setBillStatus("PAID");
        mockData.add(vo);

        when(jointReportMapper.selectR11Settlement(any())).thenReturn(mockData);
        when(preferenceMapper.selectOne(any())).thenReturn(null);

        JointReportQueryDTO dto = new JointReportQueryDTO();
        Result<PageResult<SettlementProgressVO>> result = service.r11Settlement(dto);
        SettlementProgressVO resultVo = result.getData().getRecords().get(0);
        assertEquals("进度应为已付款", "已付款", resultVo.getProgressStatus());
        assertEquals("灯应为GREEN", "GREEN", resultVo.getLightStatus());
    }

    @Test
    public void testR12Dashboard_ReturnsCompositeData() {
        when(jointReportMapper.selectR12CurrentMonthSales(any())).thenReturn(new HashMap<String, Object>() {{
            put("currentMonthSales", new BigDecimal("100000.00"));
            put("currentMonthCommission", new BigDecimal("5000.00"));
            put("currentMonthReturn", new BigDecimal("1000.00"));
            put("currentMonthOrders", 200L);
        }});
        when(jointReportMapper.selectR12YtdSales(any())).thenReturn(new HashMap<String, Object>() {{
            put("ytdSales", new BigDecimal("500000.00"));
            put("ytdCommission", new BigDecimal("25000.00"));
            put("ytdGrossProfit", new BigDecimal("200000.00"));
        }});
        when(jointReportMapper.selectR12LatestSettlement(any())).thenReturn(new HashMap<String, Object>() {{
            put("latestSettlementMonth", "2026-04");
            put("latestSettlementStatus", "CONFIRMED");
            put("latestPayableAmount", new BigDecimal("4500.00"));
        }});
        when(jointReportMapper.selectR12CurrentGuarantee(any())).thenReturn(new HashMap<String, Object>() {{
            put("guaranteeMet", true);
            put("guaranteedSales", new BigDecimal("80000.00"));
            put("actualSales", new BigDecimal("100000.00"));
            put("shortfall", new BigDecimal("0"));
        }});
        when(jointReportMapper.selectR12SalesTrend(any())).thenReturn(new ArrayList<>());
        when(jointContractMapper.selectOne(any())).thenReturn(null);
        when(preferenceMapper.selectOne(any())).thenReturn(null);

        JointReportQueryDTO dto = new JointReportQueryDTO();
        dto.setPartnerId(1L);

        Result<PartnerDashboardVO> result = service.r12Dashboard(dto);
        assertTrue("应返回成功状态", result.isSuccess());
        assertNotNull("驾驶舱数据不应为null", result.getData());
        assertEquals("当月销售应为100000", new BigDecimal("100000.00"), result.getData().getCurrentMonthSales());
        assertEquals("年累计应为500000", new BigDecimal("500000.00"), result.getData().getYtdSales());
        assertTrue("保底应已达成", result.getData().getGuaranteeMet());
    }

    @Test
    public void testR12Dashboard_NullPartnerId_ReturnsError() {
        JointReportQueryDTO dto = new JointReportQueryDTO();
        Result<PartnerDashboardVO> result = service.r12Dashboard(dto);
        assertFalse("应返回失败状态", result.isSuccess());
        assertTrue("消息应包含商户ID", result.getMessage().contains("商户ID"));
    }

    @Test
    public void testR9Commission_EmptyData() {
        when(jointReportMapper.selectR9Commission(any())).thenReturn(new ArrayList<SalesCommissionVO>());
        when(preferenceMapper.selectOne(any())).thenReturn(null);

        JointReportQueryDTO dto = new JointReportQueryDTO();
        Result<PageResult<SalesCommissionVO>> result = service.r9Commission(dto);
        assertTrue("应返回成功状态", result.isSuccess());
        assertEquals("应有0条记录", 0, result.getData().getRecords().size());
    }
}
