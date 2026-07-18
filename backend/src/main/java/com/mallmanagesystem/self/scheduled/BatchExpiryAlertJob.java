package com.mallmanagesystem.self.scheduled;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.mallmanagesystem.self.entity.SelfStockBatch;
import com.mallmanagesystem.self.mapper.SelfStockBatchMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.List;

/**
 * 批次临期预警定时任务
 * 每天凌晨2点检查即将到期的批次，标记为 NEAR_EXPIRY
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class BatchExpiryAlertJob {

    private final SelfStockBatchMapper batchMapper;

    @Value("${batch.expiry-warning-days:30}")
    private int warningDays;

    @Scheduled(cron = "0 0 2 * * ?")
    public void checkNearExpiry() {
        LocalDate today = LocalDate.now();
        LocalDate warningThreshold = today.plusDays(warningDays);

        // 查询 ACTIVE 且到期日在预警范围内的批次
        LambdaQueryWrapper<SelfStockBatch> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(SelfStockBatch::getStatus, "ACTIVE")
                .gt(SelfStockBatch::getRemainingQty, 0)
                .isNotNull(SelfStockBatch::getExpiryDate)
                .le(SelfStockBatch::getExpiryDate, warningThreshold)
                .gt(SelfStockBatch::getExpiryDate, today);

        List<SelfStockBatch> nearExpiry = batchMapper.selectList(wrapper);
        if (nearExpiry.isEmpty()) {
            log.info("批次临期检查完成，无临期批次");
            return;
        }

        for (SelfStockBatch batch : nearExpiry) {
            LambdaUpdateWrapper<SelfStockBatch> update = new LambdaUpdateWrapper<>();
            update.eq(SelfStockBatch::getId, batch.getId())
                    .set(SelfStockBatch::getStatus, "NEAR_EXPIRY");
            batchMapper.update(null, update);
            log.info("批次 {} 标记为临期，到期日: {}", batch.getBatchNo(), batch.getExpiryDate());
        }
        log.info("批次临期检查完成，共标记 {} 个批次", nearExpiry.size());
    }
}
