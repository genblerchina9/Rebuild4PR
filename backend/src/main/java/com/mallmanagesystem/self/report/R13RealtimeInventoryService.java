package com.mallmanagesystem.self.report;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.self.entity.SelfStock;
import com.mallmanagesystem.self.entity.SelfStockBatch;
import com.mallmanagesystem.self.entity.SelfWarehouse;
import com.mallmanagesystem.self.mapper.SelfStockBatchMapper;
import com.mallmanagesystem.self.mapper.SelfStockMapper;
import com.mallmanagesystem.self.mapper.SelfWarehouseMapper;
import com.mallmanagesystem.self.report.dto.R13QueryDTO;
import com.mallmanagesystem.self.report.vo.R13RealtimeInventoryVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class R13RealtimeInventoryService {

    private final SelfStockMapper stockMapper;
    private final SelfStockBatchMapper batchMapper;
    private final SelfWarehouseMapper warehouseMapper;

    public PageResult<R13RealtimeInventoryVO> query(R13QueryDTO dto) {
        LambdaQueryWrapper<SelfStock> wrapper = new LambdaQueryWrapper<>();
        if (dto.getWarehouseId() != null) {
            wrapper.eq(SelfStock::getWarehouseId, dto.getWarehouseId());
        }
        if (dto.getSkuId() != null) {
            wrapper.eq(SelfStock::getSkuId, dto.getSkuId());
        }

        Map<Long, String> warehouseNames = loadWarehouseNames();

        Page<SelfStock> page = new Page<>(dto.getPageNum(), dto.getPageSize());
        Page<SelfStock> result = stockMapper.selectPage(page, wrapper);

        List<R13RealtimeInventoryVO> vos = new ArrayList<R13RealtimeInventoryVO>();
        for (SelfStock stock : result.getRecords()) {
            R13RealtimeInventoryVO vo = new R13RealtimeInventoryVO();
            vo.setWarehouseId(stock.getWarehouseId());
            vo.setWarehouseName(warehouseNames.get(stock.getWarehouseId()));
            vo.setSkuId(stock.getSkuId());
            vo.setQty(stock.getQty());
            vo.setAvgCost(stock.getAvgCost());
            vo.setTotalCost(stock.getTotalCost());
            vo.setSafetyStock(stock.getSafetyStock());

            if (stock.getSafetyStock() != null && stock.getQty() != null) {
                vo.setSafetyStockDiff(stock.getQty().subtract(BigDecimal.valueOf(stock.getSafetyStock())));
            }

            // Count active batches
            LambdaQueryWrapper<SelfStockBatch> batchWrapper = new LambdaQueryWrapper<>();
            batchWrapper.eq(SelfStockBatch::getWarehouseId, stock.getWarehouseId())
                    .eq(SelfStockBatch::getSkuId, stock.getSkuId())
                    .eq(SelfStockBatch::getStatus, "ACTIVE");
            Long batchCount = batchMapper.selectCount(batchWrapper);
            vo.setBatchCount(batchCount != null ? batchCount.intValue() : 0);

            vos.add(vo);
        }

        return new PageResult<>(vos, result.getTotal(), result.getSize(), result.getCurrent());
    }

    private Map<Long, String> loadWarehouseNames() {
        List<SelfWarehouse> warehouses = warehouseMapper.selectList(null);
        Map<Long, String> map = new HashMap<Long, String>();
        for (SelfWarehouse wh : warehouses) {
            map.put(wh.getId(), wh.getWarehouseName());
        }
        return map;
    }
}
