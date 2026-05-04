package com.mallmanagesystem.invoice;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.dto.InputInvoiceCreateDTO;
import com.mallmanagesystem.dto.InputInvoiceDiscrepancyDTO;
import com.mallmanagesystem.entity.Bill;
import com.mallmanagesystem.entity.InputInvoice;
import com.mallmanagesystem.mapper.BillMapper;
import com.mallmanagesystem.mapper.InputInvoiceMapper;
import com.mallmanagesystem.notification.NotificationHelper;
import com.mallmanagesystem.service.impl.InputInvoiceServiceImpl;
import com.mallmanagesystem.vo.InvoiceVerifyResultVO;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.Before;
import org.junit.Test;

import java.math.BigDecimal;
import java.util.Collections;

import static org.junit.Assert.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

public class InputInvoiceServiceTest {

    private InputInvoiceServiceImpl service;
    private InputInvoiceMapper inputInvoiceMapper;
    private BillMapper billMapper;
    private NotificationHelper notificationHelper;

    @Before
    public void setUp() {
        // Initialize MyBatis-Plus lambda cache for InputInvoice entity
        MybatisConfiguration configuration = new MybatisConfiguration();
        MapperBuilderAssistant assistant = new MapperBuilderAssistant(configuration, "");
        assistant.setCurrentNamespace("com.mallmanagesystem.mapper.InputInvoiceMapper");
        TableInfoHelper.initTableInfo(assistant, InputInvoice.class);

        inputInvoiceMapper = mock(InputInvoiceMapper.class);
        billMapper = mock(BillMapper.class);
        notificationHelper = mock(NotificationHelper.class);
        service = new InputInvoiceServiceImpl(inputInvoiceMapper, billMapper, notificationHelper);
    }

    @Test
    public void testCreate_Success() {
        // Arrange
        InputInvoiceCreateDTO dto = new InputInvoiceCreateDTO();
        dto.setInvoiceNo("INV123456");
        dto.setInvoiceCode("CODE001");
        dto.setInvoiceCategory("SPECIAL");
        dto.setPartnerId(1L);
        dto.setSellerName("Test Seller");
        dto.setSellerTaxNo("123456789");
        dto.setGrossAmount(new BigDecimal("10000.00"));
        dto.setTaxRate(new BigDecimal("0.06"));
        dto.setTaxAmount(new BigDecimal("566.04"));
        dto.setNetAmount(new BigDecimal("9433.96"));
        dto.setDeptId(10L);
        dto.setContractId(100L);
        dto.setBillId(1000L);
        dto.setInvoiceDate("2026-05-04");

        when(inputInvoiceMapper.selectCount(any(LambdaQueryWrapper.class))).thenReturn(0L);
        when(inputInvoiceMapper.insert(any(InputInvoice.class))).thenAnswer(invocation -> {
            InputInvoice entity = invocation.getArgument(0);
            entity.setId(1L);
            return 1;
        });

        // Act
        Result<Long> result = service.create(dto);

        // Assert
        assertTrue("应返回成功状态", result.isSuccess());
        assertEquals("应返回发票ID", Long.valueOf(1L), result.getData());
        verify(inputInvoiceMapper).selectCount(any(LambdaQueryWrapper.class));
        verify(inputInvoiceMapper).insert(any(InputInvoice.class));
    }

    @Test
    public void testCreate_DuplicateInvoiceNo() {
        // Arrange
        InputInvoiceCreateDTO dto = new InputInvoiceCreateDTO();
        dto.setInvoiceNo("INV123456");
        dto.setInvoiceCode("CODE001");
        dto.setInvoiceCategory("SPECIAL");
        dto.setPartnerId(1L);
        dto.setSellerName("Test Seller");
        dto.setSellerTaxNo("123456789");
        dto.setGrossAmount(new BigDecimal("10000.00"));
        dto.setTaxRate(new BigDecimal("0.06"));
        dto.setTaxAmount(new BigDecimal("566.04"));
        dto.setNetAmount(new BigDecimal("9433.96"));

        when(inputInvoiceMapper.selectCount(any(LambdaQueryWrapper.class))).thenReturn(1L);

        // Act
        Result<Long> result = service.create(dto);

        // Assert
        assertFalse("应返回失败状态", result.isSuccess());
        assertTrue("错误消息应包含'已存在'", result.getMessage().contains("已存在"));
        verify(inputInvoiceMapper, never()).insert(any(InputInvoice.class));
    }

    @Test
    public void testDelete_Success() {
        // Arrange
        InputInvoice invoice = new InputInvoice();
        invoice.setId(1L);
        invoice.setStatus("DRAFT");

        when(inputInvoiceMapper.selectById(1L)).thenReturn(invoice);
        when(inputInvoiceMapper.deleteById(1L)).thenReturn(1);

        // Act
        Result<Void> result = service.delete(1L);

        // Assert
        assertTrue("应返回成功状态", result.isSuccess());
        verify(inputInvoiceMapper).deleteById(1L);
    }

