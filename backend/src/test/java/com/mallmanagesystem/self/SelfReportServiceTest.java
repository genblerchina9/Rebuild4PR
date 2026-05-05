package com.mallmanagesystem.self;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.entity.Bill;
import com.mallmanagesystem.entity.SalesItem;
import com.mallmanagesystem.entity.SalesRecord;
import com.mallmanagesystem.mapper.BillMapper;
import com.mallmanagesystem.mapper.SalesItemMapper;
import com.mallmanagesystem.mapper.SalesRecordMapper;
import com.mallmanagesystem.self.entity.InventorySummaryDaily;
import com.mallmanagesystem.self.entity.SelfStock;
import com.mallmanagesystem.self.entity.SelfStockBatch;
import com.mallmanagesystem.self.entity.SelfWarehouse;
import com.mallmanagesystem.self.mapper.InventorySummaryDailyMapper;
import com.mallmanagesystem.self.mapper.SelfStockBatchMapper;
import com.mallmanagesystem.self.mapper.SelfStockMapper;
import com.mallmanagesystem.self.mapper.SelfWarehouseMapper;
import com.mallmanagesystem.self.report.*;
import com.mallmanagesystem.self.report.dto.*;
import com.mallmanagesystem.self.report.vo.*;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.Before;
import org.junit.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Collections;

import static org.junit.Assert.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

public class SelfReportServiceTest {

    @Before
    public void initTableInfo() {
        MybatisConfiguration configuration = new MybatisConfiguration();

        MapperBuilderAssistant stockAssistant = new MapperBuilderAssistant(configuration, "");
        stockAssistant.setCurrentNamespace("com.mallmanagesystem.self.mapper.SelfStockMapper");
        TableInfoHelper.initTableInfo(stockAssistant, SelfStock.class);

        MapperBuilderAssistant batchAssistant = new MapperBuilderAssistant(configuration, "");
        batchAssistant.setCurrentNamespace("com.mallmanagesystem.self.mapper.SelfStockBatchMapper");
        TableInfoHelper.initTableInfo(batchAssistant, SelfStockBatch.class);

        MapperBuilderAssistant isdAssistant = new MapperBuilderAssistant(configuration, "");
        isdAssistant.setCurrentNamespace("com.mallmanagesystem.self.mapper.InventorySummaryDailyMapper");
        TableInfoHelper.initTableInfo(isdAssistant, InventorySummaryDaily.class);

        MapperBuilderAssistant billAssistant = new MapperBuilderAssistant(configuration, "");
        billAssistant.setCurrentNamespace("com.mallmanagesystem.mapper.BillMapper");
        TableInfoHelper.initTableInfo(billAssistant, Bill.class);

        MapperBuilderAssistant recordAssistant = new MapperBuilderAssistant(configuration, "");
        recordAssistant.setCurrentNamespace("com.mallmanagesystem.mapper.SalesRecordMapper");
        TableInfoHelper.initTableInfo(recordAssistant, SalesRecord.class);

        MapperBuilderAssistant itemAssistant = new MapperBuilderAssistant(configuration, "");
        itemAssistant.setCurrentNamespace("com.mallmanagesystem.mapper.SalesItemMapper");
        TableInfoHelper.initTableInfo(itemAssistant, SalesItem.class);
    }

    // ==================== R13 实时库存 ====================

    @Test
    public void testR13QueryReturnsStockData() {
        SelfStockMapper stockMapper = mock(SelfStockMapper.class);
        SelfStockBatchMapper batchMapper = mock(SelfStockBatchMapper.class);
        SelfWarehouseMapper warehouseMapper = mock(SelfWarehouseMapper.class);

        SelfStock stock = new SelfStock();
        stock.setWarehouseId(1L);
        stock.setSkuId(100L);
        stock.setQty(BigDecimal.valueOf(50));
        stock.setAvgCost(BigDecimal.valueOf(30));
        stock.setTotalCost(BigDecimal.valueOf(1500));
        stock.setSafetyStock(10);

        when(stockMapper.selectPage(any(Page.class), any(LambdaQueryWrapper.class))).thenAnswer(invocation -> {
            Page<SelfStock> page = invocation.getArgument(0);
            page.setRecords(Collections.singletonList(stock));
            page.setTotal(1);
            return page;
        });
        when(warehouseMapper.selectList(any())).thenReturn(Collections.emptyList());
        when(batchMapper.selectCount(any(LambdaQueryWrapper.class))).thenReturn(2L);

        R13RealtimeInventoryService service = new R13RealtimeInventoryService(stockMapper, batchMapper, warehouseMapper);
        PageResult<R13RealtimeInventoryVO> result = service.query(new R13QueryDTO());

        assertEquals(1, result.getRecords().size());
        assertEquals(2, result.getRecords().get(0).getBatchCount().intValue());
    }

    // ==================== R14 库龄分析 ====================

