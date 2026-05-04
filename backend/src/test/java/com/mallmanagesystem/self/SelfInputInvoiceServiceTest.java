package com.mallmanagesystem.self;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.entity.Bill;
import com.mallmanagesystem.mapper.BillMapper;
import com.mallmanagesystem.self.dto.SelfInputInvoiceDTO;
import com.mallmanagesystem.self.entity.SelfInputInvoice;
import com.mallmanagesystem.self.mapper.SelfInputInvoiceMapper;
import com.mallmanagesystem.self.service.impl.SelfInputInvoiceServiceImpl;
import com.mallmanagesystem.self.vo.SelfInputInvoiceVO;
import com.mallmanagesystem.voucher.core.service.VoucherDraftHelper;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.Before;
import org.junit.Test;

import java.lang.reflect.Field;
import java.math.BigDecimal;

import static org.junit.Assert.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

public class SelfInputInvoiceServiceTest {

    private SelfInputInvoiceMapper invoiceMapper;
    private BillMapper billMapper;
    private VoucherDraftHelper voucherDraftHelper;
    private SelfInputInvoiceServiceImpl service;

    @Before
    public void setUp() throws Exception {
        invoiceMapper = mock(SelfInputInvoiceMapper.class);
        billMapper = mock(BillMapper.class);
        voucherDraftHelper = mock(VoucherDraftHelper.class);

        service = new SelfInputInvoiceServiceImpl(billMapper, voucherDraftHelper);

        Field baseMapperField = ServiceImpl.class.getDeclaredField("baseMapper");
        baseMapperField.setAccessible(true);
        baseMapperField.set(service, invoiceMapper);

        MybatisConfiguration configuration = new MybatisConfiguration();
        MapperBuilderAssistant assistant = new MapperBuilderAssistant(configuration, "");
        assistant.setCurrentNamespace("com.mallmanagesystem.self.mapper.SelfInputInvoiceMapper");
        TableInfoHelper.initTableInfo(assistant, SelfInputInvoice.class);
    }

    @Test
    public void testCreateSuccess() {
        when(invoiceMapper.selectCount(any(LambdaQueryWrapper.class))).thenReturn(0L);
        when(invoiceMapper.insert(any(SelfInputInvoice.class))).thenAnswer(invocation -> {
            SelfInputInvoice inv = (SelfInputInvoice) invocation.getArguments()[0];
            inv.setId(1L);
            return 1;
        });

        SelfInputInvoiceDTO dto = new SelfInputInvoiceDTO();
        dto.setInvoiceNo("INV001");
        dto.setInvoiceCategory("SPECIAL");
        dto.setSupplierId(10L);
        dto.setSupplierName("Test Supplier");
        dto.setGrossAmount(BigDecimal.valueOf(10000.00));
        dto.setTaxRate(BigDecimal.valueOf(0.06));
        dto.setTaxAmount(BigDecimal.valueOf(566.04));
        dto.setNetAmount(BigDecimal.valueOf(9433.96));
        dto.setInvoiceDate("2026-05-05");

        Result<Long> result = service.create(dto);

        assertTrue(result.isSuccess());
        assertEquals(Long.valueOf(1L), result.getData());
        verify(invoiceMapper).insert(any(SelfInputInvoice.class));
    }

    @Test
    public void testCreateDuplicateInvoiceNo() {
        when(invoiceMapper.selectCount(any(LambdaQueryWrapper.class))).thenReturn(1L);

        SelfInputInvoiceDTO dto = new SelfInputInvoiceDTO();
        dto.setInvoiceNo("INV001");
        dto.setInvoiceCategory("SPECIAL");
        dto.setGrossAmount(BigDecimal.valueOf(1000));

        Result<Long> result = service.create(dto);

        assertFalse(result.isSuccess());
        assertTrue(result.getMessage().contains("已存在"));
        verify(invoiceMapper, never()).insert(any(SelfInputInvoice.class));
    }

    @Test
    public void testVerifyMatch() {
        SelfInputInvoice invoice = new SelfInputInvoice();
        invoice.setId(1L);
        invoice.setInvoiceNo("INV001");
        invoice.setBillId(100L);
        invoice.setGrossAmount(BigDecimal.valueOf(10000.00));
        invoice.setStatus("DRAFT");
        when(invoiceMapper.selectById(1L)).thenReturn(invoice);
        when(invoiceMapper.updateById(any(SelfInputInvoice.class))).thenReturn(1);

        Bill bill = new Bill();
        bill.setId(100L);
        bill.setGrossAmount(BigDecimal.valueOf(10000.00));
        when(billMapper.selectById(100L)).thenReturn(bill);

        Result<SelfInputInvoiceVO> result = service.verify(1L);

        assertTrue(result.isSuccess());
        assertEquals("MATCH", result.getData().getVerifyResult());
        assertEquals("VERIFIED", result.getData().getStatus());
        verify(voucherDraftHelper).pushDraft(any(), any());
    }

    @Test
    public void testVerifyMismatch() {
        SelfInputInvoice invoice = new SelfInputInvoice();
        invoice.setId(1L);
        invoice.setInvoiceNo("INV001");
        invoice.setBillId(100L);
        invoice.setGrossAmount(BigDecimal.valueOf(12000.00));
        invoice.setStatus("DRAFT");
        when(invoiceMapper.selectById(1L)).thenReturn(invoice);
        when(invoiceMapper.updateById(any(SelfInputInvoice.class))).thenReturn(1);

        Bill bill = new Bill();
        bill.setId(100L);
        bill.setGrossAmount(BigDecimal.valueOf(10000.00));
        when(billMapper.selectById(100L)).thenReturn(bill);

        Result<SelfInputInvoiceVO> result = service.verify(1L);

        assertTrue(result.isSuccess());
        assertEquals("MISMATCH", result.getData().getVerifyResult());
        assertEquals("VERIFIED", result.getData().getStatus());
    }
}
