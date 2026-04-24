package com.mallmanagesystem.ai.function.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.mallmanagesystem.ai.dto.AiFunctionResult;
import com.mallmanagesystem.ai.function.AiFunction;
import com.mallmanagesystem.entity.ContractPaymentPlan;
import com.mallmanagesystem.mapper.ContractPaymentPlanMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * AI Function: 逾期账单查询
 * <p>
 * 查询逾期N天以上的应收账单，返回逾期账单列表及总金额汇总。
 *
 * @author system
 * @version 1.0.0
 * @since 2026-04-23
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class GetOverdueBillsFunction implements AiFunction {

    private final ContractPaymentPlanMapper paymentPlanMapper;

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    @Override
    public String getName() {
        return "get_overdue_bills";
    }

    @Override
    public String getDescription() {
        return "查询逾期未付的应收账单列表，支持按逾期天数筛选，返回逾期账单明细和总金额汇总";
    }

    @Override
    public String getParameterSchema() {
        return "{\"type\":\"object\",\"properties\":{\"days\":{\"type\":\"integer\",\"description\":\"查询逾期N天以上的账单\",\"default\":30}}}";
    }

    @Override
    public String getRequiredPermission() {
        return "finance:bill:list";
    }

    @Override
    public AiFunctionResult execute(Map<String, Object> params, Long userId) {
        // 解析参数：days 默认 30
        int days = 30;
        if (params != null && params.containsKey("days")) {
            Object daysObj = params.get("days");
            if (daysObj instanceof Number) {
                days = ((Number) daysObj).intValue();
            } else if (daysObj instanceof String) {
                try {
                    days = Integer.parseInt((String) daysObj);
                } catch (NumberFormatException e) {
                    return AiFunctionResult.error("参数 days 格式错误，应为整数");
                }
            }
        }
        if (days < 1) {
            days = 30;
        }

        try {
            LocalDate dueDateThreshold = LocalDate.now().minusDays(days);

            // 查询逾期账单：状态为 OVERDUE 或 (状态为 CONFIRMED/PARTIAL 且 due_date < 今天)
            QueryWrapper<ContractPaymentPlan> wrapper = new QueryWrapper<>();
            wrapper.and(w -> w
                    .eq("status", "OVERDUE")
                    .or(or -> or
                            .in("status", "CONFIRMED", "PARTIAL")
                            .lt("due_date", LocalDate.now())
                    )
            );
            wrapper.lt("due_date", dueDateThreshold);
            wrapper.eq("deleted", 0);
            wrapper.orderByDesc("overdue_days");

            List<ContractPaymentPlan> overduePlans = paymentPlanMapper.selectList(wrapper);

            // 构建返回数据
            BigDecimal totalOverdueAmount = BigDecimal.ZERO;
            List<Map<String, Object>> billList = new ArrayList<>();
            for (ContractPaymentPlan plan : overduePlans) {
                Map<String, Object> item = new HashMap<>();
                item.put("id", plan.getId());
                item.put("billNo", plan.getBillNo());
                item.put("contractNo", plan.getContractNo());
                item.put("merchantName", plan.getMerchantName());
                item.put("assetName", plan.getAssetName());
                item.put("planAmount", plan.getPlanAmount());
                item.put("paidAmount", plan.getPaidAmount());
                BigDecimal outstanding = plan.getPlanAmount()
                        .subtract(plan.getPaidAmount() != null ? plan.getPaidAmount() : BigDecimal.ZERO);
                item.put("outstandingAmount", outstanding);
                item.put("dueDate", plan.getDueDate() != null ? plan.getDueDate().format(DATE_FMT) : null);
                item.put("overdueDays", plan.getOverdueDays());
                item.put("status", plan.getStatus());

                billList.add(item);
                totalOverdueAmount = totalOverdueAmount.add(outstanding);
            }

            Map<String, Object> data = new HashMap<>();
            data.put("minDays", days);
            data.put("totalOverdueAmount", totalOverdueAmount);
            data.put("overdueCount", billList.size());
            data.put("bills", billList);

            return AiFunctionResult.success(data);
        } catch (Exception e) {
            log.error("查询逾期账单失败", e);
            return AiFunctionResult.error("查询逾期账单失败: " + e.getMessage());
        }
    }
}