    @Test
    public void testR14ClassifyAgingBuckets() {
        SelfStockBatchMapper batchMapper = mock(SelfStockBatchMapper.class);
        SelfWarehouseMapper warehouseMapper = mock(SelfWarehouseMapper.class);

        SelfStockBatch batch = new SelfStockBatch();
        batch.setId(1L);
        batch.setBatchNo("B001");
        batch.setWarehouseId(1L);
        batch.setSkuId(100L);
        batch.setRemainingQty(10);
        batch.setUnitCost(BigDecimal.valueOf(50));
        batch.setInboundDate(LocalDate.now().minusDays(100));
        batch.setStatus("ACTIVE");

        when(batchMapper.selectPage(any(Page.class), any(LambdaQueryWrapper.class))).thenAnswer(invocation -> {
            Page<SelfStockBatch> page = invocation.getArgument(0);
            page.setRecords(Collections.singletonList(batch));
            page.setTotal(1);
            return page;
        });
        when(warehouseMapper.selectList(any())).thenReturn(Collections.emptyList());

        R14BatchAgeService service = new R14BatchAgeService(batchMapper, warehouseMapper);
        PageResult<R14BatchAgeVO> result = service.query(new R14QueryDTO());

        assertEquals(1, result.getRecords().size());
        assertEquals("90-180天", result.getRecords().get(0).getAgingBucket());
        assertTrue(result.getRecords().get(0).getIsWarning());
    }

    @Test
    public void testR14ShortAgingNotWarning() {
        SelfStockBatchMapper batchMapper = mock(SelfStockBatchMapper.class);
        SelfWarehouseMapper warehouseMapper = mock(SelfWarehouseMapper.class);

        SelfStockBatch batch = new SelfStockBatch();
        batch.setId(1L);
        batch.setBatchNo("B002");
        batch.setWarehouseId(1L);
        batch.setSkuId(100L);
        batch.setRemainingQty(10);
        batch.setUnitCost(BigDecimal.valueOf(50));
        batch.setInboundDate(LocalDate.now().minusDays(10));
        batch.setStatus("ACTIVE");

        when(batchMapper.selectPage(any(Page.class), any(LambdaQueryWrapper.class))).thenAnswer(invocation -> {
            Page<SelfStockBatch> page = invocation.getArgument(0);
            page.setRecords(Collections.singletonList(batch));
            page.setTotal(1);
            return page;
        });
        when(warehouseMapper.selectList(any())).thenReturn(Collections.emptyList());

        R14BatchAgeService service = new R14BatchAgeService(batchMapper, warehouseMapper);
        PageResult<R14BatchAgeVO> result = service.query(new R14QueryDTO());

        assertEquals("<30天", result.getRecords().get(0).getAgingBucket());
        assertFalse(result.getRecords().get(0).getIsWarning());
    }

    // ==================== R15 周转分析 ====================

    @Test
    public void testR15CalculatesTurnover() {
        InventorySummaryDailyMapper dailyMapper = mock(InventorySummaryDailyMapper.class);

        InventorySummaryDaily r = new InventorySummaryDaily();
        r.setSkuId(100L);
        r.setWarehouseId(1L);
        r.setWarehouseName("主仓");
        r.setSnapshotDate(LocalDate.now().minusDays(1));
        r.setOutboundCost(BigDecimal.valueOf(5000));
        r.setClosingCost(BigDecimal.valueOf(10000));

        when(dailyMapper.selectList(any(LambdaQueryWrapper.class)))
                .thenReturn(Collections.singletonList(r));

        R15TurnoverService service = new R15TurnoverService(dailyMapper);
        R15QueryDTO dto = new R15QueryDTO();
        PageResult<R15TurnoverVO> result = service.query(dto);

        assertEquals(1, result.getRecords().size());
        assertEquals(0, BigDecimal.valueOf(5000).compareTo(result.getRecords().get(0).getTotalCostOfSales()));
    }

    // ==================== R16 毛利分析 ====================

    @Test
    public void testR16CalculatesGrossProfit() {
        SalesRecordMapper recordMapper = mock(SalesRecordMapper.class);
        SalesItemMapper itemMapper = mock(SalesItemMapper.class);

        SalesRecord record = new SalesRecord();
        record.setId(1L);
        record.setBusinessType("SELF_OPERATED");
        record.setStatus("CONFIRMED");
        when(recordMapper.selectList(any(LambdaQueryWrapper.class)))
                .thenReturn(Collections.singletonList(record));

        SalesItem item = new SalesItem();
        item.setReportId(1L);
        item.setSkuId(100L);
        item.setSkuCode("SKU001");
        item.setProductName("Product A");
        item.setGrossAmount(BigDecimal.valueOf(1000));
        item.setTotalCost(BigDecimal.valueOf(600));
        item.setQuantity(5);
        item.setWarehouseId(1L);
        when(itemMapper.selectList(any(LambdaQueryWrapper.class)))
                .thenReturn(Collections.singletonList(item));

        R16GrossProfitService service = new R16GrossProfitService(recordMapper, itemMapper);
        PageResult<R16GrossProfitVO> result = service.query(new R16QueryDTO());

        assertEquals(1, result.getRecords().size());
        assertEquals(0, BigDecimal.valueOf(400).compareTo(result.getRecords().get(0).getGrossProfit()));
    }

