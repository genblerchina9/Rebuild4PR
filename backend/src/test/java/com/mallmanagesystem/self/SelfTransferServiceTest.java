package com.mallmanagesystem.self;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.self.dto.SelfTransferDTO;
import com.mallmanagesystem.self.dto.SelfTransferItemDTO;
import com.mallmanagesystem.self.entity.SelfTransfer;
import com.mallmanagesystem.self.entity.SelfTransferItem;
import com.mallmanagesystem.self.mapper.SelfTransferItemMapper;
import com.mallmanagesystem.self.mapper.SelfTransferMapper;
import com.mallmanagesystem.self.service.ISelfStockService;
import com.mallmanagesystem.self.service.impl.SelfTransferServiceImpl;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.Before;
import org.junit.Test;

import java.lang.reflect.Field;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

/**
 * SelfTransferServiceImpl 单元测试 (JUnit 4)
 *
 * @author system
 * @since 2026-05-05
 */
public class SelfTransferServiceTest {

    private SelfTransferMapper transferMapper;
    private SelfTransferItemMapper transferItemMapper;
    private ISelfStockService stockService;
    private SelfTransferServiceImpl service;

    @Before
    public void setUp() throws Exception {
        transferMapper = mock(SelfTransferMapper.class);
        transferItemMapper = mock(SelfTransferItemMapper.class);
        stockService = mock(ISelfStockService.class);

        service = new SelfTransferServiceImpl(transferItemMapper, stockService);

        // Inject baseMapper via reflection
        Field baseMapperField = ServiceImpl.class.getDeclaredField("baseMapper");
        baseMapperField.setAccessible(true);
        baseMapperField.set(service, transferMapper);

        // Initialize TableInfoHelper for all entities used in LambdaQueryWrapper
        MybatisConfiguration configuration = new MybatisConfiguration();

        String[] namespaces = {
                "com.mallmanagesystem.self.mapper.SelfTransferMapper",
                "com.mallmanagesystem.self.mapper.SelfTransferItemMapper"
        };
        Class<?>[] entityClasses = { SelfTransfer.class, SelfTransferItem.class };

        for (int i = 0; i < namespaces.length; i++) {
            MapperBuilderAssistant assistant = new MapperBuilderAssistant(configuration, "");
            assistant.setCurrentNamespace(namespaces[i]);
            TableInfoHelper.initTableInfo(assistant, entityClasses[i]);
        }
    }

    @Test
    public void testCreateSuccess() {
        when(transferMapper.selectOne(any())).thenReturn(null);
        when(transferMapper.insert(any(SelfTransfer.class))).thenAnswer(invocation -> {
            SelfTransfer entity = (SelfTransfer) invocation.getArguments()[0];
            entity.setId(500L);
            return 1;
        });
        when(transferItemMapper.insert(any(SelfTransferItem.class))).thenReturn(1);

        SelfTransferDTO dto = new SelfTransferDTO();
        dto.setSourceWarehouseId(1L);
        dto.setTargetWarehouseId(2L);
        dto.setTransferDate("2026-05-04");

        List<SelfTransferItemDTO> items = new ArrayList<>();
        SelfTransferItemDTO item = new SelfTransferItemDTO();
        item.setSkuId(101L);
        item.setSkuCode("SKU001");
        item.setSkuName("商品A");
        item.setQty(10);
        item.setUnitCost(new BigDecimal("100.00"));
        items.add(item);
        dto.setItems(items);

        Result<Long> result = service.create(dto);

        assertTrue(result.isSuccess());
        assertEquals(Long.valueOf(500L), result.getData());
        verify(transferMapper).insert(any(SelfTransfer.class));
        verify(transferItemMapper).insert(any(SelfTransferItem.class));
    }

    @Test
    public void testConfirmDecreasesSourceStock() {
        SelfTransfer transfer = new SelfTransfer();
        transfer.setId(1L);
        transfer.setOrgId(1L);
        transfer.setSourceWarehouseId(1L);
        transfer.setTargetWarehouseId(2L);
        transfer.setStatus("DRAFT");
        when(transferMapper.selectById(1L)).thenReturn(transfer);
        when(transferMapper.updateById(any(SelfTransfer.class))).thenReturn(1);

        SelfTransferItem item = new SelfTransferItem();
        item.setId(10L);
        item.setSkuId(101L);
        item.setQty(10);
        item.setUnitCost(new BigDecimal("100.00"));
        List<SelfTransferItem> items = new ArrayList<>();
        items.add(item);
        when(transferItemMapper.selectList(any())).thenReturn(items);

        Result<Void> result = service.confirm(1L);

        assertTrue(result.isSuccess());
        verify(stockService).decreaseStock(
                eq(1L), eq(null), eq(1L), eq(101L), eq(10),
                eq(new BigDecimal("100.00")), eq(null));
    }

    @Test
    public void testReceiveIncreasesTargetStock() {
        SelfTransfer transfer = new SelfTransfer();
        transfer.setId(1L);
        transfer.setOrgId(1L);
        transfer.setSourceWarehouseId(1L);
        transfer.setTargetWarehouseId(2L);
        transfer.setTransferDate(java.time.LocalDate.of(2026, 5, 4));
        transfer.setStatus("IN_TRANSIT");
        when(transferMapper.selectById(1L)).thenReturn(transfer);
        when(transferMapper.updateById(any(SelfTransfer.class))).thenReturn(1);

        SelfTransferItem item = new SelfTransferItem();
        item.setId(10L);
        item.setSkuId(101L);
        item.setQty(10);
        item.setUnitCost(new BigDecimal("100.00"));
        List<SelfTransferItem> items = new ArrayList<>();
        items.add(item);
        when(transferItemMapper.selectList(any())).thenReturn(items);

        Result<Void> result = service.receive(1L);

        assertTrue(result.isSuccess());
        verify(stockService).increaseStock(
                eq(1L), eq(null), eq(2L), eq(101L), eq(10),
                eq(new BigDecimal("100.00")), eq(null),
                eq(1L), eq(10L), eq(java.time.LocalDate.of(2026, 5, 4)));
    }

    @Test
    public void testCancelConfirmedRevertsStock() {
        SelfTransfer transfer = new SelfTransfer();
        transfer.setId(1L);
        transfer.setOrgId(1L);
        transfer.setSourceWarehouseId(1L);
        transfer.setTargetWarehouseId(2L);
        transfer.setTransferDate(java.time.LocalDate.of(2026, 5, 4));
        transfer.setStatus("CONFIRMED");
        when(transferMapper.selectById(1L)).thenReturn(transfer);
        when(transferMapper.updateById(any(SelfTransfer.class))).thenReturn(1);

        SelfTransferItem item = new SelfTransferItem();
        item.setId(10L);
        item.setSkuId(101L);
        item.setQty(10);
        item.setUnitCost(new BigDecimal("100.00"));
        List<SelfTransferItem> items = new ArrayList<>();
        items.add(item);
        when(transferItemMapper.selectList(any())).thenReturn(items);

        Result<Void> result = service.cancel(1L);

        assertTrue(result.isSuccess());
        // Verify stockService.increaseStock called (reverting source warehouse)
        verify(stockService).increaseStock(
                eq(1L), eq(null), eq(1L), eq(101L), eq(10),
                eq(new BigDecimal("100.00")), eq(null),
                eq(1L), eq(10L), eq(java.time.LocalDate.of(2026, 5, 4)));
    }
}
