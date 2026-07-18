package com.mallmanagesystem.self;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.entity.AssetShop;
import com.mallmanagesystem.entity.Bill;
import com.mallmanagesystem.entity.MerchantContract;
import com.mallmanagesystem.entity.SalesRecord;
import com.mallmanagesystem.mapper.AssetShopMapper;
import com.mallmanagesystem.mapper.BillMapper;
import com.mallmanagesystem.mapper.MerchantContractMapper;
import com.mallmanagesystem.mapper.MerchantInfoMapper;
import com.mallmanagesystem.mapper.SalesRecordMapper;
import com.mallmanagesystem.joint.mapper.JointContractMapper;
import com.mallmanagesystem.self.entity.SelfStock;
import com.mallmanagesystem.self.mapper.SelfStockMapper;
import com.mallmanagesystem.self.report.*;
import com.mallmanagesystem.self.report.dto.*;
import com.mallmanagesystem.self.report.vo.*;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.Before;
import org.junit.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.Assert.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

public class SelfCompositeReportServiceTest {

    @Before
    public void initTableInfo() {
        MybatisConfiguration configuration = new MybatisConfiguration();

        MapperBuilderAssistant srAssistant = new MapperBuilderAssistant(configuration, "");
        srAssistant.setCurrentNamespace("com.mallmanagesystem.mapper.SalesRecordMapper");
        TableInfoHelper.initTableInfo(srAssistant, SalesRecord.class);

        MapperBuilderAssistant shopAssistant = new MapperBuilderAssistant(configuration, "");
        shopAssistant.setCurrentNamespace("com.mallmanagesystem.mapper.AssetShopMapper");
        TableInfoHelper.initTableInfo(shopAssistant, AssetShop.class);

        MapperBuilderAssistant billAssistant = new MapperBuilderAssistant(configuration, "");
        billAssistant.setCurrentNamespace("com.mallmanagesystem.mapper.BillMapper");
        TableInfoHelper.initTableInfo(billAssistant, Bill.class);

        MapperBuilderAssistant stockAssistant = new MapperBuilderAssistant(configuration, "");
        stockAssistant.setCurrentNamespace("com.mallmanagesystem.self.mapper.SelfStockMapper");
        TableInfoHelper.initTableInfo(stockAssistant, SelfStock.class);

        MapperBuilderAssistant contractAssistant = new MapperBuilderAssistant(configuration, "");
        contractAssistant.setCurrentNamespace("com.mallmanagesystem.mapper.MerchantContractMapper");
        TableInfoHelper.initTableInfo(contractAssistant, MerchantContract.class);
    }

    // ==================== R20 商场总销售对比 ====================

    @Test
    public void testR20MultiModeMonthlyGrouping() {
        SalesRecordMapper salesRecordMapper = mock(SalesRecordMapper.class);

        SalesRecord joint = createSalesRecord("JOINT", new BigDecimal("5000"), new BigDecimal("4500"), null, null);
        SalesRecord self = createSalesRecord("SELF_OPERATED", new BigDecimal("3000"), new BigDecimal("2700"), new BigDecimal("1800"), new BigDecimal("900"));
        when(salesRecordMapper.selectList(any(LambdaQueryWrapper.class)))
                .thenReturn(Arrays.asList(joint, self));

        R20SalesComparisonService service = new R20SalesComparisonService(salesRecordMapper);
        R20QueryDTO dto = new R20QueryDTO();
        dto.setStartDate("2026-05-01");
        dto.setEndDate("2026-05-31");
        PageResult<R20SalesComparisonVO> result = service.query(dto);

        assertFalse(result.getRecords().isEmpty());
        // Should have JOINT, SELF_OPERATED, RENTAL and TOTAL rows
        assertTrue(result.getRecords().size() >= 3);
    }

    @Test
    public void testR20SingleModeFilter() {
        SalesRecordMapper salesRecordMapper = mock(SalesRecordMapper.class);
        SalesRecord joint = createSalesRecord("JOINT", new BigDecimal("5000"), new BigDecimal("4500"), null, null);
        when(salesRecordMapper.selectList(any(LambdaQueryWrapper.class)))
                .thenReturn(Collections.singletonList(joint));

        R20SalesComparisonService service = new R20SalesComparisonService(salesRecordMapper);
        R20QueryDTO dto = new R20QueryDTO();
        dto.setStartDate("2026-05-01");
        dto.setEndDate("2026-05-31");
        dto.setBusinessType("JOINT");
        PageResult<R20SalesComparisonVO> result = service.query(dto);

        assertFalse(result.getRecords().isEmpty());
        assertEquals("JOINT", result.getRecords().get(0).getBusinessType());
    }

