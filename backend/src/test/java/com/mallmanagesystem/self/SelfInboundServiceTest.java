package com.mallmanagesystem.self;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.entity.Bill;
import com.mallmanagesystem.mapper.BillMapper;
import com.mallmanagesystem.self.dto.SelfInboundDTO;
import com.mallmanagesystem.self.dto.SelfInboundItemDTO;
import com.mallmanagesystem.self.entity.*;
import com.mallmanagesystem.mapper.SysDeptMapper;
import com.mallmanagesystem.mapper.SysOrganizationMapper;
import com.mallmanagesystem.self.mapper.SelfInboundItemMapper;
import com.mallmanagesystem.self.mapper.SelfInboundMapper;
import com.mallmanagesystem.self.mapper.SelfPurchaseOrderItemMapper;
import com.mallmanagesystem.self.mapper.SelfPurchaseOrderMapper;
import com.mallmanagesystem.self.mapper.SelfWarehouseMapper;
import com.mallmanagesystem.self.service.ISelfStockService;
import com.mallmanagesystem.self.service.impl.SelfInboundServiceImpl;
import com.mallmanagesystem.self.vo.SelfInboundVO;
import com.mallmanagesystem.voucher.core.service.VoucherDraftHelper;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.Before;
import org.junit.Test;

import java.lang.reflect.Field;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

/**
 * SelfInboundServiceImpl 单元测试 (JUnit 4)
 *
 * @author system
 * @since 2026-05-04
 */
public class SelfInboundServiceTest {

    private SelfInboundMapper inboundMapper;
    private SelfInboundItemMapper inboundItemMapper;
    private SelfPurchaseOrderItemMapper orderItemMapper;
    private SelfPurchaseOrderMapper orderMapper;
    private ISelfStockService stockService;
    private BillMapper billMapper;
    private SelfInboundServiceImpl service;

    @Before
    public void setUp() throws Exception {
        inboundMapper = mock(SelfInboundMapper.class);
        inboundItemMapper = mock(SelfInboundItemMapper.class);
        orderItemMapper = mock(SelfPurchaseOrderItemMapper.class);
        orderMapper = mock(SelfPurchaseOrderMapper.class);
        stockService = mock(ISelfStockService.class);
        billMapper = mock(BillMapper.class);

        SelfWarehouseMapper warehouseMapper = mock(SelfWarehouseMapper.class);
        SysDeptMapper deptMapper = mock(SysDeptMapper.class);
        SysOrganizationMapper orgMapper = mock(SysOrganizationMapper.class);
        VoucherDraftHelper voucherDraftHelper = mock(VoucherDraftHelper.class);

        service = new SelfInboundServiceImpl(
                inboundItemMapper, orderItemMapper, orderMapper, warehouseMapper,
                mock(com.mallmanagesystem.self.mapper.SelfStockBatchMapper.class),
                deptMapper, orgMapper, stockService, billMapper, voucherDraftHelper);

        // Inject baseMapper via reflection
        Field baseMapperField = ServiceImpl.class.getDeclaredField("baseMapper");
        baseMapperField.setAccessible(true);
        baseMapperField.set(service, inboundMapper);

        // Initialize TableInfoHelper for all entities used in LambdaQueryWrapper
        MybatisConfiguration configuration = new MybatisConfiguration();

        String[] namespaces = {
                "com.mallmanagesystem.self.mapper.SelfInboundMapper",
                "com.mallmanagesystem.self.mapper.SelfInboundItemMapper",
                "com.mallmanagesystem.self.mapper.SelfPurchaseOrderMapper",
                "com.mallmanagesystem.self.mapper.SelfPurchaseOrderItemMapper"
        };
        Class<?>[] entityClasses = {
                SelfInbound.class, SelfInboundItem.class,
                SelfPurchaseOrder.class, SelfPurchaseOrderItem.class
        };

        for (int i = 0; i < namespaces.length; i++) {
            MapperBuilderAssistant assistant = new MapperBuilderAssistant(configuration, "");
            assistant.setCurrentNamespace(namespaces[i]);
            TableInfoHelper.initTableInfo(assistant, entityClasses[i]);
        }
    }

