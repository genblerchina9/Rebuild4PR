package com.mallmanagesystem.self;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.entity.Bill;
import com.mallmanagesystem.entity.PaymentRecord;
import com.mallmanagesystem.mapper.BillMapper;
import com.mallmanagesystem.mapper.PaymentRecordMapper;
import com.mallmanagesystem.self.dto.SelfPaymentSubmitDTO;
import com.mallmanagesystem.self.service.impl.SelfPaymentServiceImpl;
import com.mallmanagesystem.voucher.core.service.VoucherDraftHelper;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.Before;
import org.junit.Test;

import java.math.BigDecimal;

import static org.junit.Assert.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

public class SelfPaymentServiceTest {

    private PaymentRecordMapper paymentRecordMapper;
    private BillMapper billMapper;
    private VoucherDraftHelper voucherDraftHelper;
    private SelfPaymentServiceImpl service;

    @Before
    public void setUp() {
        paymentRecordMapper = mock(PaymentRecordMapper.class);
        billMapper = mock(BillMapper.class);
        voucherDraftHelper = mock(VoucherDraftHelper.class);
        service = new SelfPaymentServiceImpl(paymentRecordMapper, billMapper, voucherDraftHelper);

        MybatisConfiguration configuration = new MybatisConfiguration();
        MapperBuilderAssistant prAssistant = new MapperBuilderAssistant(configuration, "");
        prAssistant.setCurrentNamespace("com.mallmanagesystem.mapper.PaymentRecordMapper");
        TableInfoHelper.initTableInfo(prAssistant, PaymentRecord.class);

        MapperBuilderAssistant billAssistant = new MapperBuilderAssistant(configuration, "");
        billAssistant.setCurrentNamespace("com.mallmanagesystem.mapper.BillMapper");
        TableInfoHelper.initTableInfo(billAssistant, Bill.class);
    }

    @Test
    public void testSubmitPaymentSuccess() {
        Bill bill = new Bill();
        bill.setId(1L);
        bill.setDirection("PAYABLE");
        when(billMapper.selectById(1L)).thenReturn(bill);
        when(paymentRecordMapper.insert(any(PaymentRecord.class))).thenAnswer(invocation -> {
            PaymentRecord r = (PaymentRecord) invocation.getArguments()[0];
            r.setId(100L);
            return 1;
        });

        SelfPaymentSubmitDTO dto = new SelfPaymentSubmitDTO();
        dto.setBillId(1L);
        dto.setSupplierId(10L);
        dto.setAmount(BigDecimal.valueOf(5000));
        dto.setPaymentMethod("BANK");
        dto.setPaymentDate("2026-05-05");

        Result<Long> result = service.submitPayment(dto);

        assertTrue(result.isSuccess());
        assertEquals(Long.valueOf(100L), result.getData());
        verify(paymentRecordMapper).insert(any(PaymentRecord.class));
    }

    @Test
    public void testSubmitPaymentMissingBillId() {
        SelfPaymentSubmitDTO dto = new SelfPaymentSubmitDTO();
        dto.setBillId(null);
        dto.setAmount(BigDecimal.valueOf(1000));

        Result<Long> result = service.submitPayment(dto);

        assertFalse(result.isSuccess());
        verify(paymentRecordMapper, never()).insert(any(PaymentRecord.class));
    }

    @Test
    public void testSubmitPaymentInvalidAmount() {
        SelfPaymentSubmitDTO dto = new SelfPaymentSubmitDTO();
        dto.setBillId(1L);
        dto.setAmount(BigDecimal.ZERO);

        Result<Long> result = service.submitPayment(dto);

        assertFalse(result.isSuccess());
    }

    @Test
    public void testConfirmPaymentSuccess() {
        PaymentRecord record = new PaymentRecord();
        record.setId(100L);
        record.setStatus("PENDING");
        record.setTotalAmount(BigDecimal.valueOf(5000));
        when(paymentRecordMapper.selectById(100L)).thenReturn(record);
        when(paymentRecordMapper.update(any(), any())).thenReturn(1);

        Result<Void> result = service.confirmPayment(100L);

        assertTrue(result.isSuccess());
        verify(voucherDraftHelper).pushDraft(any(), any());
    }
}