    @Test
    public void testR20EmptyData() {
        SalesRecordMapper salesRecordMapper = mock(SalesRecordMapper.class);
        when(salesRecordMapper.selectList(any(LambdaQueryWrapper.class)))
                .thenReturn(Collections.<SalesRecord>emptyList());

        R20SalesComparisonService service = new R20SalesComparisonService(salesRecordMapper);
        R20QueryDTO dto = new R20QueryDTO();
        dto.setStartDate("2026-05-01");
        dto.setEndDate("2026-05-31");
        PageResult<R20SalesComparisonVO> result = service.query(dto);

        assertTrue(result.getRecords().isEmpty());
    }

    @Test
    public void testR20DailyGrouping() {
        SalesRecordMapper salesRecordMapper = mock(SalesRecordMapper.class);
        SalesRecord r1 = createSalesRecord("JOINT", new BigDecimal("1000"), new BigDecimal("900"), null, null);
        r1.setTransactionTime(LocalDateTime.of(2026, 5, 1, 10, 0));
        SalesRecord r2 = createSalesRecord("JOINT", new BigDecimal("2000"), new BigDecimal("1800"), null, null);
        r2.setTransactionTime(LocalDateTime.of(2026, 5, 2, 10, 0));
        when(salesRecordMapper.selectList(any(LambdaQueryWrapper.class)))
                .thenReturn(Arrays.asList(r1, r2));

        R20SalesComparisonService service = new R20SalesComparisonService(salesRecordMapper);
        R20QueryDTO dto = new R20QueryDTO();
        dto.setStartDate("2026-05-01");
        dto.setEndDate("2026-05-31");
        dto.setGroupBy("DAY");
        PageResult<R20SalesComparisonVO> result = service.query(dto);

        assertFalse(result.getRecords().isEmpty());
    }

    // ==================== R21 业务结构占比 ====================

    @Test
    public void testR21ThreeModePercentage() {
        SalesRecordMapper salesRecordMapper = mock(SalesRecordMapper.class);
        AssetShopMapper assetShopMapper = mock(AssetShopMapper.class);

        SalesRecord joint = createSalesRecord("JOINT", new BigDecimal("5000"), null, null, null);
        SalesRecord self = createSalesRecord("SELF_OPERATED", new BigDecimal("3000"), null, null, null);
        SalesRecord rental = createSalesRecord("RENTAL", new BigDecimal("2000"), null, null, null);
        when(salesRecordMapper.selectList(any(LambdaQueryWrapper.class)))
                .thenReturn(Arrays.asList(joint, self, rental));
        when(assetShopMapper.selectList(any())).thenReturn(Collections.<AssetShop>emptyList());

        R21BusinessStructureService service = new R21BusinessStructureService(salesRecordMapper, assetShopMapper);
        R21QueryDTO dto = new R21QueryDTO();
        dto.setStartDate("2026-05-01");
        dto.setEndDate("2026-05-31");
        PageResult<R21BusinessStructureVO> result = service.query(dto);

        assertEquals(3, result.getRecords().size());
        // Total = 10000, JOINT = 5000 = 50%
        assertEquals(0, BigDecimal.valueOf(50).compareTo(result.getRecords().get(0).getPercentage()));
    }

    @Test
    public void testR21SingleMode() {
        SalesRecordMapper salesRecordMapper = mock(SalesRecordMapper.class);
        AssetShopMapper assetShopMapper = mock(AssetShopMapper.class);

        SalesRecord self = createSalesRecord("SELF_OPERATED", new BigDecimal("3000"), null, null, null);
        when(salesRecordMapper.selectList(any(LambdaQueryWrapper.class)))
                .thenReturn(Collections.singletonList(self));
        when(assetShopMapper.selectList(any())).thenReturn(Collections.<AssetShop>emptyList());

        R21BusinessStructureService service = new R21BusinessStructureService(salesRecordMapper, assetShopMapper);
        R21QueryDTO dto = new R21QueryDTO();
        dto.setStartDate("2026-05-01");
        dto.setEndDate("2026-05-31");
        PageResult<R21BusinessStructureVO> result = service.query(dto);

        assertEquals(3, result.getRecords().size());
        // SELF_OPERATED should be 100%, others 0%
        assertEquals(0, BigDecimal.valueOf(100).compareTo(result.getRecords().get(1).getPercentage()));
        assertEquals(0, BigDecimal.ZERO.compareTo(result.getRecords().get(0).getPercentage()));
    }

