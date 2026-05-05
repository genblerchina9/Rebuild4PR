package com.mallmanagesystem.self.report;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.self.entity.SelfStockBatch;
import com.mallmanagesystem.self.entity.SelfWarehouse;
import com.mallmanagesystem.self.mapper.SelfStockBatchMapper;
import com.mallmanagesystem.self.mapper.SelfWarehouseMapper;
import com.mallmanagesystem.self.report.dto.R14QueryDTO;
import com.mallmanagesystem.self.report.vo.R14BatchAgeVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class R14BatchAgeService {

    private final SelfStockBatchMapper batchMapper;
    private final SelfWarehouseMapper warehouseMapper;

    public PageResult<R14BatchAgeVO> query(R14QueryDTO dto) {
        LambdaQueryWrapper<SelfStockBatch> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(SelfStockBatch::getStatus, "ACTIVE");
        wrapper.gt(SelfStockBatch::getRemainingQty, 0);
        if (dto.getWarehouseId() != null) {
            wrapper.eq(SelfStockBatch::getWarehouseId, dto.getWarehouseId());
        }
        if (dto.getSkuId() != null) {
            wrapper.eq(SelfStockBatch::getSkuId, dto.getSkuId());
        }
        wrapper.orderByAsc(SelfStockBatch::getInboundDate);

        Map<Long, String> warehouseNames = loadWarehouseNames();
        LocalDate today = LocalDate.now();

        Page<SelfStockBatch> page = new Page<>(dto.getPageNum(), dto.getPageSize());
        Page<SelfStockBatch> result = batchMapper.selectPage(page, wrapper);

        List<R14BatchAgeVO> vos = new ArrayList<R14BatchAgeVO>();
        for (SelfStockBatch batch : result.getRecords()) {
            R14BatchAgeVO vo = new R14BatchAgeVO();
            vo.setBatchId(batch.getId());
            vo.setBatchNo(batch.getBatchNo());
            vo.setWarehouseId(batch.getWarehouseId());
            vo.setWarehouseName(warehouseNames.get(batch.getWarehouseId()));
            vo.setSkuId(batch.getSkuId());
            vo.setRemainingQty(batch.getRemainingQty());
            vo.setUnitCost(batch.getUnitCost());
            vo.setTotalCost(batch.getUnitCost().multiply(BigDecimal.valueOf(batch.getRemainingQty())));

            if (batch.getInboundDate() != null) {
                vo.setInboundDate(batch.getInboundDate().toString());
                int agingDays = (int) ChronoUnit.DAYS.between(batch.getInboundDate(), today);
                vo.setAgingDays(agingDays);
                vo.setAgingBucket(classifyAging(agingDays));
                vo.setIsWarning(agingDays >= (dto.getAgingDays() != null ? dto.getAgingDays() : 90));
            }

            vos.add(vo);
        }

        return new PageResult<>(vos, result.getTotal(), result.getSize(), result.getCurrent());
    }

    private String classifyAging(int days) {
        if (days < 30) return "<30天";
        if (days < 90) return "30-90天";
        if (days < 180) return "90-180天";
        if (days < 365) return "180-365天";
        return "365天+";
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
