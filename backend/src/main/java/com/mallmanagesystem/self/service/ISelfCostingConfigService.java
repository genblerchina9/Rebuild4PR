package com.mallmanagesystem.self.service;

import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.self.dto.SelfCostingConfigDTO;
import com.mallmanagesystem.self.vo.SelfCostingConfigVO;

import java.util.List;

/**
 * 自营核算方式配置 Service 接口
 *
 * @author system
 * @since 2026-05-04
 */
public interface ISelfCostingConfigService {

    Result<Long> create(SelfCostingConfigDTO dto);

    Result<Void> update(SelfCostingConfigDTO dto);

    Result<Void> delete(Long id);

    Result<SelfCostingConfigVO> detail(Long id);

    Result<List<SelfCostingConfigVO>> listByType(String configType);

    /**
     * 三级优先级解析核算方式：SKU > 类目 > 全局 > 默认(FIFO)
     *
     * @param skuId      SKU ID（可为 null）
     * @param categoryId 类目 ID（可为 null）
     * @return 核算方式编码
     */
    Result<String> resolveCostingMethod(Long skuId, Long categoryId);
}
