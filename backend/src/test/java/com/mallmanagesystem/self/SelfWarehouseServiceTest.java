package com.mallmanagesystem.self;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.self.dto.SelfWarehouseDTO;
import com.mallmanagesystem.self.entity.SelfWarehouse;
import com.mallmanagesystem.self.entity.SelfWarehouseLocation;
import com.mallmanagesystem.self.mapper.SelfWarehouseLocationMapper;
import com.mallmanagesystem.self.mapper.SelfWarehouseMapper;
import com.mallmanagesystem.self.service.impl.SelfWarehouseServiceImpl;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.Before;
import org.junit.Test;

import java.lang.reflect.Field;

import static org.junit.Assert.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * SelfWarehouseServiceImpl 单元测试 (JUnit 4)
 *
 * Service extends ServiceImpl, so we inject baseMapper via reflection.
 * LambdaQueryWrapper requires TableInfoHelper cache initialization.
 */
public class SelfWarehouseServiceTest {

    private SelfWarehouseMapper warehouseMapper;
    private SelfWarehouseLocationMapper locationMapper;
    private SelfWarehouseServiceImpl service;

    @Before
    public void setUp() throws Exception {
        warehouseMapper = mock(SelfWarehouseMapper.class);
        locationMapper = mock(SelfWarehouseLocationMapper.class);

        // Create service with constructor injection for locationMapper
        service = new SelfWarehouseServiceImpl(locationMapper);

        // Inject baseMapper via reflection (ServiceImpl field)
        Field baseMapperField = ServiceImpl.class.getDeclaredField("baseMapper");
        baseMapperField.setAccessible(true);
        baseMapperField.set(service, warehouseMapper);

        // Initialize TableInfoHelper cache for LambdaQueryWrapper
        MybatisConfiguration configuration = new MybatisConfiguration();

        MapperBuilderAssistant warehouseAssistant = new MapperBuilderAssistant(configuration, "");
        warehouseAssistant.setCurrentNamespace("com.mallmanagesystem.self.mapper.SelfWarehouseMapper");
        TableInfoHelper.initTableInfo(warehouseAssistant, SelfWarehouse.class);

        MapperBuilderAssistant locationAssistant = new MapperBuilderAssistant(configuration, "");
        locationAssistant.setCurrentNamespace("com.mallmanagesystem.self.mapper.SelfWarehouseLocationMapper");
        TableInfoHelper.initTableInfo(locationAssistant, SelfWarehouseLocation.class);
    }

    // ======================== create ========================

    @Test
    public void testCreate_Success() {
        // Mock: no duplicate code
        when(warehouseMapper.selectCount(any())).thenReturn(0L);
        // Mock: insert sets id and returns 1
        when(warehouseMapper.insert(any(SelfWarehouse.class))).thenAnswer(invocation -> {
            SelfWarehouse entity = (SelfWarehouse) invocation.getArguments()[0];
            entity.setId(1L);
            return 1;
        });

        SelfWarehouseDTO dto = new SelfWarehouseDTO();
        dto.setWarehouseCode("WH001");
        dto.setWarehouseName("中央仓库");
        dto.setWarehouseType("CENTRAL");

        Result<Long> result = service.create(dto);

        assertTrue(result.isSuccess());
        assertEquals(Long.valueOf(1L), result.getData());
        verify(warehouseMapper).insert(any(SelfWarehouse.class));
    }

    @Test
    public void testCreate_DuplicateCode() {
        // Mock: duplicate code exists
        when(warehouseMapper.selectCount(any())).thenReturn(1L);

        SelfWarehouseDTO dto = new SelfWarehouseDTO();
        dto.setWarehouseCode("WH001");
        dto.setWarehouseName("重复仓库");
        dto.setWarehouseType("CENTRAL");

        Result<Long> result = service.create(dto);

        assertFalse(result.isSuccess());
        assertTrue(result.getMessage().contains("已存在"));
        verify(warehouseMapper, never()).insert(any(SelfWarehouse.class));
    }

    // ======================== delete ========================

    @Test
    public void testDelete_HasLocations() {
        // Mock: warehouse exists
        SelfWarehouse warehouse = new SelfWarehouse();
        warehouse.setId(1L);
        when(warehouseMapper.selectById(1L)).thenReturn(warehouse);
        // Mock: 3 locations exist
        when(locationMapper.selectCount(any())).thenReturn(3L);

        Result<Void> result = service.delete(1L);

        assertFalse(result.isSuccess());
        assertTrue(result.getMessage().contains("库位"));
        verify(warehouseMapper, never()).deleteById(any());
    }

    // ======================== updateStatus ========================

    @Test
    public void testUpdateStatus() {
        // Mock: warehouse exists
        SelfWarehouse warehouse = new SelfWarehouse();
        warehouse.setId(1L);
        warehouse.setStatus(1);
        when(warehouseMapper.selectById(1L)).thenReturn(warehouse);
        // Mock: update succeeds
        when(warehouseMapper.updateById(any(SelfWarehouse.class))).thenReturn(1);

        Result<Void> result = service.updateStatus(1L, 0);

        assertTrue(result.isSuccess());
        verify(warehouseMapper).updateById(any(SelfWarehouse.class));
    }
}