    @Test
    public void testCreateSuccess() {
        when(inboundMapper.selectOne(any())).thenReturn(null);
        when(inboundMapper.insert(any(SelfInbound.class))).thenAnswer(invocation -> {
            SelfInbound entity = (SelfInbound) invocation.getArguments()[0];
            entity.setId(300L);
            return 1;
        });
        when(inboundItemMapper.insert(any(SelfInboundItem.class))).thenReturn(1);

        SelfInboundDTO dto = new SelfInboundDTO();
        dto.setSupplierId(1L);
        dto.setSupplierName("供应商A");
        dto.setWarehouseId(1L);
        dto.setInboundDate("2026-05-04");

        List<SelfInboundItemDTO> items = new ArrayList<>();
        SelfInboundItemDTO item = new SelfInboundItemDTO();
        item.setSkuId(101L);
        item.setQty(10);
        item.setUnitPrice(new BigDecimal("100.00"));
        item.setTaxRate(new BigDecimal("0.13"));
        items.add(item);
        dto.setItems(items);

        Result<Long> result = service.create(dto);

        assertTrue(result.isSuccess());
        assertEquals(Long.valueOf(300L), result.getData());
        verify(inboundMapper).insert(any(SelfInbound.class));
        verify(inboundItemMapper).insert(any(SelfInboundItem.class));
    }

    @Test
    public void testConfirmTriggersStock() {
        SelfInbound inbound = new SelfInbound();
        inbound.setId(1L);
        inbound.setOrgId(1L);
        inbound.setWarehouseId(1L);
        inbound.setSupplierId(1L);
        inbound.setInboundDate(LocalDate.of(2026, 5, 4));
        inbound.setTotalAmount(new BigDecimal("1000.00"));
        inbound.setStatus("DRAFT");
        when(inboundMapper.selectById(1L)).thenReturn(inbound);
        when(inboundMapper.updateById(any(SelfInbound.class))).thenReturn(1);

        // Mock items
        SelfInboundItem item = new SelfInboundItem();
        item.setId(10L);
        item.setSkuId(101L);
        item.setQty(10);
        item.setUnitPrice(new BigDecimal("100.00"));
        item.setGrossAmount(new BigDecimal("1000.00"));
        item.setTaxAmount(new BigDecimal("130.00"));
        item.setNetAmount(new BigDecimal("870.00"));
        List<SelfInboundItem> items = new ArrayList<>();
        items.add(item);
        when(inboundItemMapper.selectList(any())).thenReturn(items);
        when(inboundItemMapper.updateById(any(SelfInboundItem.class))).thenReturn(1);
        when(billMapper.insert(any(Bill.class))).thenReturn(1);

        Result<Void> result = service.confirm(1L);

        assertTrue(result.isSuccess());
        verify(stockService).increaseStock(
                eq(1L), eq(null), eq(1L), eq(101L), eq(10),
                eq(new BigDecimal("100.00")), any(String.class),
                eq(1L), eq(10L), eq(LocalDate.of(2026, 5, 4)));
    }

