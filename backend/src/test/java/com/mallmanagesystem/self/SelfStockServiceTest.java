package com.mallmanagesystem.self;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.mallmanagesystem.self.entity.SelfStock;
import com.mallmanagesystem.self.entity.SelfStockBatch;
import com.mallmanagesystem.self.mapper.SelfStockBatchMapper;
import com.mallmanagesystem.self.mapper.SelfStockMapper;
import com.mallmanagesystem.self.mapper.SelfWarehouseMapper;
import com.mallmanagesystem.self.service.ISelfStockService;
import com.mallmanagesystem.self.service.impl.SelfStockServiceImpl;
import com.mallmanagesystem.voucher.core.service.VoucherDraftHelper;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.junit.MockitoJUnitRunner;

import java.lang.reflect.Field;
import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.Assert.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * SelfStockServiceImpl 单元测试 (JUnit 4)
 *
 * @author system
 * @since 2026-05-04
 */
@RunWith(MockitoJUnitRunner.class)
public class SelfStockServiceTest {

    private SelfStockMapper stockMapper;
    private SelfStockBatchMapper batchMapper;
    private SelfStockServiceImpl service;

    @Before
    public void setUp() throws Exception {
        stockMapper = mock(SelfStockMapper.class);
        batchMapper = mock(SelfStockBatchMapper.class);

        service = new SelfStockServiceImpl(stockMapper, batchMapper, mock(SelfWarehouseMapper.class), mock(com.mallmanagesystem.mapper.MerchantProductMapper.class), mock(com.mallmanagesystem.mapper.MerchantProductSkuMapper.class), mock(com.mallmanagesystem.mapper.SysOrganizationMapper.class), mock(com.mallmanagesystem.mapper.SysDeptMapper.class), mock(com.mallmanagesystem.self.mapper.SelfInboundMapper.class), mock(VoucherDraftHelper.class));

        // Initialize TableInfoHelper cache for LambdaQueryWrapper
        MybatisConfiguration configuration = new MybatisConfiguration();

        MapperBuilderAssistant stockAssistant = new MapperBuilderAssistant(configuration, "");
        stockAssistant.setCurrentNamespace("com.mallmanagesystem.self.mapper.SelfStockMapper");
        TableInfoHelper.initTableInfo(stockAssistant, SelfStock.class);

        MapperBuilderAssistant batchAssistant = new MapperBuilderAssistant(configuration, "");
        batchAssistant.setCurrentNamespace("com.mallmanagesystem.self.mapper.SelfStockBatchMapper");
        TableInfoHelper.initTableInfo(batchAssistant, SelfStockBatch.class);
    }

    // ==================== increaseStock ====================

    @Test
    public void testIncreaseStockNewRecord() {
        // Mock: no existing stock
        when(stockMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(null);
        // Mock: insert sets id and returns 1
        when(stockMapper.insert(any(SelfStock.class))).thenAnswer(invocation -> {
            SelfStock entity = (SelfStock) invocation.getArguments()[0];
            entity.setId(1L);
            return 1;
        });
        when(batchMapper.insert(any(SelfStockBatch.class))).thenReturn(1);

        service.increaseStock(1L, null, 1L, 1L, 10, BigDecimal.valueOf(100.00),
                "BATCH001", 1L, 1L, LocalDate.now());

        verify(stockMapper).insert(any(SelfStock.class));
        verify(batchMapper).insert(any(SelfStockBatch.class));
    }

    @Test
    public void testIncreaseStockExisting() {
        // Mock: existing stock
        SelfStock existing = new SelfStock();
        existing.setId(1L);
        existing.setQty(BigDecimal.valueOf(50));
        existing.setAvgCost(BigDecimal.valueOf(90.00));
        existing.setTotalCost(BigDecimal.valueOf(4500.00));
        when(stockMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(existing);
        when(stockMapper.updateById(any(SelfStock.class))).thenReturn(1);
        when(batchMapper.insert(any(SelfStockBatch.class))).thenReturn(1);

        service.increaseStock(1L, null, 1L, 1L, 10, BigDecimal.valueOf(100.00),
                "BATCH001", 1L, 1L, LocalDate.now());

        verify(stockMapper).updateById(any(SelfStock.class));
        verify(batchMapper).insert(any(SelfStockBatch.class));
    }

    // ==================== decreaseStock ====================

    @Test
    public void testDecreaseStockSuccess() {
        // Mock: existing stock
        SelfStock existing = new SelfStock();
        existing.setId(1L);
        existing.setQty(BigDecimal.valueOf(100));
        existing.setAvgCost(BigDecimal.valueOf(90.00));
        existing.setTotalCost(BigDecimal.valueOf(9000.00));
        when(stockMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(existing);
        when(stockMapper.updateById(any(SelfStock.class))).thenReturn(1);
        when(batchMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(null);

        service.decreaseStock(1L, null, 1L, 1L, 10, BigDecimal.valueOf(90.00), null);

        verify(stockMapper).updateById(any(SelfStock.class));
    }

    @Test
    public void testDecreaseStockByBatchNo() {
        // Mock: existing stock
        SelfStock existing = new SelfStock();
        existing.setId(1L);
        existing.setQty(BigDecimal.valueOf(100));
        existing.setAvgCost(BigDecimal.valueOf(90.00));
        existing.setTotalCost(BigDecimal.valueOf(9000.00));
        when(stockMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(existing);
        when(stockMapper.updateById(any(SelfStock.class))).thenReturn(1);

        // Mock: existing batch
        SelfStockBatch batch = new SelfStockBatch();
        batch.setId(1L);
        batch.setRemainingQty(50);
        when(batchMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(batch);
        when(batchMapper.updateById(any(SelfStockBatch.class))).thenReturn(1);

        service.decreaseStock(1L, null, 1L, 1L, 10, BigDecimal.valueOf(90.00), "BATCH001");

        verify(batchMapper).updateById(any(SelfStockBatch.class));
    }

    @Test(expected = RuntimeException.class)
    public void testDecreaseStockNotFound() {
        // Mock: no existing stock
        when(stockMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(null);

        service.decreaseStock(1L, null, 1L, 1L, 10, BigDecimal.valueOf(90.00), null);
    }
}
