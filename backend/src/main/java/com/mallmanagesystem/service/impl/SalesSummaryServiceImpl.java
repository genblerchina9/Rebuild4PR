package com.mallmanagesystem.service.impl;

import com.mallmanagesystem.mapper.SalesSummaryDailyMapper;
import com.mallmanagesystem.service.ISalesSummaryService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

@Slf4j
@Service
@RequiredArgsConstructor
public class SalesSummaryServiceImpl implements ISalesSummaryService {

    private final SalesSummaryDailyMapper mapper;

    @Override
    @Transactional
    public int snapshotForDate(LocalDate saleDate) {
        if (saleDate == null) {
            throw new IllegalArgumentException("saleDate 不能为空");
        }
        long start = System.currentTimeMillis();
        int deleted = mapper.deleteBySaleDate(saleDate);
        int inserted = mapper.aggregateAndInsert(saleDate);
        log.info("Snapshot {} done: deleted={}, inserted={}, took={}ms",
                saleDate, deleted, inserted, System.currentTimeMillis() - start);
        return inserted;
    }

    @Override
    public int snapshotYesterday() {
        return snapshotForDate(LocalDate.now().minusDays(1));
    }
}
