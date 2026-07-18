package com.mallmanagesystem.self;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.self.dto.SelfPurchaseContractDTO;
import com.mallmanagesystem.self.entity.SelfPurchaseContract;
import com.mallmanagesystem.self.mapper.SelfPurchaseContractMapper;
import com.mallmanagesystem.self.mapper.SelfPurchaseContractItemMapper;
import com.mallmanagesystem.self.mapper.SelfPurchaseContractFeeMapper;
import com.mallmanagesystem.workflow.service.IWorkflowService;
import com.mallmanagesystem.mapper.SysOrganizationMapper;
import com.mallmanagesystem.mapper.MerchantProductMapper;
import com.mallmanagesystem.self.service.impl.SelfPurchaseContractServiceImpl;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.Before;
import org.junit.Test;

import java.lang.reflect.Field;

import static org.junit.Assert.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.*;

/**
 * SelfPurchaseContractServiceImpl 单元测试 (JUnit 4)
 *
 * @author system
 * @since 2026-05-04
 */
public class SelfPurchaseContractServiceTest {

    private SelfPurchaseContractMapper contractMapper;
    private SelfPurchaseContractServiceImpl service;

    @Before
    public void setUp() throws Exception {
        contractMapper = mock(SelfPurchaseContractMapper.class);

        service = new SelfPurchaseContractServiceImpl(
                mock(SelfPurchaseContractItemMapper.class),
                mock(SelfPurchaseContractFeeMapper.class),
                mock(IWorkflowService.class),
                mock(SysOrganizationMapper.class),
                mock(MerchantProductMapper.class),
                mock(com.mallmanagesystem.mapper.MerchantProductSkuMapper.class)
        );

        // Inject baseMapper via reflection
        Field baseMapperField = ServiceImpl.class.getDeclaredField("baseMapper");
        baseMapperField.setAccessible(true);
        baseMapperField.set(service, contractMapper);

        // Initialize TableInfoHelper for LambdaQueryWrapper
        MybatisConfiguration configuration = new MybatisConfiguration();
        MapperBuilderAssistant assistant = new MapperBuilderAssistant(configuration, "");
        assistant.setCurrentNamespace("com.mallmanagesystem.self.mapper.SelfPurchaseContractMapper");
        TableInfoHelper.initTableInfo(assistant, SelfPurchaseContract.class);
    }

    @Test
    public void testCreateSuccess() {
        // No existing contracts with same code
        when(contractMapper.selectOne(any())).thenReturn(null);
        when(contractMapper.insert(any(SelfPurchaseContract.class))).thenAnswer(invocation -> {
            SelfPurchaseContract entity = (SelfPurchaseContract) invocation.getArguments()[0];
            entity.setId(100L);
            return 1;
        });

        SelfPurchaseContractDTO dto = new SelfPurchaseContractDTO();
        dto.setContractNo("PCG202605040001");
        dto.setSupplierId(1L);
        dto.setSupplierName("供应商A");
        dto.setPurchaseMode("DIRECT");

        Result<Long> result = service.create(dto);

        assertTrue(result.isSuccess());
        assertEquals(Long.valueOf(100L), result.getData());
        verify(contractMapper).insert(any(SelfPurchaseContract.class));
    }

    @Test
    public void testCreateGeneratesContractNo() {
        // No existing contracts for number generation
        when(contractMapper.selectOne(any())).thenReturn(null);
        when(contractMapper.insert(any(SelfPurchaseContract.class))).thenAnswer(invocation -> {
            SelfPurchaseContract entity = (SelfPurchaseContract) invocation.getArguments()[0];
            entity.setId(101L);
            return 1;
        });

        SelfPurchaseContractDTO dto = new SelfPurchaseContractDTO();
        dto.setSupplierId(1L);
        dto.setSupplierName("供应商B");
        dto.setPurchaseMode("BUYOUT");

        Result<Long> result = service.create(dto);

        assertTrue(result.isSuccess());
        assertEquals(Long.valueOf(101L), result.getData());
        verify(contractMapper).insert(argThat(entity ->
                entity.getContractNo() != null && entity.getContractNo().startsWith("PCG")));
    }

    @Test
    public void testSubmitDraftOnly() {
        SelfPurchaseContract existing = new SelfPurchaseContract();
        existing.setId(1L);
        existing.setStatus("APPROVED");
        when(contractMapper.selectById(1L)).thenReturn(existing);

        Result<Void> result = service.submit(1L);

        assertFalse(result.isSuccess());
        assertTrue(result.getMessage().contains("草稿"));
        verify(contractMapper, never()).updateById(any(SelfPurchaseContract.class));
    }

    @Test
    public void testDeleteDraftOnly() {
        SelfPurchaseContract existing = new SelfPurchaseContract();
        existing.setId(1L);
        existing.setStatus("APPROVED");
        when(contractMapper.selectById(1L)).thenReturn(existing);

        Result<Void> result = service.delete(1L);

        assertFalse(result.isSuccess());
        assertTrue(result.getMessage().contains("草稿"));
        verify(contractMapper, never()).deleteById(any());
    }
}
