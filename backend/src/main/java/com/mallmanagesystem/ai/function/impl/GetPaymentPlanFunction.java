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
 * AI Function: 收付计划查询
 * <p>
 * 查询指定月份的应收计划汇总，包含各账单明细和合计金额。
 *
 * @author system
 * @version 1.0.0
 * @since 2026-04-23
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class GetPaymentPlanFunction implements AiFunction {

    private final ContractPaymentPlanMapper paymentPlanMapper;

    private static final DateTimeFormatter MONTH_FMT = DateTimeFormatter.ofPattern("yyyy-MM");
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    @Override
    public String getName() {
        return "get_payment_plan";
    }

    @Override
    public String getDescription() {
        return "查询指定月份的应收应付计划汇总，返回当月应收账单明细和合计金额";
    }

    @Override
    public String getParameterSchema() {
        return "{\"type\":\"object\",\"properties\":{\"period\":{\"type\":\"string\",\"description\":\"查询月份，格式YYYY-MM，默认当月\"}}}";
    }

    @Override
    public String getRequiredPermission() {
        return "finance:payment:list";
    }

    @Override
    public AiFunctionResult execute(Map<String, Object> params, Long userId) {
        // 解析参数：period 默认当月
        String period = LocalDate.now().format(MONTH_FMT);
        if (params != null && params.containsKey("period")) {
            Object periodObj = params.get("period");
            if (periodObj != null && !periodObj.toString().isEmpty()) {
                period = periodObj.toString();
            }
        }

        // 校验格式
        try {
            LocalDate.parse(period + "-01");
        } catch (Exception e) {
            return AiFunctionResult.error("参数 period 格式错误，应为 YYYY-MM");
        }

        try {
            // 查询该月份范围内的账单（period_start 或 period_end 与目标月份有交集）
            String monthStart = period + "-01";
            String monthEnd = LocalDate.parse(monthStart).plusMonths(1).minusDays(1).format(DATE_FMT);

            QueryWrapper<ContractPaymentPlan> wrapper = new QueryWrapper<>();
            wrapper.eq("deleted", 0);
            wrapper.and(w -> w
                    .ge("period_start", monthStart)
                    .le("period_start", monthEnd)
                    .or()
                    .ge("period_end", monthStart)
                    .le("period_end", monthEnd)
            );
            wrapper.orderByAsc("due_date");

            List<ContractPaymentPlan> plans = paymentPlanMapper.selectList(wrapper);

            // 按状态分组汇总
            BigDecimal totalPlanAmount = BigDecimal.ZERO;
            BigDecimal totalPaidAmount = BigDecimal.ZERO;
            Map<String, BigDecimal> byStatus = new HashMap<>();
            List<Map<String, Object>> planList = new ArrayList<>();

            for (ContractPaymentPlan plan : plans) {
                Map<String, Object> item = new HashMap<>();
                item.put("id", plan.getId());
                item.put("billNo", plan.getBillNo());
                item.put("contractNo", plan.getContractNo());
                item.put("merchantName", plan.getMerchantName());
                item.put("assetName", plan.getAssetName());
                item.put("periodNum", plan.getPeriodNum());
                item.put("planAmount", plan.getPlanAmount());
                item.put("paidAmount", plan.getPaidAmount());
                item.put("dueDate", plan.getDueDate() != null ? plan.getDueDate().format(DATE_FMT) : null);
                item.put("status", plan.getStatus());

                planList.add(item);

                BigDecimal planAmt = plan.getPlanAmount() != null ? plan.getPlanAmount() : BigDecimal.ZERO;
                BigDecimal paidAmt = plan.getPaidAmount() != null ? plan.getPaidAmount() : BigDecimal.ZERO;
                totalPlanAmount = totalPlanAmount.add(planAmt);
                totalPaidAmount = totalPaidAmount.add(paidAmt);

                String status = plan.getStatus() != null ? plan.getStatus() : "UNKNOWN";
                BigDecimal statusTotal = byStatus.get(status);
                byStatus.put(status, statusTotal != null ? statusTotal.add(planAmt) : planAmt);
            }

            Map<String, Object> data = new HashMap<>();
            data.put("period", period);
            data.put("totalPlanAmount", totalPlanAmount);
            data.put("totalPaidAmount", totalPaidAmount);
            data.put("totalOutstanding", totalPlanAmount.subtract(totalPaidAmount));
            data.put("billCount", planList.size());
            data.put("summaryByStatus", byStatus);
            data.put("plans", planList);

            return AiFunctionResult.success(data);
        } catch (Exception e) {
            log.error("查询收付计划失败", e);
            return AiFunctionResult.error("查询收付计划失败: " + e.getMessage());
        }
    }
}