    @Test
    public void testR21NoData() {
        SalesRecordMapper salesRecordMapper = mock(SalesRecordMapper.class);
        AssetShopMapper assetShopMapper = mock(AssetShopMapper.class);

        when(salesRecordMapper.selectList(any(LambdaQueryWrapper.class)))
                .thenReturn(Collections.<SalesRecord>emptyList());
        when(assetShopMapper.selectList(any())).thenReturn(Collections.<AssetShop>emptyList());

        R21BusinessStructureService service = new R21BusinessStructureService(salesRecordMapper, assetShopMapper);
        R21QueryDTO dto = new R21QueryDTO();
        dto.setStartDate("2026-05-01");
        dto.setEndDate("2026-05-31");
        PageResult<R21BusinessStructureVO> result = service.query(dto);

        assertEquals(3, result.getRecords().size());
        for (R21BusinessStructureVO vo : result.getRecords()) {
            assertEquals(0, BigDecimal.ZERO.compareTo(vo.getPercentage()));
        }
    }

    // ==================== R22 坪效综合分析 ====================

    @Test
    public void testR22AreaEfficiencyCalculation() {
        AssetShopMapper assetShopMapper = mock(AssetShopMapper.class);
        SalesRecordMapper salesRecordMapper = mock(SalesRecordMapper.class);

        AssetShop shop = new AssetShop();
        shop.setId(1L);
        shop.setShopCode("S001");
        shop.setShopName("铺位A");
        shop.setArea(new BigDecimal("100"));
        shop.setStatus("RENTED");
        shop.setDeleted(0);
        when(assetShopMapper.selectList(any(LambdaQueryWrapper.class)))
                .thenReturn(Collections.singletonList(shop));

        SalesRecord record = createSalesRecord("SELF_OPERATED", new BigDecimal("50000"), null, null, null);
        record.setShopId(1L);
        record.setMerchantName("商户A");
        when(salesRecordMapper.selectList(any(LambdaQueryWrapper.class)))
                .thenReturn(Collections.singletonList(record));

        R22AreaEfficiencyService service = new R22AreaEfficiencyService(assetShopMapper, salesRecordMapper, mock(MerchantContractMapper.class), mock(MerchantInfoMapper.class), mock(JointContractMapper.class));
        R22QueryDTO dto = new R22QueryDTO();
        dto.setStartDate("2026-05-01");
        dto.setEndDate("2026-05-31");
        PageResult<R22AreaEfficiencyVO> result = service.queryAreaEfficiency(dto);

        assertEquals(1, result.getRecords().size());
        R22AreaEfficiencyVO vo = result.getRecords().get(0);
        assertEquals(0, new BigDecimal("500.00").compareTo(vo.getSalesPerSqm()));
    }

    @Test
    public void testR22NoSalesZeroEfficiency() {
        AssetShopMapper assetShopMapper = mock(AssetShopMapper.class);
        SalesRecordMapper salesRecordMapper = mock(SalesRecordMapper.class);

        AssetShop shop = new AssetShop();
        shop.setId(1L);
        shop.setShopCode("S001");
        shop.setShopName("铺位A");
        shop.setArea(new BigDecimal("100"));
        shop.setStatus("RENTED");
        shop.setDeleted(0);
        when(assetShopMapper.selectList(any(LambdaQueryWrapper.class)))
                .thenReturn(Collections.singletonList(shop));
        when(salesRecordMapper.selectList(any(LambdaQueryWrapper.class)))
                .thenReturn(Collections.<SalesRecord>emptyList());

        R22AreaEfficiencyService service = new R22AreaEfficiencyService(assetShopMapper, salesRecordMapper, mock(MerchantContractMapper.class), mock(MerchantInfoMapper.class), mock(JointContractMapper.class));
        R22QueryDTO dto = new R22QueryDTO();
        dto.setStartDate("2026-05-01");
        dto.setEndDate("2026-05-31");
        PageResult<R22AreaEfficiencyVO> result = service.queryAreaEfficiency(dto);

        assertEquals(1, result.getRecords().size());
        assertEquals(0, BigDecimal.ZERO.compareTo(result.getRecords().get(0).getSalesPerSqm()));
    }

