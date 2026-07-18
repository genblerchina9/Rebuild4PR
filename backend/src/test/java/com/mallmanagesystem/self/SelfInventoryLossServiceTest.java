package com.mallmanagesystem.self;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.self.dto.SelfInventoryLossDTO;
import com.mallmanagesystem.self.entity.SelfInventoryLoss;
import com.mallmanagesystem.self.mapper.SelfInventoryLossMapper;
import com.mallmanagesystem.self.service.ISelfStockService;
import com.mallmanagesystem.self.service.impl.SelfInventoryLossServiceImpl;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.Before;
import org.junit.Test;

import java.lang.reflect.Field;
import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.Assert.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

/**
 * SelfInventoryLossServiceImpl 单元测试 (JUnit 4)
 *
 * @author system
 * @since 2026-05-05
 */
public class SelfInventoryLossServiceTest {

    private SelfInventoryLossMapper lossMapper;
    private ISelfStockService stockService;
    private SelfInventoryLossServiceImpl service;

    @Before
    public void setUp() throws Exception {
        lossMapper = mock(SelfInventoryLossMapper.class);
        stockService = mock(ISelfStockService.class);

        service = new SelfInventoryLossServiceImpl(stockService);

        // Inject baseMapper via reflection
        Field baseMapperField = ServiceImpl.class.getDeclaredField("baseMapper");
        baseMapperField.setAccessible(true);
        baseMapperField.set(service, lossMapper);

        // Initialize TableInfoHelper for SelfInventoryLoss
        MybatisConfiguration configuration = new MybatisConfiguration();
        MapperBuilderAssistant assistant = new MapperBuilderAssistant(configuration, "");
        assistant.setCurrentNamespace("com.mallmanagesystem.self.mapper.SelfInventoryLossMapper");
        TableInfoHelper.initTableInfo(assistant, SelfInventoryLoss.class);
    }

    @Test
    public void testCreateManual() {
        when(lossMapper.selectOne(any())).thenReturn(null);
        when(lossMapper.insert(any(SelfInventoryLoss.class))).thenAnswer(invocation -> {
            SelfInventoryLoss entity = (SelfInventoryLoss) invocation.getArguments()[0];
            entity.setId(700L);
            return 1;
        });

        SelfInventoryLossDTO dto = new SelfInventoryLossDTO();
        dto.setWarehouseId(1L);
        dto.setSkuId(101L);
        dto.setSkuCode("SKU001");
        dto.setSkuName("商品A");
        dto.setLossType("MANUAL");
        dto.setLossDate("2026-05-04");
        dto.setQty(-5);
        dto.setUnitCost(new BigDecimal("100.00"));

        Result<Long> result = service.create(dto);

        assertTrue(result.isSuccess());
        assertEquals(Long.valueOf(700L), result.getData());
        verify(lossMapper).insert(any(SelfInventoryLoss.class));
    }

    @Test
    public void testConfirmDecreasesStock() {
        SelfInventoryLoss loss = new SelfInventoryLoss();
        loss.setId(1L);
        loss.setOrgId(1L);
        loss.setWarehouseId(1L);
        loss.setSkuId(101L);
        loss.setQty(-5);
        loss.setUnitCost(new BigDecimal("100.00"));
        loss.setStatus("DRAFT");
        when(lossMapper.selectById(1L)).thenReturn(loss);
        when(lossMapper.updateById(any(SelfInventoryLoss.class))).thenReturn(1);

        Result<Void> result = service.confirm(1L);

        assertTrue(result.isSuccess());
        // Verify decreaseStock called with Math.abs(-5) = 5
        verify(stockService).decreaseStock(
                eq(1L), eq(null), eq(1L), eq(101L), eq(5),
                eq(new BigDecimal("100.00")), eq(null));
    }

    @Test
    public void testConfirmIncreasesStock() {
        SelfInventoryLoss loss = new SelfInventoryLoss();
        loss.setId(1L);
        loss.setOrgId(1L);
        loss.setWarehouseId(1L);
        loss.setSkuId(101L);
        loss.setQty(3);  // 盘盈
        loss.setUnitCost(new BigDecimal("100.00"));
        loss.setStatus("DRAFT");
        when(lossMapper.selectById(1L)).thenReturn(loss);
        when(lossMapper.updateById(any(SelfInventoryLoss.class))).thenReturn(1);

        Result<Void> result = service.confirm(1L);

        assertTrue(result.isSuccess());
        // Verify increaseStock called with qty=3
        verify(stockService).increaseStock(
                eq(1L), eq(null), eq(1L), eq(101L), eq(3),
                eq(new BigDecimal("100.00")), eq(null),
                eq(null), eq(null), any(LocalDate.class));
    }
}