    @Test
    public void testDelete_NonDraftRejected() {
        // Arrange
        InputInvoice invoice = new InputInvoice();
        invoice.setId(1L);
        invoice.setStatus("VERIFIED");

        when(inputInvoiceMapper.selectById(1L)).thenReturn(invoice);

        // Act
        Result<Void> result = service.delete(1L);

        // Assert
        assertFalse("应返回失败状态", result.isSuccess());
        assertTrue("错误消息应包含'仅待核验'", result.getMessage().contains("仅待核验"));
        verify(inputInvoiceMapper, never()).deleteById(1L);
    }

    @Test
    public void testVerify_AmountMatch() {
        // Arrange
        InputInvoice invoice = new InputInvoice();
        invoice.setId(1L);
        invoice.setInvoiceNo("INV123456");
        invoice.setPartnerId(1L);
        invoice.setGrossAmount(new BigDecimal("10000.00"));
        invoice.setStatus("DRAFT");
        invoice.setBillId(100L);
        invoice.setCreateBy("testuser");

        Bill bill = new Bill();
        bill.setId(100L);
        bill.setGrossAmount(new BigDecimal("10000.00"));

        when(inputInvoiceMapper.selectById(1L)).thenReturn(invoice);
        when(billMapper.selectById(100L)).thenReturn(bill);
        when(inputInvoiceMapper.update(any(), any())).thenReturn(1);

        // Act
        Result<InvoiceVerifyResultVO> result = service.verify(1L);

        // Assert
        assertTrue("应返回成功状态", result.isSuccess());
        assertEquals("核验结果应为MATCH", "MATCH", result.getData().getVerifyResult());
        assertEquals("差额应为0", new BigDecimal("0.00"), result.getData().getDifference());
        verify(notificationHelper).notify("INVOICE_INPUT_VERIFIED", 1L, "INV123456", "testuser");
    }

    @Test
    public void testVerify_AmountMismatch() {
        // Arrange
        InputInvoice invoice = new InputInvoice();
        invoice.setId(1L);
        invoice.setInvoiceNo("INV123456");
        invoice.setPartnerId(1L);
        invoice.setGrossAmount(new BigDecimal("12000.00"));
        invoice.setStatus("DRAFT");
        invoice.setBillId(100L);
        invoice.setCreateBy("testuser");

        Bill bill = new Bill();
        bill.setId(100L);
        bill.setGrossAmount(new BigDecimal("10000.00"));

        when(inputInvoiceMapper.selectById(1L)).thenReturn(invoice);
        when(billMapper.selectById(100L)).thenReturn(bill);
        when(inputInvoiceMapper.update(any(), any())).thenReturn(1);

        // Act
        Result<InvoiceVerifyResultVO> result = service.verify(1L);

        // Assert
        assertTrue("应返回成功状态", result.isSuccess());
        assertEquals("核验结果应为MISMATCH", "MISMATCH", result.getData().getVerifyResult());
        assertEquals("差额应为2000", new BigDecimal("2000.00"), result.getData().getDifference());
        verify(notificationHelper).notify("INVOICE_INPUT_DISCREPANCY", 1L, "INV123456", "testuser");
    }

    @Test
    public void testVerify_NoMatchingBill() {
        // Arrange
        InputInvoice invoice = new InputInvoice();
        invoice.setId(1L);
        invoice.setInvoiceNo("INV123456");
        invoice.setPartnerId(1L);
        invoice.setGrossAmount(new BigDecimal("10000.00"));
        invoice.setStatus("DRAFT");
        invoice.setBillId(null);
        invoice.setCreateBy("testuser");

        when(inputInvoiceMapper.selectById(1L)).thenReturn(invoice);
        when(billMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(Collections.<Bill>emptyList());
        when(inputInvoiceMapper.update(any(), any())).thenReturn(1);

        // Act
        Result<InvoiceVerifyResultVO> result = service.verify(1L);

        // Assert
        assertTrue("应返回成功状态", result.isSuccess());
        assertEquals("核验结果应为MISMATCH", "MISMATCH", result.getData().getVerifyResult());
        assertEquals("差额应为10000", new BigDecimal("10000.00"), result.getData().getDifference());
        assertTrue("消息应包含'未找到'", result.getData().getMessage().contains("未找到"));
        verify(notificationHelper).notify("INVOICE_INPUT_DISCREPANCY", 1L, "INV123456", "testuser");
    }

    @Test
    public void testHandleDiscrepancy_ForceVerify() {
        // Arrange
        InputInvoice invoice = new InputInvoice();
        invoice.setId(1L);
        invoice.setInvoiceNo("INV123456");
        invoice.setStatus("DISCREPANCY");
        invoice.setBillId(100L);
        invoice.setCreateBy("testuser");

        InputInvoiceDiscrepancyDTO dto = new InputInvoiceDiscrepancyDTO();
        dto.setAction("FORCE_VERIFY");
        dto.setComment("强制核验通过");
        dto.setBillId(null);

        when(inputInvoiceMapper.selectById(1L)).thenReturn(invoice);
        when(inputInvoiceMapper.update(any(), any())).thenReturn(1);

        // Act
        Result<Void> result = service.handleDiscrepancy(1L, dto);

        // Assert
        assertTrue("应返回成功状态", result.isSuccess());
        verify(inputInvoiceMapper).update(any(), any());
        verify(notificationHelper).notify("INVOICE_INPUT_VERIFIED", 1L, "INV123456", "testuser");
    }
}
