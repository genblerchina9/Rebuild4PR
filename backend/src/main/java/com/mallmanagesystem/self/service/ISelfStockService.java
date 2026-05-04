package com.mallmanagesystem.self.service;

import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.self.vo.SelfStockBatchVO;
import com.mallmanagesystem.self.vo.SelfStockVO;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * 自营库存核心操作 Service 接口
 * <p>
 * 提供库存增减和批次管理，供 InboundService / ReturnService 调用。
 *
 * @author system
 * @since 2026-05-04
 */
public interface ISelfStockService {

    /**
     * 增加库存（入库时调用）
     *
     * @param orgId        组织ID
     * @param warehouseId  仓库ID
     * @param skuId        SKU ID
     * @param qty          入库数量
     * @param unitCost     单位成本
     * @param batchNo      批次号
     * @param inboundId    入库单ID
     * @param inboundItemId 入库单明细ID
     * @param inboundDate  入库日期
     */
    void increaseStock(Long orgId, Long warehouseId, Long skuId,
                       int qty, BigDecimal unitCost, String batchNo,
                       Long inboundId, Long inboundItemId, LocalDate inboundDate);

    /**
     * 减少库存（退货/出库时调用）
     *
     * @param orgId       组织ID
     * @param warehouseId 仓库ID
     * @param skuId       SKU ID
     * @param qty         减少数量
     * @param unitCost    单位成本
     * @param batchNo     批次号（可为null，null时自动匹配最新活跃批次）
     */
    void decreaseStock(Long orgId, Long warehouseId, Long skuId,
                       int qty, BigDecimal unitCost, String batchNo);

    /**
     * 查询库存列表（可按仓库、SKU筛选）
     *
     * @param warehouseId 仓库ID（可选）
     * @param skuId       SKU ID（可选）
     * @return 库存VO列表
     */
    Result<List<SelfStockVO>> queryStock(Long warehouseId, Long skuId);

    /**
     * 查询批次列表（可按仓库、SKU筛选）
     *
     * @param warehouseId 仓库ID（可选）
     * @param skuId       SKU ID（可选）
     * @return 批次VO列表
     */
    Result<List<SelfStockBatchVO>> queryBatches(Long warehouseId, Long skuId);
}