    @Test
    public void testR22FloorFilter() {
        AssetShopMapper assetShopMapper = mock(AssetShopMapper.class);
        SalesRecordMapper salesRecordMapper = mock(SalesRecordMapper.class);

        AssetShop shop1 = new AssetShop();
        shop1.setId(1L);
        shop1.setShopCode("S001");
        shop1.setArea(new BigDecimal("50"));
        shop1.setStatus("RENTED");
        shop1.setFloorId(1L);
        shop1.setDeleted(0);

        AssetShop shop2 = new AssetShop();
        shop2.setId(2L);
        shop2.setShopCode("S002");
        shop2.setArea(new BigDecimal("80"));
        shop2.setStatus("RENTED");
        shop2.setFloorId(2L);
        shop2.setDeleted(0);
        when(assetShopMapper.selectList(any(LambdaQueryWrapper.class)))
                .thenReturn(Collections.singletonList(shop1));
        when(salesRecordMapper.selectList(any(LambdaQueryWrapper.class)))
                .thenReturn(Collections.<SalesRecord>emptyList());

        R22AreaEfficiencyService service = new R22AreaEfficiencyService(assetShopMapper, salesRecordMapper, mock(MerchantContractMapper.class), mock(MerchantInfoMapper.class), mock(JointContractMapper.class));
        R22QueryDTO dto = new R22QueryDTO();
        dto.setFloorId(1L);
        dto.setStartDate("2026-05-01");
        dto.setEndDate("2026-05-31");
        PageResult<R22AreaEfficiencyVO> result = service.queryAreaEfficiency(dto);

        assertEquals(1, result.getRecords().size());
        assertEquals("S001", result.getRecords().get(0).getShopCode());
    }

    @Test
    public void testR22SkipZeroArea() {
        AssetShopMapper assetShopMapper = mock(AssetShopMapper.class);
        SalesRecordMapper salesRecordMapper = mock(SalesRecordMapper.class);

        AssetShop shop = new AssetShop();
        shop.setId(1L);
        shop.setShopCode("S001");
        shop.setArea(BigDecimal.ZERO);
        shop.setStatus("RENTED");
        shop.setDeleted(0);
        when(assetShopMapper.selectList(any(LambdaQueryWrapper.class)))
                .thenReturn(Collections.singletonList(shop));
        when(salesRecordMapper.selectList(any(LambdaQueryWrapper.class)))
                .thenReturn(Collections.<SalesRecord>emptyList());

        R22AreaEfficiencyService service = new R22AreaEfficiencyService(assetShopMapper, salesRecordMapper, mock(MerchantContractMapper.class), mock(MerchantInfoMapper.class), mock(JointContractMapper.class));
        R22QueryDTO dto = new R22QueryDTO();
        dto.setStartDate("2026-05-01");
        dto.setEndDate("2026-05-31");
        PageResult<R22AreaEfficiencyVO> result = service.queryAreaEfficiency(dto);

        assertTrue(result.getRecords().isEmpty());
    }

    // ==================== R23 经营驾驶舱 ====================

    @Test
    public void testR23KpiCards() {
        SalesRecordMapper salesRecordMapper = mock(SalesRecordMapper.class);
        AssetShopMapper assetShopMapper = mock(AssetShopMapper.class);
        BillMapper billMapper = mock(BillMapper.class);
        MerchantContractMapper merchantContractMapper = mock(MerchantContractMapper.class);
        SelfStockMapper selfStockMapper = mock(SelfStockMapper.class);

        SalesRecord record = createSalesRecord("JOINT", new BigDecimal("10000"), null, null, null);
        when(salesRecordMapper.selectList(any(LambdaQueryWrapper.class)))
                .thenReturn(Collections.singletonList(record));

        AssetShop rented = new AssetShop();
        rented.setStatus("RENTED");
        rented.setDeleted(0);
        AssetShop available = new AssetShop();
        available.setStatus("AVAILABLE");
        available.setDeleted(0);
        when(assetShopMapper.selectList(any(LambdaQueryWrapper.class)))
                .thenReturn(Arrays.asList(rented));

        when(billMapper.selectList(any(LambdaQueryWrapper.class)))
                .thenReturn(Collections.<Bill>emptyList());
        when(merchantContractMapper.selectList(any(LambdaQueryWrapper.class)))
                .thenReturn(Collections.<MerchantContract>emptyList());
        when(selfStockMapper.selectList(any(LambdaQueryWrapper.class)))
                .thenReturn(Collections.<SelfStock>emptyList());

        R23ExecutiveDashboardService service = new R23ExecutiveDashboardService(
                salesRecordMapper, assetShopMapper, billMapper, merchantContractMapper, selfStockMapper);
        R23QueryDTO dto = new R23QueryDTO();
        dto.setMonth("2026-05");
        R23ExecutiveDashboardVO result = service.buildDashboard(dto);

        assertNotNull(result);
        assertEquals(0, new BigDecimal("10000").compareTo(result.getTotalSales()));
    }

