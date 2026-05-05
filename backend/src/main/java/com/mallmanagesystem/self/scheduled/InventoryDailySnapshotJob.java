package com.mallmanagesystem.self.scheduled;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.mallmanagesystem.self.entity.InventorySummaryDaily;
import com.mallmanagesystem.self.entity.SelfStock;
import com.mallmanagesystem.self.entity.SelfStockBatch;
import com.mallmanagesystem.self.entity.SelfWarehouse;
import com.mallmanagesystem.self.mapper.InventorySummaryDailyMapper;
import com.mallmanagesystem.self.mapper.SelfStockBatchMapper;
import com.mallmanagesystem.self.mapper.SelfStockMapper;
import com.mallmanagesystem.self.mapper.SelfWarehouseMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Component
@RequiredArgsConstructor
public class InventoryDailySnapshotJob {

    private final SelfStockMapper stockMapper;
    private final SelfStockBatchMapper batchMapper;
    private final SelfWarehouseMapper warehouseMapper;
    private final InventorySummaryDailyMapper dailyMapper;

    /**
     * 每天凌晨2:00执行T+1快照
     */
    @Scheduled(cron = "0 0 2 * * ?")
    public void executeDailySnapshot() {
        LocalDate yesterday = LocalDate.now().minusDays(1);
        log.info("Starting inventory daily snapshot for date: {}", yesterday);

        // 查全量仓库
        List<SelfWarehouse> warehouses = warehouseMapper.selectList(null);
        Map<Long, String> warehouseNames = new HashMap<Long, String>();
        for (SelfWarehouse wh : warehouses) {
            warehouseNames.put(wh.getId(), wh.getWarehouseName());
        }

        // 查全量库存
        List<SelfStock> stocks = stockMapper.selectList(null);

        int count = 0;
        for (SelfStock stock : stocks) {
            // 检查是否已有快照
            LambdaQueryWrapper<InventorySummaryDaily> dupCheck = new LambdaQueryWrapper<>();
            dupCheck.eq(InventorySummaryDaily::getWarehouseId, stock.getWarehouseId())
                    .eq(InventorySummaryDaily::getSkuId, stock.getSkuId())
                    .eq(InventorySummaryDaily::getSnapshotDate, yesterday);
            if (dailyMapper.selectCount(dupCheck) > 0) {
                continue;
            }

            // 汇总当日变动从批次表
            int inboundQty = sumBatchInbound(stock.getWarehouseId(), stock.getSkuId(), yesterday);
            int outboundQty = sumBatchOutbound(stock.getWarehouseId(), stock.getSkuId(), yesterday);

            // 期初 = 当前 - 当日入库 + 当日出库
            int closingQty = stock.getQty() != null ? stock.getQty().intValue() : 0;
            int openingQty = closingQty - inboundQty + outboundQty;

            BigDecimal closingCost = stock.getTotalCost() != null ? stock.getTotalCost() : BigDecimal.ZERO;
            BigDecimal openingCost = closingCost;

            InventorySummaryDaily daily = new InventorySummaryDaily();
            daily.setOrgId(stock.getOrgId());
            daily.setWarehouseId(stock.getWarehouseId());
            daily.setWarehouseName(warehouseNames.get(stock.getWarehouseId()));
            daily.setSkuId(stock.getSkuId());
            daily.setSnapshotDate(yesterday);
            daily.setOpeningQty(openingQty);
            daily.setOpeningCost(openingCost);
            daily.setInboundQty(inboundQty);
            daily.setOutboundQty(outboundQty);
            daily.setAdjustQty(0);
            daily.setAdjustCost(BigDecimal.ZERO);
            daily.setClosingQty(closingQty);
            daily.setClosingCost(closingCost);
            daily.setCreateBy("SYSTEM");
            daily.setCreateTime(LocalDateTime.now());

            dailyMapper.insert(daily);
            count++;
        }

        log.info("Inventory daily snapshot completed: date={}, records={}", yesterday, count);
    }

    private int sumBatchInbound(Long warehouseId, Long skuId, LocalDate date) {
        LambdaQueryWrapper<SelfStockBatch> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(SelfStockBatch::getWarehouseId, warehouseId)
                .eq(SelfStockBatch::getSkuId, skuId)
                .eq(SelfStockBatch::getInboundDate, date);
        List<SelfStockBatch> batches = batchMapper.selectList(wrapper);
        int total = 0;
        for (SelfStockBatch b : batches) {
            total += b.getOriginalQty() != null ? b.getOriginalQty() : 0;
        }
        return total;
    }

    private int sumBatchOutbound(Long warehouseId, Long skuId, LocalDate date) {
        // Outbound tracking would require a transaction log table
        // For now, return 0 as outbound is tracked via sales confirmation
        return 0;
    }
}
