package com.mallmanagesystem.self.report;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.self.entity.InventorySummaryDaily;
import com.mallmanagesystem.self.mapper.InventorySummaryDailyMapper;
import com.mallmanagesystem.self.report.dto.R17QueryDTO;
import com.mallmanagesystem.self.report.vo.R17PSIVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class R17PSIReportService {

    private final InventorySummaryDailyMapper dailyMapper;

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    public PageResult<R17PSIVO> query(R17QueryDTO dto) {
        LocalDate startDate = dto.getStartDate() != null ? LocalDate.parse(dto.getStartDate(), DATE_FMT) : LocalDate.now().minusMonths(1);
        LocalDate endDate = dto.getEndDate() != null ? LocalDate.parse(dto.getEndDate(), DATE_FMT) : LocalDate.now();

        LambdaQueryWrapper<InventorySummaryDaily> wrapper = new LambdaQueryWrapper<>();
        wrapper.ge(InventorySummaryDaily::getSnapshotDate, startDate)
                .le(InventorySummaryDaily::getSnapshotDate, endDate);
        if (dto.getWarehouseId() != null) {
            wrapper.eq(InventorySummaryDaily::getWarehouseId, dto.getWarehouseId());
        }
        if (dto.getSkuId() != null) {
            wrapper.eq(InventorySummaryDaily::getSkuId, dto.getSkuId());
        }
        wrapper.orderByAsc(InventorySummaryDaily::getSnapshotDate);

        List<InventorySummaryDaily> records = dailyMapper.selectList(wrapper);

        List<R17PSIVO> vos = new ArrayList<R17PSIVO>();
        for (InventorySummaryDaily r : records) {
            R17PSIVO vo = new R17PSIVO();
            vo.setSkuId(r.getSkuId());
            vo.setSkuCode(r.getSkuCode());
            vo.setProductName(r.getProductName());
            vo.setWarehouseId(r.getWarehouseId());
            vo.setWarehouseName(r.getWarehouseName());
            vo.setPeriodDate(r.getSnapshotDate().toString());
            vo.setOpeningQty(r.getOpeningQty());
            vo.setOpeningCost(r.getOpeningCost());
            vo.setInboundQty(r.getInboundQty());
            vo.setInboundCost(r.getInboundCost());
            vo.setOutboundQty(r.getOutboundQty());
            vo.setOutboundCost(r.getOutboundCost());
            vo.setAdjustQty(r.getAdjustQty());
            vo.setAdjustCost(r.getAdjustCost());
            vo.setClosingQty(r.getClosingQty());
            vo.setClosingCost(r.getClosingCost());
            vos.add(vo);
        }

        return new PageResult<>(vos, (long) vos.size(), (long) dto.getPageSize(), (long) dto.getPageNum());
    }
}