    @Test
    public void testR23OccupancyRate() {
        SalesRecordMapper salesRecordMapper = mock(SalesRecordMapper.class);
        AssetShopMapper assetShopMapper = mock(AssetShopMapper.class);
        BillMapper billMapper = mock(BillMapper.class);
        MerchantContractMapper merchantContractMapper = mock(MerchantContractMapper.class);
        SelfStockMapper selfStockMapper = mock(SelfStockMapper.class);

        when(salesRecordMapper.selectList(any(LambdaQueryWrapper.class)))
                .thenReturn(Collections.<SalesRecord>emptyList());

        // selectCount for total shops (deleted=0) and rented shops
        when(assetShopMapper.selectCount(any(LambdaQueryWrapper.class)))
                .thenReturn(3L); // total shops

        when(billMapper.selectList(any(LambdaQueryWrapper.class)))
                .thenReturn(Collections.<Bill>emptyList());
        when(merchantContractMapper.selectList(any(LambdaQueryWrapper.class)))
                .thenReturn(Collections.<MerchantContract>emptyList());
        when(selfStockMapper.selectList(any(LambdaQueryWrapper.class)))
                .thenReturn(Collections.<SelfStock>emptyList());

        R23ExecutiveDashboardService service = new R23ExecutiveDashboardService(
                salesRecordMapper, assetShopMapper, billMapper, merchantContractMapper, selfStockMapper);
        R23QueryDTO dto = new R23QueryDTO();
        dto.setMonth("2026-05");
        R23ExecutiveDashboardVO result = service.buildDashboard(dto);

        assertEquals(Integer.valueOf(3), result.getTotalShops());
    }

    @Test
    public void testR23AlertsOverdueBill() {
        SalesRecordMapper salesRecordMapper = mock(SalesRecordMapper.class);
        AssetShopMapper assetShopMapper = mock(AssetShopMapper.class);
        BillMapper billMapper = mock(BillMapper.class);
        MerchantContractMapper merchantContractMapper = mock(MerchantContractMapper.class);
        SelfStockMapper selfStockMapper = mock(SelfStockMapper.class);

        when(salesRecordMapper.selectList(any(LambdaQueryWrapper.class)))
                .thenReturn(Collections.<SalesRecord>emptyList());
        when(assetShopMapper.selectList(any(LambdaQueryWrapper.class)))
                .thenReturn(Collections.<AssetShop>emptyList());

        Bill overdue = new Bill();
        overdue.setDirection("RECEIVABLE");
        overdue.setGrossAmount(new BigDecimal("5000"));
        overdue.setPaidAmount(new BigDecimal("1000"));
        overdue.setDueDate(LocalDate.now().minusDays(10));
        overdue.setDeleted(0);
        when(billMapper.selectList(any(LambdaQueryWrapper.class)))
                .thenReturn(Collections.singletonList(overdue));
        when(merchantContractMapper.selectList(any(LambdaQueryWrapper.class)))
                .thenReturn(Collections.<MerchantContract>emptyList());
        when(selfStockMapper.selectList(any(LambdaQueryWrapper.class)))
                .thenReturn(Collections.<SelfStock>emptyList());

        R23ExecutiveDashboardService service = new R23ExecutiveDashboardService(
                salesRecordMapper, assetShopMapper, billMapper, merchantContractMapper, selfStockMapper);
        R23QueryDTO dto = new R23QueryDTO();
        dto.setMonth("2026-05");
        R23ExecutiveDashboardVO result = service.buildDashboard(dto);

        assertNotNull(result.getAlerts());
        boolean hasOverdue = false;
        for (R23ExecutiveDashboardVO.AlertItem alert : result.getAlerts()) {
            if ("OVERDUE_BILL".equals(alert.getType())) {
                hasOverdue = true;
                assertEquals("HIGH", alert.getSeverity());
            }
        }
        assertTrue("Should have overdue bill alert", hasOverdue);
    }

    // ==================== Helper ====================

    private SalesRecord createSalesRecord(String businessType, BigDecimal grossAmount,
                                          BigDecimal netAmount, BigDecimal costTotal, BigDecimal grossProfit) {
        SalesRecord record = new SalesRecord();
        record.setBusinessType(businessType);
        record.setGrossAmount(grossAmount);
        record.setNetAmount(netAmount);
        record.setCostTotalAmount(costTotal);
        record.setGrossProfit(grossProfit);
        record.setStatus("CONFIRMED");
        record.setDeleted(0);
        record.setTransactionTime(LocalDateTime.of(2026, 5, 15, 10, 0));
        record.setShopId(1L);
        return record;
    }
}