    // ==================== R17 PSI ====================

    @Test
    public void testR17ReturnsPSIData() {
        InventorySummaryDailyMapper dailyMapper = mock(InventorySummaryDailyMapper.class);

        InventorySummaryDaily r = new InventorySummaryDaily();
        r.setSkuId(100L);
        r.setSkuCode("SKU001");
        r.setProductName("Product A");
        r.setWarehouseId(1L);
        r.setWarehouseName("主仓");
        r.setSnapshotDate(LocalDate.now().minusDays(1));
        r.setOpeningQty(100);
        r.setOpeningCost(BigDecimal.valueOf(5000));
        r.setInboundQty(50);
        r.setInboundCost(BigDecimal.valueOf(2500));
        r.setOutboundQty(30);
        r.setOutboundCost(BigDecimal.valueOf(1500));
        r.setAdjustQty(0);
        r.setAdjustCost(BigDecimal.ZERO);
        r.setClosingQty(120);
        r.setClosingCost(BigDecimal.valueOf(6000));

        when(dailyMapper.selectList(any(LambdaQueryWrapper.class)))
                .thenReturn(Collections.singletonList(r));

        R17PSIReportService service = new R17PSIReportService(dailyMapper);
        PageResult<R17PSIVO> result = service.query(new R17QueryDTO());

        assertEquals(1, result.getRecords().size());
        assertEquals(Integer.valueOf(100), result.getRecords().get(0).getOpeningQty());
        assertEquals(Integer.valueOf(120), result.getRecords().get(0).getClosingQty());
    }

    // ==================== R18 应付汇总 ====================

    @Test
    public void testR18GroupsBySupplier() {
        BillMapper billMapper = mock(BillMapper.class);

        Bill b1 = new Bill();
        b1.setPartnerId(10L);
        b1.setGrossAmount(BigDecimal.valueOf(10000));
        b1.setPaidAmount(BigDecimal.valueOf(3000));
        b1.setDeleted(0);
        b1.setDueDate(LocalDate.now().minusDays(10));
        b1.setSignCompanyName("Supplier A");

        when(billMapper.selectList(any(LambdaQueryWrapper.class)))
                .thenReturn(Collections.singletonList(b1));

        R18PayableSummaryService service = new R18PayableSummaryService(billMapper);
        PageResult<R18PayableSummaryVO> result = service.query(new R18QueryDTO());

        assertEquals(1, result.getRecords().size());
        assertEquals(0, BigDecimal.valueOf(7000).compareTo(result.getRecords().get(0).getTotalUnpaid()));
    }

    // ==================== R19 供应商对账 ====================

    @Test
    public void testR19ReconciliationBalance() {
        BillMapper billMapper = mock(BillMapper.class);

        // Prior month bill
        Bill prior = new Bill();
        prior.setPartnerId(10L);
        prior.setGrossAmount(BigDecimal.valueOf(5000));
        prior.setPaidAmount(BigDecimal.valueOf(2000));
        prior.setBillDate(LocalDate.of(2026, 3, 15));
        prior.setDeleted(0);
        prior.setSignCompanyName("Supplier A");

        // Current month bill
        Bill current = new Bill();
        current.setPartnerId(10L);
        current.setGrossAmount(BigDecimal.valueOf(8000));
        current.setPaidAmount(BigDecimal.valueOf(1000));
        current.setBillDate(LocalDate.of(2026, 4, 10));
        current.setDeleted(0);
        current.setSignCompanyName("Supplier A");

        when(billMapper.selectList(any(LambdaQueryWrapper.class)))
                .thenReturn(java.util.Arrays.asList(prior, current));

        R19SupplierReconciliationService service = new R19SupplierReconciliationService(billMapper);
        R19QueryDTO dto = new R19QueryDTO();
        dto.setSettlementMonth("2026-04");
        PageResult<R19SupplierReconciliationVO> result = service.query(dto);

        assertEquals(1, result.getRecords().size());
        R19SupplierReconciliationVO vo = result.getRecords().get(0);
        // Opening = 5000 - 2000 = 3000
        assertEquals(0, BigDecimal.valueOf(3000).compareTo(vo.getOpeningBalance()));
        // Purchase = 8000
        assertEquals(0, BigDecimal.valueOf(8000).compareTo(vo.getPurchaseAmount()));
        // Payment = 1000
        assertEquals(0, BigDecimal.valueOf(1000).compareTo(vo.getPaymentAmount()));
        // Closing = 3000 + 8000 - 0 - 1000 = 10000
        assertEquals(0, BigDecimal.valueOf(10000).compareTo(vo.getClosingBalance()));
    }
}
