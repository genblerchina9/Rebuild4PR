package com.mallmanagesystem.self.scheduled;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.mallmanagesystem.self.entity.SelfPurchaseOrder;
import com.mallmanagesystem.self.mapper.SelfPurchaseOrderMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.List;

/**
 * 采购订单过期自动终止定时任务
 * 每天凌晨1点检查已过有效期的草稿/已确认订单，自动标记为已取消
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class PurchaseOrderExpireJob {

    private final SelfPurchaseOrderMapper orderMapper;

    @Scheduled(cron = "0 0 1 * * ?")
    public void expireOrders() {
        LocalDate today = LocalDate.now();
        LambdaQueryWrapper<SelfPurchaseOrder> wrapper = new LambdaQueryWrapper<>();
        wrapper.in(SelfPurchaseOrder::getStatus, "DRAFT", "CONFIRMED")
                .le(SelfPurchaseOrder::getOrderValidEnd, today)
                .isNotNull(SelfPurchaseOrder::getOrderValidEnd);

        List<SelfPurchaseOrder> expired = orderMapper.selectList(wrapper);
        if (expired.isEmpty()) {
            return;
        }

        for (SelfPurchaseOrder order : expired) {
            LambdaUpdateWrapper<SelfPurchaseOrder> update = new LambdaUpdateWrapper<>();
            update.eq(SelfPurchaseOrder::getId, order.getId())
                    .set(SelfPurchaseOrder::getStatus, "CANCELLED");
            orderMapper.update(null, update);
            log.info("采购订单 {} 已过期，自动取消", order.getOrderNo());
        }
        log.info("采购订单过期检查完成，共取消 {} 笔订单", expired.size());
    }
}
