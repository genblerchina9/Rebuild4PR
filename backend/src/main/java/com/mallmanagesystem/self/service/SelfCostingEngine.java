package com.mallmanagesystem.self.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.mallmanagesystem.self.dto.CostingResult;
import com.mallmanagesystem.self.entity.SelfCostingConfig;
import com.mallmanagesystem.self.entity.SelfStock;
import com.mallmanagesystem.self.entity.SelfStockBatch;
import com.mallmanagesystem.self.mapper.SelfCostingConfigMapper;
import com.mallmanagesystem.self.mapper.SelfStockBatchMapper;
import com.mallmanagesystem.self.mapper.SelfStockMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class SelfCostingEngine {

    private final SelfCostingConfigMapper costingConfigMapper;
    private final SelfStockMapper stockMapper;
    private final SelfStockBatchMapper batchMapper;

    /**
     * 计算出库成本（纯计算，不修改状态）
     *
     * @param warehouseId 仓库ID
     * @param skuId       SKU ID
     * @param quantity    需出库数量
     * @return 成本计算结果
     */
    public CostingResult resolveCost(Long warehouseId, Long skuId, int quantity) {
        // 1. 查核算方式
        String costingMethod = resolveCostingMethod(skuId);

        CostingResult result = new CostingResult();
        result.setCostingMethodUsed(costingMethod);

        if ("WA".equals(costingMethod)) {
            resolveWA(warehouseId, skuId, quantity, result);
        } else {
            resolveFIFO(warehouseId, skuId, quantity, result);
        }

        // 计算总成本
        BigDecimal total = BigDecimal.ZERO;
        for (CostingResult.CostingLine line : result.getLines()) {
            total = total.add(line.getLineCost());
        }
        result.setTotalCost(total.setScale(4, RoundingMode.HALF_UP));

        return result;
    }

    /**
     * 解析核算方式: SKU级 > 类目级 > 默认FIFO
     */
    private String resolveCostingMethod(Long skuId) {
        // 查 SKU 级配置
        SelfCostingConfig skuConfig = costingConfigMapper.selectOne(
                new LambdaQueryWrapper<SelfCostingConfig>()
                        .eq(SelfCostingConfig::getConfigType, "SKU")
                        .eq(SelfCostingConfig::getTargetId, skuId)
                        .eq(SelfCostingConfig::getStatus, 1)
                        .last("LIMIT 1")
        );
        if (skuConfig != null) {
            return skuConfig.getCostingMethod();
        }

        // 查类目级配置 (configType=CATEGORY) - 可扩展
        // 暂无类目级查询逻辑，直接返回默认 FIFO
        return "FIFO";
    }

    /**
     * 加权平均法: 使用 self_stock.avg_cost
     */
    private void resolveWA(Long warehouseId, Long skuId, int quantity, CostingResult result) {
        SelfStock stock = stockMapper.selectOne(
                new LambdaQueryWrapper<SelfStock>()
                        .eq(SelfStock::getWarehouseId, warehouseId)
                        .eq(SelfStock::getSkuId, skuId)
        );

        if (stock == null || stock.getAvgCost() == null || stock.getAvgCost().compareTo(BigDecimal.ZERO) == 0) {
            throw new RuntimeException("无法获取加权平均成本: warehouseId=" + warehouseId + ", skuId=" + skuId);
        }

        CostingResult.CostingLine line = new CostingResult.CostingLine();
        line.setQty(quantity);
        line.setUnitCost(stock.getAvgCost());
        line.setLineCost(stock.getAvgCost().multiply(BigDecimal.valueOf(quantity)).setScale(4, RoundingMode.HALF_UP));
        // WA 不指定批次
        result.getLines().add(line);
    }

    /**
     * FIFO: 从最老批次依次消耗
     */
    private void resolveFIFO(Long warehouseId, Long skuId, int quantity, CostingResult result) {
        List<SelfStockBatch> batches = batchMapper.selectList(
                new LambdaQueryWrapper<SelfStockBatch>()
                        .eq(SelfStockBatch::getWarehouseId, warehouseId)
                        .eq(SelfStockBatch::getSkuId, skuId)
                        .eq(SelfStockBatch::getStatus, "ACTIVE")
                        .gt(SelfStockBatch::getRemainingQty, 0)
                        .orderByAsc(SelfStockBatch::getInboundDate)
        );

        if (batches.isEmpty()) {
            throw new RuntimeException("无可用库存批次: warehouseId=" + warehouseId + ", skuId=" + skuId);
        }

        int remaining = quantity;
        for (SelfStockBatch batch : batches) {
            if (remaining <= 0) break;

            int consume = Math.min(remaining, batch.getRemainingQty());
            CostingResult.CostingLine line = new CostingResult.CostingLine();
            line.setBatchId(batch.getId());
            line.setBatchNo(batch.getBatchNo());
            line.setQty(consume);
            line.setUnitCost(batch.getUnitCost());
            line.setLineCost(batch.getUnitCost().multiply(BigDecimal.valueOf(consume)).setScale(4, RoundingMode.HALF_UP));
            result.getLines().add(line);

            remaining -= consume;
        }

        if (remaining > 0) {
            throw new RuntimeException("库存不足: warehouseId=" + warehouseId + ", skuId=" + skuId
                    + ", 需要数量=" + quantity + ", 可用数量=" + (quantity - remaining));
        }
    }
}
