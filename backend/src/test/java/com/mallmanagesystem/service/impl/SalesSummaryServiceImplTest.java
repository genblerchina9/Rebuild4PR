package com.mallmanagesystem.service.impl;

import com.mallmanagesystem.mapper.SalesSummaryDailyMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@DisplayName("SalesSummaryServiceImpl 快照服务测试")
public class SalesSummaryServiceImplTest {

    private SalesSummaryDailyMapper mapper;
    private SalesSummaryServiceImpl service;

    @BeforeEach
    void setUp() {
        mapper = mock(SalesSummaryDailyMapper.class);
        service = new SalesSummaryServiceImpl(mapper);
    }

    @Test
    @DisplayName("snapshotForDate: 先删后写，保证幂等")
    void snapshotForDate_deletesBeforeInserting() {
        LocalDate date = LocalDate.of(2026, 5, 1);
        when(mapper.deleteBySaleDate(date)).thenReturn(3);
        when(mapper.aggregateAndInsert(date)).thenReturn(5);

        int rowsWritten = service.snapshotForDate(date);

        verify(mapper, times(1)).deleteBySaleDate(date);
        verify(mapper, times(1)).aggregateAndInsert(date);
        assertEquals(5, rowsWritten);
    }

    @Test
    @DisplayName("snapshotForDate: 接受空日期抛 IllegalArgumentException")
    void snapshotForDate_nullDate_throwsException() {
        assertThrows(IllegalArgumentException.class, () -> service.snapshotForDate(null));
    }

    @Test
    @DisplayName("snapshotYesterday: 调用 snapshotForDate(yesterday)")
    void snapshotYesterday_passesYesterday() {
        when(mapper.deleteBySaleDate(any())).thenReturn(0);
        when(mapper.aggregateAndInsert(any())).thenReturn(2);

        int rowsWritten = service.snapshotYesterday();

        LocalDate expectedDate = LocalDate.now().minusDays(1);
        verify(mapper).deleteBySaleDate(expectedDate);
        verify(mapper).aggregateAndInsert(expectedDate);
        assertEquals(2, rowsWritten);
    }
}
