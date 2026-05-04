package com.mallmanagesystem.self;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.entity.Bill;
import com.mallmanagesystem.mapper.BillMapper;
import com.mallmanagesystem.self.dto.SelfPayableQueryDTO;
import com.mallmanagesystem.self.service.impl.SelfPayableServiceImpl;
import com.mallmanagesystem.self.vo.SelfPayableSummaryVO;
import com.mallmanagesystem.self.vo.SelfPayableVO;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.Before;
import org.junit.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.Collections;

import static org.junit.Assert.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

public class SelfPayableServiceTest {

    private BillMapper billMapper;
    private SelfPayableServiceImpl service;

    @Before
    public void setUp() {
        billMapper = mock(BillMapper.class);
        service = new SelfPayableServiceImpl(billMapper);

        MybatisConfiguration configuration = new MybatisConfiguration();
        MapperBuilderAssistant assistant = new MapperBuilderAssistant(configuration, "");
        assistant.setCurrentNamespace("com.mallmanagesystem.mapper.BillMapper");
        TableInfoHelper.initTableInfo(assistant, Bill.class);
    }

    @Test
    public void testPageReturnsPayableBills() {
        Bill bill = new Bill();
        bill.setId(1L);
        bill.setDirection("PAYABLE");
        bill.setBillSource("SELF_PURCHASE");
        bill.setGrossAmount(BigDecimal.valueOf(10000));
        bill.setPaidAmount(BigDecimal.valueOf(3000));
        bill.setStatus("PARTIAL");

        when(billMapper.selectPage(any(), any(LambdaQueryWrapper.class))).thenAnswer(invocation -> {
            com.baomidou.mybatisplus.extension.plugins.pagination.Page<Bill> page = invocation.getArgument(0);
            page.setRecords(Collections.singletonList(bill));
            page.setTotal(1);
            return page;
        });

        SelfPayableQueryDTO dto = new SelfPayableQueryDTO();
        Result result = service.page(dto);

        assertTrue(result.isSuccess());
    }

    @Test
    public void testSummaryCalculatesCorrectly() {
        Bill b1 = new Bill();
        b1.setGrossAmount(BigDecimal.valueOf(10000));
        b1.setPaidAmount(BigDecimal.valueOf(3000));
        b1.setStatus("PARTIAL");

        Bill b2 = new Bill();
        b2.setGrossAmount(BigDecimal.valueOf(5000));
        b2.setPaidAmount(BigDecimal.valueOf(5000));
        b2.setStatus("PAID");

        Bill b3 = new Bill();
        b3.setGrossAmount(BigDecimal.valueOf(8000));
        b3.setPaidAmount(BigDecimal.ZERO);
        b3.setStatus("OVERDUE");
        b3.setDueDate(LocalDate.now().minusDays(10));

        when(billMapper.selectList(any(LambdaQueryWrapper.class)))
                .thenReturn(Arrays.asList(b1, b2, b3));

        Result<SelfPayableSummaryVO> result = service.summary();

        assertTrue(result.isSuccess());
        SelfPayableSummaryVO vo = result.getData();
        assertEquals(0, BigDecimal.valueOf(23000).compareTo(vo.getTotalPayable()));
        assertEquals(0, BigDecimal.valueOf(8000).compareTo(vo.getTotalPaid()));
        assertEquals(0, BigDecimal.valueOf(15000).compareTo(vo.getTotalUnpaid()));
        assertEquals(0, BigDecimal.valueOf(8000).compareTo(vo.getOverdueAmount()));
    }

    @Test
    public void testOverdueReturnsUnpaidBeforeDueDate() {
        Bill overdue = new Bill();
        overdue.setId(1L);
        overdue.setDirection("PAYABLE");
        overdue.setBillSource("SELF_PURCHASE");
        overdue.setDueDate(LocalDate.now().minusDays(5));
        overdue.setStatus("PENDING");
        overdue.setGrossAmount(BigDecimal.valueOf(5000));

        when(billMapper.selectList(any(LambdaQueryWrapper.class)))
                .thenReturn(Collections.singletonList(overdue));

        Result result = service.overdue();

        assertTrue(result.isSuccess());
    }

    @Test
    public void testAgingReturnsUnpaidBills() {
        Bill b = new Bill();
        b.setId(1L);
        b.setDirection("PAYABLE");
        b.setBillSource("SELF_PURCHASE");
        b.setStatus("PENDING");
        b.setDueDate(LocalDate.now().plusDays(10));
        b.setGrossAmount(BigDecimal.valueOf(5000));

        when(billMapper.selectList(any(LambdaQueryWrapper.class)))
                .thenReturn(Collections.singletonList(b));

        Result result = service.aging();

        assertTrue(result.isSuccess());
    }
}
