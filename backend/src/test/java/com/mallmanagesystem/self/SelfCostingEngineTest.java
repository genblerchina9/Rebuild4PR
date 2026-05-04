package com.mallmanagesystem.self;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.mallmanagesystem.self.dto.CostingResult;
import com.mallmanagesystem.self.entity.SelfCostingConfig;
import com.mallmanagesystem.self.entity.SelfStock;
import com.mallmanagesystem.self.entity.SelfStockBatch;
import com.mallmanagesystem.self.mapper.SelfCostingConfigMapper;
import com.mallmanagesystem.self.mapper.SelfStockBatchMapper;
import com.mallmanagesystem.self.mapper.SelfStockMapper;
import com.mallmanagesystem.self.service.SelfCostingEngine;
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

/**
 * SelfCostingEngine 单元测试 (JUnit 4)
 */
public class SelfCostingEngineTest {

    private SelfCostingConfigMapper costingConfigMapper;
    private SelfStockMapper stockMapper;
    private SelfStockBatchMapper batchMapper;
    private SelfCostingEngine engine;

    @Before
    public void setUp() {
        costingConfigMapper = mock(SelfCostingConfigMapper.class);
        stockMapper = mock(SelfStockMapper.class);
        batchMapper = mock(SelfStockBatchMapper.class);

        engine = new SelfCostingEngine(costingConfigMapper, stockMapper, batchMapper);

        // Initialize TableInfoHelper for LambdaQueryWrapper
        MybatisConfiguration configuration = new MybatisConfiguration();

        MapperBuilderAssistant configAssistant = new MapperBuilderAssistant(configuration, "");
        configAssistant.setCurrentNamespace("com.mallmanagesystem.self.mapper.SelfCostingConfigMapper");
        TableInfoHelper.initTableInfo(configAssistant, SelfCostingConfig.class);

        MapperBuilderAssistant stockAssistant = new MapperBuilderAssistant(configuration, "");
        stockAssistant.setCurrentNamespace("com.mallmanagesystem.self.mapper.SelfStockMapper");
        TableInfoHelper.initTableInfo(stockAssistant, SelfStock.class);

        MapperBuilderAssistant batchAssistant = new MapperBuilderAssistant(configuration, "");
        batchAssistant.setCurrentNamespace("com.mallmanagesystem.self.mapper.SelfStockBatchMapper");
        TableInfoHelper.initTableInfo(batchAssistant, SelfStockBatch.class);
    }

    // ==================== FIFO ====================

