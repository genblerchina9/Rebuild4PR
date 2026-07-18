package com.mallmanagesystem.self;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.self.dto.SelfCostingConfigDTO;
import com.mallmanagesystem.self.entity.SelfCostingConfig;
import com.mallmanagesystem.self.mapper.SelfCostingConfigMapper;
import com.mallmanagesystem.mapper.MerchantProductMapper;
import com.mallmanagesystem.self.service.impl.SelfCostingConfigServiceImpl;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.Before;
import org.junit.Test;

import java.lang.reflect.Field;

import static org.junit.Assert.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * SelfCostingConfigServiceImpl 单元测试 (JUnit 4)
 *
 * Covers create, delete, and 3-level costing method resolution
 * (SKU > CATEGORY > GLOBAL > FIFO default).
 */
public class SelfCostingConfigServiceTest {

    private SelfCostingConfigMapper costingConfigMapper;
    private SelfCostingConfigServiceImpl service;

    @Before
    public void setUp() throws Exception {
        costingConfigMapper = mock(SelfCostingConfigMapper.class);

        service = new SelfCostingConfigServiceImpl(mock(MerchantProductMapper.class));

        // Inject baseMapper via reflection
        Field baseMapperField = ServiceImpl.class.getDeclaredField("baseMapper");
        baseMapperField.setAccessible(true);
        baseMapperField.set(service, costingConfigMapper);

        // Initialize TableInfoHelper cache for LambdaQueryWrapper
        MybatisConfiguration configuration = new MybatisConfiguration();
        MapperBuilderAssistant assistant = new MapperBuilderAssistant(configuration, "");
        assistant.setCurrentNamespace("com.mallmanagesystem.self.mapper.SelfCostingConfigMapper");
        TableInfoHelper.initTableInfo(assistant, SelfCostingConfig.class);
    }

    // ======================== create ========================

    @Test
    public void testCreate_GlobalSuccess() {
        // Mock: no existing global config
        when(costingConfigMapper.selectCount(any())).thenReturn(0L);
        // Mock: insert sets id
        when(costingConfigMapper.insert(any(SelfCostingConfig.class))).thenAnswer(invocation -> {
            SelfCostingConfig entity = (SelfCostingConfig) invocation.getArguments()[0];
            entity.setId(100L);
            return 1;
        });

        SelfCostingConfigDTO dto = new SelfCostingConfigDTO();
        dto.setConfigType("GLOBAL");
        dto.setCostingMethod("FIFO");

        Result<Long> result = service.create(dto);

        assertTrue(result.isSuccess());
        assertNotNull(result.getData());
        verify(costingConfigMapper).insert(any(SelfCostingConfig.class));
    }

    @Test
    public void testCreate_DuplicateGlobal() {
        // Mock: global config already exists
        when(costingConfigMapper.selectCount(any())).thenReturn(1L);

        SelfCostingConfigDTO dto = new SelfCostingConfigDTO();
        dto.setConfigType("GLOBAL");
        dto.setCostingMethod("FIFO");

        Result<Long> result = service.create(dto);

        assertFalse(result.isSuccess());
        assertTrue(result.getMessage().contains("已存在"));
        verify(costingConfigMapper, never()).insert(any(SelfCostingConfig.class));
    }

    // ======================== delete ========================

    @Test
    public void testDelete_GlobalRejected() {
        // Mock: existing global config
        SelfCostingConfig config = new SelfCostingConfig();
        config.setId(1L);
        config.setConfigType("GLOBAL");
        when(costingConfigMapper.selectById(1L)).thenReturn(config);

        Result<Void> result = service.delete(1L);

        assertFalse(result.isSuccess());
        assertTrue(result.getMessage().contains("不可删除"));
        verify(costingConfigMapper, never()).deleteById(any());
    }

    // ======================== resolveCostingMethod ========================

    @Test
    public void testResolve_SkuLevel() {
        // Mock: SKU-level config found with costingMethod="WA"
        SelfCostingConfig skuConfig = new SelfCostingConfig();
        skuConfig.setCostingMethod("WA");

        when(costingConfigMapper.selectOne(any())).thenReturn(skuConfig);

        Result<String> result = service.resolveCostingMethod(100L, 200L);

        assertTrue(result.isSuccess());
        assertEquals("WA", result.getData());
    }

    @Test
    public void testResolve_CategoryLevel() {
        // Mock chain: first selectOne (SKU) -> null, second (CATEGORY) -> config with FIFO
        SelfCostingConfig categoryConfig = new SelfCostingConfig();
        categoryConfig.setCostingMethod("FIFO");

        when(costingConfigMapper.selectOne(any()))
                .thenReturn(null)
                .thenReturn(categoryConfig);

        Result<String> result = service.resolveCostingMethod(100L, 200L);

        assertTrue(result.isSuccess());
        assertEquals("FIFO", result.getData());
    }

    @Test
    public void testResolve_GlobalDefault() {
        // Mock chain: null, null, then global config with FIFO
        SelfCostingConfig globalConfig = new SelfCostingConfig();
        globalConfig.setCostingMethod("FIFO");

        when(costingConfigMapper.selectOne(any()))
                .thenReturn(null)
                .thenReturn(null)
                .thenReturn(globalConfig);

        Result<String> result = service.resolveCostingMethod(100L, 200L);

        assertTrue(result.isSuccess());
        assertEquals("FIFO", result.getData());
    }

    @Test
    public void testResolve_FifoDefault() {
        // Mock: all three levels return null
        when(costingConfigMapper.selectOne(any())).thenReturn(null);

        Result<String> result = service.resolveCostingMethod(100L, 200L);

        assertTrue(result.isSuccess());
        assertEquals("FIFO", result.getData());
    }
}
