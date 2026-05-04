package com.mallmanagesystem.self;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.self.entity.SelfCostAdjustment;
import com.mallmanagesystem.self.entity.SelfStock;
import com.mallmanagesystem.self.mapper.SelfCostAdjustmentMapper;
import com.mallmanagesystem.self.mapper.SelfStockMapper;
import com.mallmanagesystem.self.service.impl.SelfCostAdjustmentServiceImpl;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.Before;
import org.junit.Test;

import java.lang.reflect.Field;
import java.math.BigDecimal;

import static org.junit.Assert.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

/**
 * SelfCostAdjustmentServiceImpl 单元测试 (JUnit 4)
 *
 * @author system
 * @since 2026-05-05
 */
public class SelfCostAdjustmentServiceTest {

    private SelfCostAdjustmentMapper costAdjustmentMapper;
    private SelfStockMapper stockMapper;
    private SelfCostAdjustmentServiceImpl service;

    @Before
    public void setUp() throws Exception {
        costAdjustmentMapper = mock(SelfCostAdjustmentMapper.class);
        stockMapper = mock(SelfStockMapper.class);

        service = new SelfCostAdjustmentServiceImpl(stockMapper);

        // Inject baseMapper via reflection
        Field baseMapperField = ServiceImpl.class.getDeclaredField("baseMapper");
        baseMapperField.setAccessible(true);
        baseMapperField.set(service, costAdjustmentMapper);

        // Initialize TableInfoHelper for all entities used in LambdaQueryWrapper
        MybatisConfiguration configuration = new MybatisConfiguration();

        String[] namespaces = {
                "com.mallmanagesystem.self.mapper.SelfCostAdjustmentMapper",
                "com.mallmanagesystem.self.mapper.SelfStockMapper"
        };
        Class<?>[] entityClasses = { SelfCostAdjustment.class, SelfStock.class };

        for (int i = 0; i < namespaces.length; i++) {
            MapperBuilderAssistant assistant = new MapperBuilderAssistant(configuration, "");
            assistant.setCurrentNamespace(namespaces[i]);
            TableInfoHelper.initTableInfo(assistant, entityClasses[i]);
        }
    }

    @Test
    public void testCreateInternal() {
        when(costAdjustmentMapper.insert(any(SelfCostAdjustment.class))).thenAnswer(invocation -> {
            SelfCostAdjustment entity = (SelfCostAdjustment) invocation.getArguments()[0];
            entity.setId(800L);
            return 1;
        });

        SelfCostAdjustment entity = new SelfCostAdjustment();
        entity.setOrgId(1L);
        entity.setWarehouseId(1L);
        entity.setSkuId(101L);
        entity.setSkuCode("SKU001");
        entity.setSkuName("商品A");
        entity.setSourceType("NEGATIVE_STOCK_INBOUND");
        entity.setQty(10);
        entity.setOriginalCost(new BigDecimal("50.00"));
        entity.setActualCost(new BigDecimal("55.00"));

        Result<Long> result = service.createInternal(entity);

        assertTrue(result.isSuccess());
        assertEquals(Long.valueOf(800L), result.getData());
        assertEquals(new BigDecimal("5.00"), entity.getDiffAmount());  // 55 - 50 = 5
        assertEquals(new BigDecimal("50.00"), entity.getTotalAdjustment());  // 5 * 10 = 50
        verify(costAdjustmentMapper).insert(any(SelfCostAdjustment.class));
    }

    @Test
    public void testConfirmUpdatesAvgCost() {
        SelfCostAdjustment adjustment = new SelfCostAdjustment();
        adjustment.setId(1L);
        adjustment.setWarehouseId(1L);
        adjustment.setSkuId(101L);
        adjustment.setTotalAdjustment(new BigDecimal("50.00"));
        adjustment.setStatus("DRAFT");
        when(costAdjustmentMapper.selectById(1L)).thenReturn(adjustment);
        when(costAdjustmentMapper.updateById(any(SelfCostAdjustment.class))).thenReturn(1);

        SelfStock stock = new SelfStock();
        stock.setId(100L);
        stock.setQty(new BigDecimal("10"));
        stock.setTotalCost(new BigDecimal("1000.00"));
        stock.setAvgCost(new BigDecimal("100.00"));
        when(stockMapper.selectOne(any())).thenReturn(stock);
        when(stockMapper.updateById(any(SelfStock.class))).thenReturn(1);

        Result<Void> result = service.confirm(1L);

        assertTrue(result.isSuccess());
        // Verify stockMapper.updateById called with updated totalCost and avgCost
        verify(stockMapper).updateById(argThat(s ->
                s.getTotalCost().compareTo(new BigDecimal("1050.00")) == 0 &&  // 1000 + 50
                s.getAvgCost().compareTo(new BigDecimal("105.00")) == 0  // 1050 / 10
        ));
        verify(costAdjustmentMapper).updateById(argThat(a ->
                "CONFIRMED".equals(a.getStatus())
        ));
    }
}