    @Test
    public void testFIFO_SingleBatchCoversAll() {
        // No SKU-level config → default FIFO
        when(costingConfigMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(null);

        SelfStockBatch batch = new SelfStockBatch();
        batch.setId(100L);
        batch.setBatchNo("B001");
        batch.setRemainingQty(20);
        batch.setUnitCost(BigDecimal.valueOf(50.00));
        batch.setInboundDate(LocalDate.of(2026, 5, 1));
        when(batchMapper.selectList(any(LambdaQueryWrapper.class)))
                .thenReturn(Collections.singletonList(batch));

        CostingResult result = engine.resolveCost(1L, 1L, 10);

        assertEquals("FIFO", result.getCostingMethodUsed());
        assertEquals(1, result.getLines().size());
        assertEquals(10, result.getLines().get(0).getQty());
        assertEquals(BigDecimal.valueOf(50.00), result.getLines().get(0).getUnitCost());
        assertEquals(0, BigDecimal.valueOf(500.0000).compareTo(result.getTotalCost()));
    }

    @Test
    public void testFIFO_CrossBatch() {
        when(costingConfigMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(null);

        SelfStockBatch batch1 = new SelfStockBatch();
        batch1.setId(101L);
        batch1.setBatchNo("B001");
        batch1.setRemainingQty(5);
        batch1.setUnitCost(BigDecimal.valueOf(40.00));
        batch1.setInboundDate(LocalDate.of(2026, 4, 1));

        SelfStockBatch batch2 = new SelfStockBatch();
        batch2.setId(102L);
        batch2.setBatchNo("B002");
        batch2.setRemainingQty(10);
        batch2.setUnitCost(BigDecimal.valueOf(60.00));
        batch2.setInboundDate(LocalDate.of(2026, 4, 15));

        when(batchMapper.selectList(any(LambdaQueryWrapper.class)))
                .thenReturn(Arrays.asList(batch1, batch2));

        CostingResult result = engine.resolveCost(1L, 1L, 10);

        assertEquals("FIFO", result.getCostingMethodUsed());
        assertEquals(2, result.getLines().size());

        // First batch: 5 units @ 40 = 200
        assertEquals(5, result.getLines().get(0).getQty());
        assertEquals(0, BigDecimal.valueOf(200.0000).compareTo(result.getLines().get(0).getLineCost()));

        // Second batch: 5 units @ 60 = 300
        assertEquals(5, result.getLines().get(1).getQty());
        assertEquals(0, BigDecimal.valueOf(300.0000).compareTo(result.getLines().get(1).getLineCost()));

        // Total: 500
        assertEquals(0, BigDecimal.valueOf(500.0000).compareTo(result.getTotalCost()));
    }

    @Test(expected = RuntimeException.class)
    public void testFIFO_InsufficientStock() {
        when(costingConfigMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(null);

        SelfStockBatch batch = new SelfStockBatch();
        batch.setId(100L);
        batch.setBatchNo("B001");
        batch.setRemainingQty(3);
        batch.setUnitCost(BigDecimal.valueOf(50.00));
        batch.setInboundDate(LocalDate.of(2026, 5, 1));
        when(batchMapper.selectList(any(LambdaQueryWrapper.class)))
                .thenReturn(Collections.singletonList(batch));

        // Request 10 but only 3 available
        engine.resolveCost(1L, 1L, 10);
    }

    @Test(expected = RuntimeException.class)
    public void testFIFO_EmptyStock() {
        when(costingConfigMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(null);
        when(batchMapper.selectList(any(LambdaQueryWrapper.class)))
                .thenReturn(Collections.emptyList());

        engine.resolveCost(1L, 1L, 5);
    }

    // ==================== WA (Weighted Average) ====================

    @Test
    public void testWA_UsesAvgCost() {
        SelfCostingConfig config = new SelfCostingConfig();
        config.setCostingMethod("WA");
        when(costingConfigMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(config);

        SelfStock stock = new SelfStock();
        stock.setAvgCost(BigDecimal.valueOf(45.50));
        when(stockMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(stock);

        CostingResult result = engine.resolveCost(1L, 1L, 8);

        assertEquals("WA", result.getCostingMethodUsed());
        assertEquals(1, result.getLines().size());
        assertEquals(8, result.getLines().get(0).getQty());
        assertEquals(0, BigDecimal.valueOf(45.50).compareTo(result.getLines().get(0).getUnitCost()));
        assertEquals(0, BigDecimal.valueOf(364.0000).compareTo(result.getTotalCost()));
    }

    @Test(expected = RuntimeException.class)
    public void testWA_AvgCostZero() {
        SelfCostingConfig config = new SelfCostingConfig();
        config.setCostingMethod("WA");
        when(costingConfigMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(config);

        SelfStock stock = new SelfStock();
        stock.setAvgCost(BigDecimal.ZERO);
        when(stockMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(stock);

        engine.resolveCost(1L, 1L, 5);
    }

    // ==================== Config Resolution ====================

    @Test
    public void testSKUConfigOverridesDefault() {
        // SKU-level config returns WA
        SelfCostingConfig skuConfig = new SelfCostingConfig();
        skuConfig.setCostingMethod("WA");
        when(costingConfigMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(skuConfig);

        SelfStock stock = new SelfStock();
        stock.setAvgCost(BigDecimal.valueOf(30.00));
        when(stockMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(stock);

        CostingResult result = engine.resolveCost(1L, 1L, 2);

        // Should use WA, not default FIFO
        assertEquals("WA", result.getCostingMethodUsed());
    }

    @Test
    public void testDefaultFallbackToFIFO() {
        // No config at all → default FIFO
        when(costingConfigMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(null);

        SelfStockBatch batch = new SelfStockBatch();
        batch.setId(100L);
        batch.setBatchNo("B001");
        batch.setRemainingQty(10);
        batch.setUnitCost(BigDecimal.valueOf(20.00));
        batch.setInboundDate(LocalDate.of(2026, 5, 1));
        when(batchMapper.selectList(any(LambdaQueryWrapper.class)))
                .thenReturn(Collections.singletonList(batch));

        CostingResult result = engine.resolveCost(1L, 1L, 5);

        assertEquals("FIFO", result.getCostingMethodUsed());
    }
}
