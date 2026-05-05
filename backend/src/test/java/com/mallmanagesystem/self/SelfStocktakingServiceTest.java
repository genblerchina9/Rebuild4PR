package com.mallmanagesystem.self;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.self.dto.SelfStocktakingDTO;
import com.mallmanagesystem.self.dto.SelfStocktakingItemDTO;
import com.mallmanagesystem.self.entity.SelfStocktaking;
import com.mallmanagesystem.self.entity.SelfStocktakingItem;
import com.mallmanagesystem.self.mapper.SelfInventoryLossMapper;
import com.mallmanagesystem.self.mapper.SelfStocktakingItemMapper;
import com.mallmanagesystem.self.mapper.SelfStocktakingMapper;
import com.mallmanagesystem.self.service.ISelfStockService;
import com.mallmanagesystem.self.service.impl.SelfStocktakingServiceImpl;
import com.mallmanagesystem.workflow.service.IWorkflowService;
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
 * SelfStocktakingServiceImpl 单元测试 (JUnit 4)
 *
 * @author system
 * @since 2026-05-05
 */
public class SelfStocktakingServiceTest {

    private SelfStocktakingMapper stocktakingMapper;
    private SelfStocktakingItemMapper stocktakingItemMapper;
    private ISelfStockService stockService;
    private SelfInventoryLossMapper inventoryLossMapper;
    private IWorkflowService workflowService;
    private SelfStocktakingServiceImpl service;

    @Before
    public void setUp() throws Exception {
        stocktakingMapper = mock(SelfStocktakingMapper.class);
        stocktakingItemMapper = mock(SelfStocktakingItemMapper.class);
        stockService = mock(ISelfStockService.class);
        inventoryLossMapper = mock(SelfInventoryLossMapper.class);
        workflowService = mock(IWorkflowService.class);

        service = new SelfStocktakingServiceImpl(
                stocktakingItemMapper, stockService, inventoryLossMapper);

        // Inject workflowService via reflection (changed to @Lazy @Autowired field injection)
        Field workflowField = SelfStocktakingServiceImpl.class.getDeclaredField("workflowService");
        workflowField.setAccessible(true);
        workflowField.set(service, workflowService);

        // Inject baseMapper via reflection
        Field baseMapperField = ServiceImpl.class.getDeclaredField("baseMapper");
        baseMapperField.setAccessible(true);
        baseMapperField.set(service, stocktakingMapper);

        // Initialize TableInfoHelper for all entities used in LambdaQueryWrapper
        MybatisConfiguration configuration = new MybatisConfiguration();

        String[] namespaces = {
                "com.mallmanagesystem.self.mapper.SelfStocktakingMapper",
                "com.mallmanagesystem.self.mapper.SelfStocktakingItemMapper"
        };
        Class<?>[] entityClasses = { SelfStocktaking.class, SelfStocktakingItem.class };

        for (int i = 0; i < namespaces.length; i++) {
            MapperBuilderAssistant assistant = new MapperBuilderAssistant(configuration, "");
            assistant.setCurrentNamespace(namespaces[i]);
            TableInfoHelper.initTableInfo(assistant, entityClasses[i]);
        }
    }

    @Test
    public void testCreateSuccess() {
        when(stocktakingMapper.selectOne(any())).thenReturn(null);
        when(stocktakingMapper.insert(any(SelfStocktaking.class))).thenAnswer(invocation -> {
            SelfStocktaking entity = (SelfStocktaking) invocation.getArguments()[0];
            entity.setId(600L);
            return 1;
        });
        when(stocktakingItemMapper.insert(any(SelfStocktakingItem.class))).thenReturn(1);

        SelfStocktakingDTO dto = new SelfStocktakingDTO();
        dto.setWarehouseId(1L);
        dto.setStocktakingDate("2026-05-04");

        List<SelfStocktakingItemDTO> items = new ArrayList<>();
        SelfStocktakingItemDTO item = new SelfStocktakingItemDTO();
        item.setSkuId(101L);
        item.setSkuCode("SKU001");
        item.setSkuName("商品A");
        item.setSystemQty(100);
        item.setUnitCost(new BigDecimal("50.00"));
        items.add(item);
        dto.setItems(items);

        Result<Long> result = service.create(dto);

        assertTrue(result.isSuccess());
        assertEquals(Long.valueOf(600L), result.getData());
        verify(stocktakingMapper).insert(any(SelfStocktaking.class));
        verify(stocktakingItemMapper).insert(any(SelfStocktakingItem.class));
    }

    @Test
    public void testRecordActual() {
        SelfStocktaking stocktaking = new SelfStocktaking();
        stocktaking.setId(1L);
        stocktaking.setStatus("DRAFT");
        when(stocktakingMapper.selectById(1L)).thenReturn(stocktaking);
        when(stocktakingMapper.updateById(any(SelfStocktaking.class))).thenReturn(1);

        SelfStocktakingItem existingItem = new SelfStocktakingItem();
        existingItem.setId(10L);
        existingItem.setSkuId(101L);
        existingItem.setSystemQty(100);
        existingItem.setUnitCost(new BigDecimal("50.00"));
        when(stocktakingItemMapper.selectOne(any())).thenReturn(existingItem);
        when(stocktakingItemMapper.updateById(any(SelfStocktakingItem.class))).thenReturn(1);

        List<SelfStocktakingItemDTO> items = new ArrayList<>();
        SelfStocktakingItemDTO itemDTO = new SelfStocktakingItemDTO();
        itemDTO.setSkuId(101L);
        itemDTO.setActualQty(95);
        items.add(itemDTO);

        Result<Void> result = service.recordActual(1L, items);

        assertTrue(result.isSuccess());
        verify(stocktakingItemMapper).updateById(argThat(item ->
                item.getDiffQty() == -5 &&  // 95 - 100 = -5
                item.getDiffAmount().compareTo(new BigDecimal("-250.00")) == 0  // -5 * 50 = -250
        ));
    }

    @Test
    public void testSubmitStartsWorkflow() {
        SelfStocktaking stocktaking = new SelfStocktaking();
        stocktaking.setId(1L);
        stocktaking.setStocktakingNo("STK202605040001");
        stocktaking.setStatus("DRAFT");
        when(stocktakingMapper.selectById(1L)).thenReturn(stocktaking);
        when(stocktakingMapper.updateById(any(SelfStocktaking.class))).thenReturn(1);
        when(workflowService.startProcess(any(), any(), any(), any(), any())).thenReturn(123L);

        Result<Void> result = service.submit(1L);

        assertTrue(result.isSuccess());
        verify(workflowService).startProcess(
                eq("SELF_INVENTORY_ADJUSTMENT"),
                eq("SELF_INVENTORY_ADJUSTMENT"),
                eq(1L),
                any(String.class),
                any()
        );
        verify(stocktakingMapper, times(2)).update(any(), any());
    }
}
