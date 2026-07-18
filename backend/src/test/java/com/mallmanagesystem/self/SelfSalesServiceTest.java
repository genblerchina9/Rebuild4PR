package com.mallmanagesystem.self;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.entity.SalesItem;
import com.mallmanagesystem.entity.SalesPayment;
import com.mallmanagesystem.entity.SalesRecord;
import com.mallmanagesystem.mapper.SalesItemMapper;
import com.mallmanagesystem.mapper.SalesPaymentMapper;
import com.mallmanagesystem.mapper.SalesRecordMapper;
import com.mallmanagesystem.self.dto.*;
import com.mallmanagesystem.self.service.ISelfStockService;
import com.mallmanagesystem.self.service.SelfCostingEngine;
import com.mallmanagesystem.self.service.impl.SelfSalesServiceImpl;
import com.mallmanagesystem.self.vo.SelfSalesOrderVO;
import com.mallmanagesystem.voucher.core.model.VoucherEventType;
import com.mallmanagesystem.voucher.core.service.VoucherDraftHelper;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.Before;
import org.junit.Test;

import java.lang.reflect.Field;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.Assert.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

/**
 * SelfSalesServiceImpl 单元测试 (JUnit 4)
 */
public class SelfSalesServiceTest {

    private SalesRecordMapper salesRecordMapper;
    private SalesItemMapper salesItemMapper;
    private SalesPaymentMapper salesPaymentMapper;
    private SelfCostingEngine costingEngine;
    private ISelfStockService stockService;
    private VoucherDraftHelper voucherDraftHelper;
    private SelfSalesServiceImpl service;

    @Before
    public void setUp() throws Exception {
        salesRecordMapper = mock(SalesRecordMapper.class);
        salesItemMapper = mock(SalesItemMapper.class);
        salesPaymentMapper = mock(SalesPaymentMapper.class);
        costingEngine = mock(SelfCostingEngine.class);
        stockService = mock(ISelfStockService.class);
        voucherDraftHelper = mock(VoucherDraftHelper.class);

        service = new SelfSalesServiceImpl(
                salesItemMapper, salesPaymentMapper, costingEngine, stockService, voucherDraftHelper);

        // Inject baseMapper via reflection
        Field baseMapperField = ServiceImpl.class.getDeclaredField("baseMapper");
        baseMapperField.setAccessible(true);
        baseMapperField.set(service, salesRecordMapper);

        // Initialize TableInfoHelper for all entities used in LambdaQueryWrapper
        MybatisConfiguration configuration = new MybatisConfiguration();

        MapperBuilderAssistant recordAssistant = new MapperBuilderAssistant(configuration, "");
        recordAssistant.setCurrentNamespace("com.mallmanagesystem.mapper.SalesRecordMapper");
        TableInfoHelper.initTableInfo(recordAssistant, SalesRecord.class);

        MapperBuilderAssistant itemAssistant = new MapperBuilderAssistant(configuration, "");
        itemAssistant.setCurrentNamespace("com.mallmanagesystem.mapper.SalesItemMapper");
        TableInfoHelper.initTableInfo(itemAssistant, SalesItem.class);

        MapperBuilderAssistant paymentAssistant = new MapperBuilderAssistant(configuration, "");
        paymentAssistant.setCurrentNamespace("com.mallmanagesystem.mapper.SalesPaymentMapper");
        TableInfoHelper.initTableInfo(paymentAssistant, SalesPayment.class);
    }

    // ==================== create ====================

