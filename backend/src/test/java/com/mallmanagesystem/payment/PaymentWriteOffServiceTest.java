package com.mallmanagesystem.payment;

import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.dto.PaymentOutDTO;
import com.mallmanagesystem.dto.PaymentWriteOffDTO;
import com.mallmanagesystem.entity.PaymentRecord;
import com.mallmanagesystem.mapper.BillMapper;
import com.mallmanagesystem.mapper.PaymentRecordBillMapper;
import com.mallmanagesystem.mapper.PaymentRecordMapper;
import com.mallmanagesystem.service.impl.PaymentWriteOffServiceImpl;
import com.mallmanagesystem.vo.PaymentWriteOffVO;
import org.junit.Before;
import org.junit.Test;

import java.math.BigDecimal;
import java.util.ArrayList;

import static org.junit.Assert.*;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

public class PaymentWriteOffServiceTest {

    private PaymentWriteOffServiceImpl service;
    private BillMapper billMapper;
    private PaymentRecordMapper paymentRecordMapper;
    private PaymentRecordBillMapper paymentRecordBillMapper;

    @Before
    public void setUp() {
        billMapper = mock(BillMapper.class);
        paymentRecordMapper = mock(PaymentRecordMapper.class);
        paymentRecordBillMapper = mock(PaymentRecordBillMapper.class);
        service = new PaymentWriteOffServiceImpl(billMapper, paymentRecordMapper, paymentRecordBillMapper);
    }

    @Test
    public void testCreatePaymentOut() {
        PaymentOutDTO dto = new PaymentOutDTO();
        dto.setPartnerId(1L);
        dto.setPaymentDate("2026-05-04");
        dto.setPaymentMethod("BANK");
        dto.setTotalAmount(new BigDecimal("10000.00"));
        dto.setTaxRate(new BigDecimal("0.06"));

        Result<Long> result = service.createPaymentOut(dto);
        assertEquals("应返回成功状态", 200, result.getCode());
        assertTrue("应返回成功结果", result.isSuccess());
    }

    @Test
    public void testCreatePaymentOutZeroTax() {
        PaymentOutDTO dto = new PaymentOutDTO();
        dto.setPartnerId(1L);
        dto.setTotalAmount(new BigDecimal("5000.00"));
        dto.setTaxRate(BigDecimal.ZERO);

        Result<Long> result = service.createPaymentOut(dto);
        assertEquals("应返回成功状态", 200, result.getCode());
        assertTrue("应返回成功结果", result.isSuccess());
    }

    @Test
    public void testWriteOffRejectsNonConfirmed() {
        PaymentRecord record = new PaymentRecord();
        record.setId(100L);
        record.setStatus("PENDING");

        when(paymentRecordMapper.selectById(100L)).thenReturn(record);

        PaymentWriteOffDTO dto = new PaymentWriteOffDTO();
        dto.setPaymentRecordId(100L);
        dto.setItems(new ArrayList<PaymentWriteOffDTO.WriteOffItem>());

        Result<PaymentWriteOffVO> result = service.writeOff(dto);
        assertFalse("非确认状态应返回错误", result.isSuccess());
        assertNotNull("应返回错误消息", result.getMessage());
    }

    @Test
    public void testWriteOffRejectsNullRecord() {
        when(paymentRecordMapper.selectById(100L)).thenReturn(null);

        PaymentWriteOffDTO dto = new PaymentWriteOffDTO();
        dto.setPaymentRecordId(100L);
        dto.setItems(new ArrayList<PaymentWriteOffDTO.WriteOffItem>());

        Result<PaymentWriteOffVO> result = service.writeOff(dto);
        assertFalse("空记录应返回错误", result.isSuccess());
        assertNotNull("应返回错误消息", result.getMessage());
    }
}
