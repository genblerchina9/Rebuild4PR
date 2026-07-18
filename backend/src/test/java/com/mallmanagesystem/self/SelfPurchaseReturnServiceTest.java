package com.mallmanagesystem.self;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.entity.Bill;
import com.mallmanagesystem.mapper.BillMapper;
import com.mallmanagesystem.self.dto.SelfPurchaseReturnDTO;
import com.mallmanagesystem.self.dto.SelfPurchaseReturnItemDTO;
import com.mallmanagesystem.self.entity.SelfPurchaseReturn;
import com.mallmanagesystem.self.entity.SelfPurchaseReturnItem;
import com.mallmanagesystem.self.mapper.SelfPurchaseReturnItemMapper;
import com.mallmanagesystem.self.mapper.SelfStockBatchMapper;
import com.mallmanagesystem.self.mapper.SelfPurchaseReturnMapper;
import com.mallmanagesystem.self.service.ISelfStockService;
import com.mallmanagesystem.self.service.impl.SelfPurchaseReturnServiceImpl;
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
 * SelfPurchaseReturnServiceImpl 单元测试 (JUnit 4)
 *
 * @author system
 * @since 2026-05-04
 */
public class SelfPurchaseReturnServiceTest {

    private SelfPurchaseReturnMapper returnMapper;
    private SelfPurchaseReturnItemMapper returnItemMapper;
    private ISelfStockService stockService;
    private BillMapper billMapper;
    private SelfPurchaseReturnServiceImpl service;

    @Before
    public void setUp() throws Exception {
        returnMapper = mock(SelfPurchaseReturnMapper.class);
        returnItemMapper = mock(SelfPurchaseReturnItemMapper.class);
        stockService = mock(ISelfStockService.class);
        billMapper = mock(BillMapper.class);

        service = new SelfPurchaseReturnServiceImpl(
                returnItemMapper, mock(SelfStockBatchMapper.class), stockService, billMapper,
                mock(com.mallmanagesystem.self.mapper.SelfPurchaseContractMapper.class),
                mock(com.mallmanagesystem.mapper.MerchantProductSkuMapper.class),
                mock(com.mallmanagesystem.self.mapper.SelfInboundItemMapper.class),
                mock(com.mallmanagesystem.self.mapper.SelfInboundMapper.class),
                mock(com.mallmanagesystem.mapper.SysOrganizationMapper.class),
                mock(com.mallmanagesystem.mapper.SysDeptMapper.class),
                mock(com.mallmanagesystem.self.mapper.SelfWarehouseMapper.class));

        // Inject baseMapper via reflection
        Field baseMapperField = ServiceImpl.class.getDeclaredField("baseMapper");
        baseMapperField.setAccessible(true);
        baseMapperField.set(service, returnMapper);

        // Initialize TableInfoHelper
        MybatisConfiguration configuration = new MybatisConfiguration();

        String[] namespaces = {
                "com.mallmanagesystem.self.mapper.SelfPurchaseReturnMapper",
                "com.mallmanagesystem.self.mapper.SelfPurchaseReturnItemMapper"
        };
        Class<?>[] entityClasses = {
                SelfPurchaseReturn.class, SelfPurchaseReturnItem.class
        };

        for (int i = 0; i < namespaces.length; i++) {
            MapperBuilderAssistant assistant = new MapperBuilderAssistant(configuration, "");
            assistant.setCurrentNamespace(namespaces[i]);
            TableInfoHelper.initTableInfo(assistant, entityClasses[i]);
        }
    }

    @Test
    public void testCreateSuccess() {
        when(returnMapper.selectOne(any())).thenReturn(null);
        when(returnMapper.insert(any(SelfPurchaseReturn.class))).thenAnswer(invocation -> {
            SelfPurchaseReturn entity = (SelfPurchaseReturn) invocation.getArguments()[0];
            entity.setId(400L);
            return 1;
        });
        when(returnItemMapper.insert(any(SelfPurchaseReturnItem.class))).thenReturn(1);

        SelfPurchaseReturnDTO dto = new SelfPurchaseReturnDTO();
        dto.setSupplierId(1L);
        dto.setSupplierName("供应商A");
        dto.setWarehouseId(1L);
        dto.setReturnDate("2026-05-04");
        dto.setReturnReason("质量问题");

        List<SelfPurchaseReturnItemDTO> items = new ArrayList<>();
        SelfPurchaseReturnItemDTO item = new SelfPurchaseReturnItemDTO();
        item.setSkuId(101L);
        item.setQty(5);
        item.setTaxInclusivePrice(new BigDecimal("100.00"));
        item.setTaxRate(new BigDecimal("13.00"));
        item.setBatchNo("INB202605040001");
        items.add(item);
        dto.setItems(items);

        Result<Long> result = service.create(dto);

        assertTrue(result.isSuccess());
        assertEquals(Long.valueOf(400L), result.getData());
        verify(returnMapper).insert(any(SelfPurchaseReturn.class));
        verify(returnItemMapper).insert(any(SelfPurchaseReturnItem.class));
    }

