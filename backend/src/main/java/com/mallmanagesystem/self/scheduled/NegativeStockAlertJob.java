package com.mallmanagesystem.self.scheduled;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.mallmanagesystem.notification.NotificationHelper;
import com.mallmanagesystem.self.entity.SelfStock;
import com.mallmanagesystem.self.mapper.SelfStockMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;

/**
 * 负库存预警定时任务
 *
 * @author system
 * @since 2026-05-05
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class NegativeStockAlertJob {

    private final SelfStockMapper stockMapper;
    private final NotificationHelper notificationHelper;

    /**
     * 每天早上8点检查负库存
     */
    @Scheduled(cron = "0 0 8 * * ?")
    public void checkNegativeStock() {
        log.info("开始检查负库存...");

        LambdaQueryWrapper<SelfStock> wrapper = new LambdaQueryWrapper<>();
        wrapper.lt(SelfStock::getQty, BigDecimal.ZERO);
        List<SelfStock> negativeList = stockMapper.selectList(wrapper);

        if (negativeList.isEmpty()) {
            log.info("未发现负库存");
            return;
        }

        log.warn("发现 {} 条负库存记录", negativeList.size());

        // 发送负库存预警通知
        notificationHelper.notify(
            "SELF_NEGATIVE_STOCK_ALERT",
            null,
            "发现" + negativeList.size() + "条负库存"
        );
    }
}
