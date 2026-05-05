package com.mallmanagesystem.self;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.entity.Bill;
import com.mallmanagesystem.joint.entity.BusinessSettlement;
import com.mallmanagesystem.joint.mapper.BusinessSettlementMapper;
import com.mallmanagesystem.mapper.BillMapper;
import com.mallmanagesystem.self.dto.SelfConsignmentSettlementDTO;
import com.mallmanagesystem.self.service.impl.SelfConsignmentSettlementServiceImpl;
import com.mallmanagesystem.self.vo.SelfConsignmentSettlementVO;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.Before;
import org.junit.Test;

import java.lang.reflect.Field;
import java.math.BigDecimal;

import static org.junit.Assert.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

public class SelfConsignmentSettlementServiceTest {

    private BusinessSettlementMapper settlementMapper;
    private BillMapper billMapper;
    private SelfConsignmentSettlementServiceImpl service;

    @Before
    public void setUp() throws Exception {
        settlementMapper = mock(BusinessSettlementMapper.class);
        billMapper = mock(BillMapper.class);
        service = new SelfConsignmentSettlementServiceImpl(billMapper);

        Field baseMapperField = ServiceImpl.class.getDeclaredField("baseMapper");
        baseMapperField.setAccessible(true);
        baseMapperField.set(service, settlementMapper);

        MybatisConfiguration configuration = new MybatisConfiguration();
        MapperBuilderAssistant bsAssistant = new MapperBuilderAssistant(configuration, "");
        bsAssistant.setCurrentNamespace("com.mallmanagesystem.joint.mapper.BusinessSettlementMapper");
        TableInfoHelper.initTableInfo(bsAssistant, BusinessSettlement.class);

        MapperBuilderAssistant billAssistant = new MapperBuilderAssistant(configuration, "");
        billAssistant.setCurrentNamespace("com.mallmanagesystem.mapper.BillMapper");
        TableInfoHelper.initTableInfo(billAssistant, Bill.class);
    }

    @Test
    public void testCreateSuccess() {
        when(settlementMapper.insert(any(BusinessSettlement.class))).thenAnswer(invocation -> {
            BusinessSettlement bs = (BusinessSettlement) invocation.getArguments()[0];
            bs.setId(1L);
            return 1;
        });

        SelfConsignmentSettlementDTO dto = new SelfConsignmentSettlementDTO();
        dto.setSupplierId(10L);
        dto.setSupplierName("Test Supplier");
        dto.setSettlementMonth("2026-04");
        dto.setTotalQuantity(BigDecimal.valueOf(100));
        dto.setAgreementPrice(BigDecimal.valueOf(50));
        dto.setTotalSales(BigDecimal.valueOf(15000));

        Result<Long> result = service.create(dto);

        assertTrue(result.isSuccess());
        assertEquals(Long.valueOf(1L), result.getData());
        verify(settlementMapper).insert(any(BusinessSettlement.class));
    }

    @Test
    public void testCreateMissingSupplier() {
        SelfConsignmentSettlementDTO dto = new SelfConsignmentSettlementDTO();
        dto.setSupplierId(null);
        dto.setSettlementMonth("2026-04");

        Result<Long> result = service.create(dto);

        assertFalse(result.isSuccess());
        verify(settlementMapper, never()).insert(any(BusinessSettlement.class));
    }

    @Test
    public void testConfirmSuccess() {
        BusinessSettlement settlement = new BusinessSettlement();
        settlement.setId(1L);
        settlement.setStatus("DRAFT");
        settlement.setSupplierId(10L);
        settlement.setPayableAmount(BigDecimal.valueOf(5000));
        settlement.setSettlementNo("CS202605050001");
        settlement.setSettlementMonth("2026-04");
        when(settlementMapper.selectById(1L)).thenReturn(settlement);
        when(settlementMapper.updateById(any(BusinessSettlement.class))).thenReturn(1);
        when(billMapper.insert(any(Bill.class))).thenAnswer(invocation -> {
            Bill bill = (Bill) invocation.getArguments()[0];
            bill.setId(100L);
            return 1;
        });

        Result<Void> result = service.confirm(1L);

        assertTrue(result.isSuccess());
        verify(billMapper).insert(any(Bill.class));
    }

    @Test
    public void testConfirmNonDraftFails() {
        BusinessSettlement settlement = new BusinessSettlement();
        settlement.setId(1L);
        settlement.setStatus("CONFIRMED");
        when(settlementMapper.selectById(1L)).thenReturn(settlement);

        Result<Void> result = service.confirm(1L);

        assertFalse(result.isSuccess());
        verify(billMapper, never()).insert(any(Bill.class));
    }
}