    @Test
    public void testConfirmTriggersStockDecrease() {
        SelfPurchaseReturn returnEntity = new SelfPurchaseReturn();
        returnEntity.setId(1L);
        returnEntity.setOrgId(1L);
        returnEntity.setContractId(100L);
        returnEntity.setDeptId(1L);
        returnEntity.setWarehouseId(1L);
        returnEntity.setSupplierId(1L);
        returnEntity.setReturnDate(LocalDate.of(2026, 5, 4));
        returnEntity.setTotalAmount(new BigDecimal("500.00"));
        returnEntity.setStatus("DRAFT");
        when(returnMapper.selectById(1L)).thenReturn(returnEntity);
        when(returnMapper.updateById(any(SelfPurchaseReturn.class))).thenReturn(1);

        SelfPurchaseReturnItem item = new SelfPurchaseReturnItem();
        item.setId(10L);
        item.setSkuId(101L);
        item.setQty(5);
        item.setTaxInclusivePrice(new BigDecimal("100.00"));
        item.setGrossAmount(new BigDecimal("500.00"));
        item.setTaxAmount(new BigDecimal("65.00"));
        item.setNetAmount(new BigDecimal("435.00"));
        item.setBatchNo("INB202605040001");
        List<SelfPurchaseReturnItem> items = new ArrayList<>();
        items.add(item);
        when(returnItemMapper.selectList(any())).thenReturn(items);
        when(billMapper.insert(any(Bill.class))).thenReturn(1);

        Result<Void> result = service.confirm(1L);

        assertTrue(result.isSuccess());
        verify(stockService).decreaseStock(
                eq(1L), eq(1L), eq(1L), eq(101L), eq(5),
                eq(new BigDecimal("100.00")), eq("INB202605040001"));
    }

    @Test
    public void testConfirmGeneratesNegativeBill() {
        SelfPurchaseReturn returnEntity = new SelfPurchaseReturn();
        returnEntity.setId(1L);
        returnEntity.setOrgId(1L);
        returnEntity.setContractId(100L);
        returnEntity.setDeptId(1L);
        returnEntity.setWarehouseId(1L);
        returnEntity.setSupplierId(1L);
        returnEntity.setReturnDate(LocalDate.of(2026, 5, 4));
        returnEntity.setTotalAmount(new BigDecimal("500.00"));
        returnEntity.setStatus("DRAFT");
        when(returnMapper.selectById(1L)).thenReturn(returnEntity);
        when(returnMapper.updateById(any(SelfPurchaseReturn.class))).thenReturn(1);

        SelfPurchaseReturnItem item = new SelfPurchaseReturnItem();
        item.setId(10L);
        item.setSkuId(101L);
        item.setQty(5);
        item.setTaxInclusivePrice(new BigDecimal("100.00"));
        item.setGrossAmount(new BigDecimal("500.00"));
        item.setTaxAmount(new BigDecimal("65.00"));
        item.setNetAmount(new BigDecimal("435.00"));
        item.setBatchNo("INB202605040001");
        List<SelfPurchaseReturnItem> items = new ArrayList<>();
        items.add(item);
        when(returnItemMapper.selectList(any())).thenReturn(items);
        when(billMapper.insert(any(Bill.class))).thenReturn(1);

        Result<Void> result = service.confirm(1L);

        assertTrue(result.isSuccess());
        // Verify bill amounts are NEGATIVE
        verify(billMapper).insert(argThat(bill ->
                "PAYABLE".equals(bill.getDirection()) &&
                "SELF_PURCHASE".equals(bill.getBillSource()) &&
                bill.getGrossAmount().compareTo(BigDecimal.ZERO) < 0 &&
                bill.getNetAmount().compareTo(BigDecimal.ZERO) < 0
        ));
    }
}