    @Test
    public void testCreateSuccess() {
        // Mock: insert returns 1 (sets ID via answer)
        when(salesRecordMapper.insert(any(SalesRecord.class))).thenAnswer(invocation -> {
            SalesRecord r = (SalesRecord) invocation.getArguments()[0];
            r.setId(9001L);
            return 1;
        });
        when(salesRecordMapper.updateById(any(SalesRecord.class))).thenReturn(1);
        when(salesRecordMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(null);
        when(salesItemMapper.insert(any(SalesItem.class))).thenReturn(1);
        when(salesPaymentMapper.insert(any(SalesPayment.class))).thenReturn(1);

        SelfSalesOrderDTO dto = new SelfSalesOrderDTO();
        dto.setWarehouseId(1L);
        dto.setTransactionTime("2026-05-05 10:00:00");
        dto.setRemark("test order");

        SelfSalesOrderItemDTO itemDTO = new SelfSalesOrderItemDTO();
        itemDTO.setSkuId(100L);
        itemDTO.setSkuCode("SKU001");
        itemDTO.setProductName("Test Product");
        itemDTO.setUnitPrice(BigDecimal.valueOf(100.00));
        itemDTO.setQuantity(2);
        itemDTO.setDiscountRate(BigDecimal.ZERO);
        itemDTO.setTaxRate(BigDecimal.valueOf(13));
        dto.setItems(Collections.singletonList(itemDTO));

        SelfSalesPaymentDTO paymentDTO = new SelfSalesPaymentDTO();
        paymentDTO.setPaymentMethodCode("CASH");
        paymentDTO.setPaymentMethodName("现金");
        paymentDTO.setAmount(BigDecimal.valueOf(200.00));
        dto.setPayments(Collections.singletonList(paymentDTO));

        Result<Long> result = service.create(dto);

        assertTrue(result.isSuccess());
        assertEquals(Long.valueOf(9001L), result.getData());
        verify(salesRecordMapper).insert(any(SalesRecord.class));
        verify(salesItemMapper).insert(any(SalesItem.class));
        verify(salesPaymentMapper).insert(any(SalesPayment.class));
    }

    @Test
    public void testCreateMissingWarehouse() {
        SelfSalesOrderDTO dto = new SelfSalesOrderDTO();
        dto.setWarehouseId(null);
        dto.setItems(new ArrayList<SelfSalesOrderItemDTO>());
        dto.setPayments(new ArrayList<SelfSalesPaymentDTO>());

        Result<Long> result = service.create(dto);

        assertFalse(result.isSuccess());
        verify(salesRecordMapper, never()).insert(any(SalesRecord.class));
    }

    // ==================== confirm ====================

    @Test
    public void testConfirmSuccess() {
        SalesRecord record = new SalesRecord();
        record.setId(1L);
        record.setOrgId(1L);
        record.setStatus("DRAFT");
        record.setWarehouseId(1L);
        record.setTotalAmount(BigDecimal.valueOf(200.00));
        record.setTransactionNo("SSO20260505001");
        when(salesRecordMapper.selectById(1L)).thenReturn(record);
        when(salesRecordMapper.updateById(any(SalesRecord.class))).thenReturn(1);

        SalesItem item = new SalesItem();
        item.setId(10L);
        item.setReportId(1L);
        item.setSkuId(100L);
        item.setQuantity(2);
        item.setProductName("Test Product");
        when(salesItemMapper.selectList(any(LambdaQueryWrapper.class)))
                .thenReturn(Collections.singletonList(item));
        when(salesItemMapper.updateById(any(SalesItem.class))).thenReturn(1);

        // Mock costing engine
        CostingResult costingResult = new CostingResult();
        costingResult.setCostingMethodUsed("FIFO");
        costingResult.setTotalCost(BigDecimal.valueOf(80.0000));

        CostingResult.CostingLine line = new CostingResult.CostingLine();
        line.setBatchId(1L);
        line.setBatchNo("B001");
        line.setQty(2);
        line.setUnitCost(BigDecimal.valueOf(40.00));
        line.setLineCost(BigDecimal.valueOf(80.0000));
        costingResult.setLines(Collections.singletonList(line));

        when(costingEngine.resolveCost(anyLong(), anyLong(), anyInt())).thenReturn(costingResult);

        Result<Void> result = service.confirm(1L);

        assertTrue(result.isSuccess());
        // Verify cost fields set
        assertEquals(BigDecimal.valueOf(80.0000), record.getCostTotalAmount());
        assertEquals(0, BigDecimal.valueOf(120.0000).compareTo(record.getGrossProfit()));
        assertEquals("CONFIRMED", record.getStatus());
        // Verify stock decreased
        verify(stockService).decreaseStock(anyLong(), eq(null), eq(1L), eq(100L), eq(2),
                eq(BigDecimal.valueOf(40.00)), eq("B001"));
        // Verify voucher drafts pushed
        verify(voucherDraftHelper, times(2)).pushDraft(any(VoucherEventType.class), any());
    }

    @Test
    public void testConfirmNonDraftFails() {
        SalesRecord record = new SalesRecord();
        record.setId(1L);
        record.setStatus("CONFIRMED");
        when(salesRecordMapper.selectById(1L)).thenReturn(record);

        Result<Void> result = service.confirm(1L);

        assertFalse(result.isSuccess());
        verify(costingEngine, never()).resolveCost(anyLong(), anyLong(), anyInt());
    }

    // ==================== cancel ====================

    @Test
    public void testCancelSuccess() {
        SalesRecord record = new SalesRecord();
        record.setId(1L);
        record.setStatus("DRAFT");
        when(salesRecordMapper.selectById(1L)).thenReturn(record);
        when(salesRecordMapper.updateById(any(SalesRecord.class))).thenReturn(1);

        Result<Void> result = service.cancel(1L);

        assertTrue(result.isSuccess());
        assertEquals("CANCELLED", record.getStatus());
    }

    // ==================== createReturn ====================

    @Test
    public void testCreateReturnSuccess() {
        // Setup original confirmed record
        SalesRecord original = new SalesRecord();
        original.setId(100L);
        original.setStatus("CONFIRMED");
        original.setBusinessType("SELF_OPERATED");
        original.setWarehouseId(1L);
        original.setOrgId(1L);
        original.setTransactionNo("SSO20260505001");
        original.setOriginalAmount(BigDecimal.valueOf(200.00));
        original.setDiscountAmount(BigDecimal.ZERO);
        original.setTotalAmount(BigDecimal.valueOf(200.00));
        original.setTotalQuantity(2);
        original.setGrossAmount(BigDecimal.valueOf(200.00));
        original.setTaxAmount(BigDecimal.valueOf(23.01));
        original.setNetAmount(BigDecimal.valueOf(176.99));
        original.setCostTotalAmount(BigDecimal.valueOf(80.0000));
        original.setGrossProfit(BigDecimal.valueOf(120.0000));
        when(salesRecordMapper.selectById(100L)).thenReturn(original);

        // Return record insert
        when(salesRecordMapper.insert(any(SalesRecord.class))).thenAnswer(invocation -> {
            SalesRecord r = (SalesRecord) invocation.getArguments()[0];
            r.setId(200L);
            return 1;
        });
        when(salesRecordMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(null);
        when(salesItemMapper.insert(any(SalesItem.class))).thenReturn(1);

        // Original items
        SalesItem origItem = new SalesItem();
        origItem.setId(10L);
        origItem.setReportId(100L);
        origItem.setSkuId(500L);
        origItem.setQuantity(2);
        origItem.setRowNo(1);
        origItem.setCostAmount(BigDecimal.valueOf(40.00));
        origItem.setBatchNo("B001");
        origItem.setDiscountAmount(BigDecimal.ZERO);
        origItem.setSubtotal(BigDecimal.valueOf(200.00));
        origItem.setGrossAmount(BigDecimal.valueOf(200.00));
        origItem.setTaxAmount(BigDecimal.valueOf(23.01));
        origItem.setNetAmount(BigDecimal.valueOf(176.99));
        origItem.setTotalCost(BigDecimal.valueOf(80.00));
        when(salesItemMapper.selectList(any(LambdaQueryWrapper.class)))
                .thenReturn(Collections.singletonList(origItem));

        // Return DTO
        SelfSalesReturnDTO returnDTO = new SelfSalesReturnDTO();
        returnDTO.setOriginalRecordId(100L);
        returnDTO.setRemark("customer return");

        SelfSalesReturnDTO.SelfSalesReturnItemDTO returnItem = new SelfSalesReturnDTO.SelfSalesReturnItemDTO();
        returnItem.setSkuId(500L);
        returnItem.setQuantity(1);
        returnItem.setUnitPrice(BigDecimal.valueOf(100.00));
        returnItem.setTaxRate(BigDecimal.valueOf(13));
        returnDTO.setItems(Collections.singletonList(returnItem));

        Result<Long> result = service.createReturn(returnDTO);

        assertTrue(result.isSuccess());
        assertEquals(Long.valueOf(200L), result.getData());

        // Verify stock restored
        verify(stockService).increaseStock(
                eq(1L), eq(null), eq(1L), eq(500L), eq(1),
                eq(BigDecimal.valueOf(40.00)), eq("B001"),
                any(), any(), any());

        // Verify voucher drafts pushed (2 for return)
        verify(voucherDraftHelper, times(2)).pushDraft(any(VoucherEventType.class), any());
    }
}
