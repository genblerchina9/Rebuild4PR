package com.mallmanagesystem.service.impl;

import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.entity.ContractPaymentPlan;
import com.mallmanagesystem.mapper.ContractPaymentPlanMapper;
import com.mallmanagesystem.notification.NotificationHelper;
import com.mallmanagesystem.service.IBillConfirmService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 账单确认服务实现
 *
 * @author system
 * @version 1.0.0
 * @since 2026-03-12
 */
@Slf4j
@Service
public class BillConfirmServiceImpl implements IBillConfirmService {

    @Resource
    private ContractPaymentPlanMapper paymentPlanMapper;

    @Resource
    private NotificationHelper notificationHelper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<Map<String, Object>> confirmBills(List<Long> billIds) {
        if (billIds == null || billIds.isEmpty()) {
            return Result.error("账单ID列表不能为空");
        }

        try {
            int confirmedCount = 0;
            int failedCount = 0;
            StringBuilder errorMessage = new StringBuilder();

            for (Long billId : billIds) {
                try {
                    ContractPaymentPlan bill = paymentPlanMapper.selectById(billId);
                    if (bill == null) {
                        failedCount++;
                        errorMessage.append("账单不存在: ").append(billId).append("; ");
                        log.warn("账单不存在，无法确认: billId={}", billId);
                        continue;
                    }

                    // 只允许确认状态为 CONFIRMED（商管已确认）的账单
                    if (!"CONFIRMED".equals(bill.getStatus())) {
                        failedCount++;
                        errorMessage.append("账单 ").append(bill.getBillNo()).append(" 状态不允许确认; ");
                        log.warn("账单状态不允许确认: billId={}, status={}", billId, bill.getStatus());
                        continue;
                    }

                    // 更新状态为商户已确认
                    bill.setStatus("MERCHANT_CONFIRMED");
                    bill.setMerchantConfirmedTime(LocalDateTime.now());
                    paymentPlanMapper.updateById(bill);

                    confirmedCount++;
                    log.info("账单已确认: billId={}, billNo={}", billId, bill.getBillNo());

                    // 通知财务账单已确认
                    try {
                        notificationHelper.notify("BILL_MERCHANT_CONFIRMED", billId, bill.getBillNo());
                    } catch (Exception e) {
                        log.warn("发送通知失败: billId={}, error={}", billId, e.getMessage());
                    }
                } catch (Exception e) {
                    failedCount++;
                    errorMessage.append("账单 ").append(billId).append(" 确认失败: ").append(e.getMessage()).append("; ");
                    log.error("确认账单失败: billId={}, error={}", billId, e.getMessage(), e);
                }
            }

            Map<String, Object> result = new HashMap<>();
            result.put("confirmedCount", confirmedCount);
            result.put("failedCount", failedCount);

            if (failedCount == 0) {
                return Result.success(result);
            } else if (confirmedCount == 0) {
                return Result.error("所有账单确认失败: " + errorMessage.toString());
            } else {
                return Result.success(result);
            }
        } catch (Exception e) {
            log.error("确认账单失败", e);
            return Result.error("确认失败: " + e.getMessage());
        }
    }
}
