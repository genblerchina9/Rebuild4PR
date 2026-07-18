package com.mallmanagesystem.self;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.self.dto.SelfPurchaseOrderDTO;
import com.mallmanagesystem.self.dto.SelfPurchaseOrderItemDTO;
import com.mallmanagesystem.self.entity.SelfPurchaseContract;
import com.mallmanagesystem.self.entity.SelfPurchaseOrder;
import com.mallmanagesystem.self.entity.SelfPurchaseOrderItem;
import com.mallmanagesystem.self.mapper.SelfPurchaseContractMapper;
import com.mallmanagesystem.self.mapper.SelfPurchaseOrderItemMapper;
import com.mallmanagesystem.self.mapper.SelfPurchaseOrderMapper;
import com.mallmanagesystem.self.service.impl.SelfPurchaseOrderServiceImpl;
import com.mallmanagesystem.mapper.MerchantInfoMapper;
import com.mallmanagesystem.mapper.SysDeptMapper;
import com.mallmanagesystem.mapper.SysOrganizationMapper;
import com.mallmanagesystem.self.mapper.SelfWarehouseMapper;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.Before;
import org.junit.Test;

import java.lang.reflect.Field;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * SelfPurchaseOrderServiceImpl 单元测试 (JUnit 4)
 *
 * @author system
 * @since 2026-05-04
 */
public class SelfPurchaseOrderServiceTest {

    private SelfPurchaseOrderMapper orderMapper;
    private SelfPurchaseOrderItemMapper orderItemMapper;
    private SelfPurchaseContractMapper contractMapper;
    private MerchantInfoMapper merchantInfoMapper;
    private SelfWarehouseMapper warehouseMapper;
    private SysDeptMapper deptMapper;
    private SysOrganizationMapper orgMapper;
    private SelfPurchaseOrderServiceImpl service;

    @Before
    public void setUp() throws Exception {
        orderMapper = mock(SelfPurchaseOrderMapper.class);
        orderItemMapper = mock(SelfPurchaseOrderItemMapper.class);
        contractMapper = mock(SelfPurchaseContractMapper.class);
        merchantInfoMapper = mock(MerchantInfoMapper.class);
        warehouseMapper = mock(SelfWarehouseMapper.class);
        deptMapper = mock(SysDeptMapper.class);
        orgMapper = mock(SysOrganizationMapper.class);

        service = new SelfPurchaseOrderServiceImpl(orderItemMapper, contractMapper,
                merchantInfoMapper, warehouseMapper, deptMapper, orgMapper);

        // Inject baseMapper via reflection
        Field baseMapperField = ServiceImpl.class.getDeclaredField("baseMapper");
        baseMapperField.setAccessible(true);
        baseMapperField.set(service, orderMapper);

        // Initialize TableInfoHelper
        MybatisConfiguration configuration = new MybatisConfiguration();

        MapperBuilderAssistant orderAssistant = new MapperBuilderAssistant(configuration, "");
        orderAssistant.setCurrentNamespace("com.mallmanagesystem.self.mapper.SelfPurchaseOrderMapper");
        TableInfoHelper.initTableInfo(orderAssistant, SelfPurchaseOrder.class);

        MapperBuilderAssistant contractAssistant = new MapperBuilderAssistant(configuration, "");
        contractAssistant.setCurrentNamespace("com.mallmanagesystem.self.mapper.SelfPurchaseContractMapper");
        TableInfoHelper.initTableInfo(contractAssistant, SelfPurchaseContract.class);

        MapperBuilderAssistant itemAssistant = new MapperBuilderAssistant(configuration, "");
        itemAssistant.setCurrentNamespace("com.mallmanagesystem.self.mapper.SelfPurchaseOrderItemMapper");
        TableInfoHelper.initTableInfo(itemAssistant, SelfPurchaseOrderItem.class);
    }

    @Test
    public void testCreateWithItems() {
        // No existing orders for number generation
        when(orderMapper.selectOne(any())).thenReturn(null);
        when(orderMapper.insert(any(SelfPurchaseOrder.class))).thenAnswer(invocation -> {
            SelfPurchaseOrder entity = (SelfPurchaseOrder) invocation.getArguments()[0];
            entity.setId(200L);
            return 1;
        });
        when(orderItemMapper.insert(any(SelfPurchaseOrderItem.class))).thenReturn(1);

        SelfPurchaseOrderDTO dto = new SelfPurchaseOrderDTO();
        dto.setSupplierId(1L);
        dto.setSupplierName("供应商A");
        dto.setWarehouseId(1L);

        List<SelfPurchaseOrderItemDTO> items = new ArrayList<>();
        SelfPurchaseOrderItemDTO item1 = new SelfPurchaseOrderItemDTO();
        item1.setSkuId(101L);
        item1.setSkuCode("SKU001");
        item1.setSkuName("商品A");
        item1.setQty(10);
        item1.setTaxInclusivePrice(new BigDecimal("100.00"));
        item1.setTaxRate(new BigDecimal("13.00"));
        items.add(item1);
        dto.setItems(items);

        Result<Long> result = service.create(dto);

        assertTrue(result.isSuccess());
        assertEquals(Long.valueOf(200L), result.getData());
        verify(orderMapper).insert(any(SelfPurchaseOrder.class));
        verify(orderItemMapper).insert(any(SelfPurchaseOrderItem.class));
    }

    @Test
    public void testUpdateDraftOnly() {
        SelfPurchaseOrder existing = new SelfPurchaseOrder();
        existing.setId(1L);
        existing.setStatus("APPROVED");
        when(orderMapper.selectById(1L)).thenReturn(existing);

        SelfPurchaseOrderDTO dto = new SelfPurchaseOrderDTO();
        dto.setId(1L);

        Result<Void> result = service.update(dto);

        assertFalse(result.isSuccess());
        assertTrue(result.getMessage().contains("草稿"));
        verify(orderMapper, never()).updateById(any(SelfPurchaseOrder.class));
    }

    @Test
    public void testSubmitChangesStatus() {
        SelfPurchaseOrder existing = new SelfPurchaseOrder();
        existing.setId(1L);
        existing.setStatus("DRAFT");
        when(orderMapper.selectById(1L)).thenReturn(existing);
        when(orderMapper.updateById(any(SelfPurchaseOrder.class))).thenReturn(1);

        Result<Void> result = service.submit(1L);

        assertTrue(result.isSuccess());
        verify(orderMapper).updateById(any(SelfPurchaseOrder.class));
    }
}