    @Test
    public void testConfirmGeneratesBill() {
        SelfInbound inbound = new SelfInbound();
        inbound.setId(1L);
        inbound.setOrgId(1L);
        inbound.setDeptId(1L);
        inbound.setContractId(100L);
        inbound.setWarehouseId(1L);
        inbound.setSupplierId(1L);
        inbound.setInboundDate(LocalDate.of(2026, 5, 4));
        inbound.setTotalAmount(new BigDecimal("1000.00"));
        inbound.setStatus("DRAFT");
        when(inboundMapper.selectById(1L)).thenReturn(inbound);
        when(inboundMapper.updateById(any(SelfInbound.class))).thenReturn(1);

        SelfInboundItem item = new SelfInboundItem();
        item.setId(10L);
        item.setSkuId(101L);
        item.setQty(10);
        item.setUnitPrice(new BigDecimal("100.00"));
        item.setGrossAmount(new BigDecimal("1000.00"));
        item.setTaxAmount(new BigDecimal("130.00"));
        item.setNetAmount(new BigDecimal("870.00"));
        List<SelfInboundItem> items = new ArrayList<>();
        items.add(item);
        when(inboundItemMapper.selectList(any())).thenReturn(items);
        when(inboundItemMapper.updateById(any(SelfInboundItem.class))).thenReturn(1);
        when(billMapper.insert(any(Bill.class))).thenReturn(1);

        Result<Void> result = service.confirm(1L);

        assertTrue(result.isSuccess());
        // Verify bill was inserted with PAYABLE direction
        verify(billMapper).insert(argThat(bill ->
                "PAYABLE".equals(bill.getDirection()) &&
                "SELF_PURCHASE".equals(bill.getBillSource()) &&
                bill.getGrossAmount().compareTo(new BigDecimal("1000.00")) == 0
        ));
    }

    @Test
    public void testConfirmUpdatesOrderStatus() {
        SelfInbound inbound = new SelfInbound();
        inbound.setId(1L);
        inbound.setOrgId(1L);
        inbound.setOrderId(50L);
        inbound.setWarehouseId(1L);
        inbound.setSupplierId(1L);
        inbound.setInboundDate(LocalDate.of(2026, 5, 4));
        inbound.setTotalAmount(new BigDecimal("1000.00"));
        inbound.setStatus("DRAFT");
        when(inboundMapper.selectById(1L)).thenReturn(inbound);
        when(inboundMapper.updateById(any(SelfInbound.class))).thenReturn(1);

        SelfInboundItem item = new SelfInboundItem();
        item.setId(10L);
        item.setOrderItemId(20L);
        item.setSkuId(101L);
        item.setQty(10);
        item.setUnitPrice(new BigDecimal("100.00"));
        item.setGrossAmount(new BigDecimal("1000.00"));
        item.setTaxAmount(new BigDecimal("130.00"));
        item.setNetAmount(new BigDecimal("870.00"));
        List<SelfInboundItem> items = new ArrayList<>();
        items.add(item);
        when(inboundItemMapper.selectList(any())).thenReturn(items);
        when(inboundItemMapper.updateById(any(SelfInboundItem.class))).thenReturn(1);
        when(billMapper.insert(any(Bill.class))).thenReturn(1);

        // Mock order item: ordered 10, received 0 → after inbound received 10 = fully received
        SelfPurchaseOrderItem orderItem = new SelfPurchaseOrderItem();
        orderItem.setId(20L);
        orderItem.setQty(10);
        orderItem.setReceivedQty(0);
        List<SelfPurchaseOrderItem> orderItems = new ArrayList<>();
        orderItems.add(orderItem);

        // After update, return item with receivedQty=10 for the re-query
        SelfPurchaseOrderItem updatedOrderItem = new SelfPurchaseOrderItem();
        updatedOrderItem.setId(20L);
        updatedOrderItem.setQty(10);
        updatedOrderItem.setReceivedQty(10);
        List<SelfPurchaseOrderItem> updatedOrderItems = new ArrayList<>();
        updatedOrderItems.add(updatedOrderItem);

        when(orderItemMapper.selectList(any())).thenReturn(orderItems, updatedOrderItems);
        when(orderItemMapper.updateById(any(SelfPurchaseOrderItem.class))).thenReturn(1);
        when(orderMapper.updateById(any(SelfPurchaseOrder.class))).thenReturn(1);

        Result<Void> result = service.confirm(1L);

        assertTrue(result.isSuccess());
        // Verify order status updated to FULLY_RECEIVED
        verify(orderMapper).updateById(argThat(order ->
                "FULLY_RECEIVED".equals(order.getStatus())));
    }
}
