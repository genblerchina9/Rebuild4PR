package com.mallmanagesystem.self.report;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.entity.AssetShop;
import com.mallmanagesystem.entity.SalesRecord;
import com.mallmanagesystem.mapper.AssetShopMapper;
import com.mallmanagesystem.mapper.SalesRecordMapper;
import com.mallmanagesystem.self.report.dto.R21QueryDTO;
import com.mallmanagesystem.self.report.vo.R21BusinessStructureVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Slf4j
@Service
@RequiredArgsConstructor
public class R21BusinessStructureService {

    private final SalesRecordMapper salesRecordMapper;
    private final AssetShopMapper assetShopMapper;

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    public PageResult<R21BusinessStructureVO> query(R21QueryDTO dto) {
        LocalDate startDate = dto.getStartDate() != null ? LocalDate.parse(dto.getStartDate(), DATE_FMT) : LocalDate.now().withDayOfMonth(1);
        LocalDate endDate = dto.getEndDate() != null ? LocalDate.parse(dto.getEndDate(), DATE_FMT) : LocalDate.now();

        LambdaQueryWrapper<SalesRecord> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(SalesRecord::getStatus, "CONFIRMED");
        wrapper.eq(SalesRecord::getDeleted, 0);
        wrapper.ge(SalesRecord::getTransactionTime, startDate.atStartOfDay());
        wrapper.le(SalesRecord::getTransactionTime, endDate.atTime(23, 59, 59));
        if (dto.getStoreId() != null) {
            wrapper.eq(SalesRecord::getStoreId, dto.getStoreId());
        }

        List<SalesRecord> records = salesRecordMapper.selectList(wrapper);

        // Load shop area map
        Map<Long, BigDecimal> shopAreaMap = loadShopAreaMap();

        String metric = dto.getMetric() != null ? dto.getMetric() : "SALES";

        // Group by businessType
        Map<String, BigDecimal> amountMap = new HashMap<>();
        Map<String, Set<Long>> shopIdMap = new HashMap<>();
        amountMap.put("JOINT", BigDecimal.ZERO);
        amountMap.put("SELF_OPERATED", BigDecimal.ZERO);
        amountMap.put("RENTAL", BigDecimal.ZERO);

        for (SalesRecord record : records) {
            String bt = record.getBusinessType();
            if (bt == null || !amountMap.containsKey(bt)) {
                continue;
            }
            BigDecimal amt = getMetricAmount(record, metric);
            amountMap.put(bt, amountMap.get(bt).add(amt));
            if (record.getShopId() != null) {
                if (!shopIdMap.containsKey(bt)) {
                    shopIdMap.put(bt, new HashSet<Long>());
                }
                shopIdMap.get(bt).add(record.getShopId());
            }
        }

        BigDecimal totalAmount = BigDecimal.ZERO;
        for (BigDecimal v : amountMap.values()) {
            totalAmount = totalAmount.add(v);
        }

        List<R21BusinessStructureVO> vos = new ArrayList<R21BusinessStructureVO>();
        String[] types = {"JOINT", "SELF_OPERATED", "RENTAL"};
        String[] names = {"联营", "自营", "租赁"};
        for (int i = 0; i < types.length; i++) {
            R21BusinessStructureVO vo = new R21BusinessStructureVO();
            vo.setBusinessType(types[i]);
            vo.setBusinessTypeName(names[i]);
            vo.setAmount(amountMap.get(types[i]));
            if (totalAmount.compareTo(BigDecimal.ZERO) > 0) {
                vo.setPercentage(amountMap.get(types[i]).multiply(BigDecimal.valueOf(100))
                        .divide(totalAmount, 2, RoundingMode.HALF_UP));
            } else {
                vo.setPercentage(BigDecimal.ZERO);
            }
            Set<Long> shopIds = shopIdMap.get(types[i]);
            vo.setShopCount(shopIds != null ? shopIds.size() : 0);
            if (shopIds != null) {
                BigDecimal area = BigDecimal.ZERO;
                for (Long shopId : shopIds) {
                    BigDecimal shopArea = shopAreaMap.get(shopId);
                    if (shopArea != null) {
                        area = area.add(shopArea);
                    }
                }
                vo.setShopArea(area);
            } else {
                vo.setShopArea(BigDecimal.ZERO);
            }
            vos.add(vo);
        }

        return new PageResult<>(vos, (long) vos.size(), 20L, 1L);
    }

    private Map<Long, BigDecimal> loadShopAreaMap() {
        List<AssetShop> shops = assetShopMapper.selectList(null);
        Map<Long, BigDecimal> map = new HashMap<Long, BigDecimal>();
        for (AssetShop shop : shops) {
            if (shop.getArea() != null) {
                map.put(shop.getId(), shop.getArea());
            }
        }
        return map;
    }

    private BigDecimal getMetricAmount(SalesRecord record, String metric) {
        if ("REVENUE".equals(metric)) {
            return record.getNetAmount() != null ? record.getNetAmount() : BigDecimal.ZERO;
        } else if ("PROFIT".equals(metric)) {
            return record.getGrossProfit() != null ? record.getGrossProfit() : BigDecimal.ZERO;
        } else {
            return record.getGrossAmount() != null ? record.getGrossAmount() : BigDecimal.ZERO;
        }
    }
}
