package com.mallmanagesystem.ai.function.impl;

import com.mallmanagesystem.ai.dto.AiFunctionResult;
import com.mallmanagesystem.ai.function.AiFunction;
import com.mallmanagesystem.entity.MerchantIntention;
import com.mallmanagesystem.service.IMerchantIntentionService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * AI Function: 意向商户查询
 * <p>
 * 根据状态筛选意向商户列表，并附带统计信息。
 *
 * @author system
 * @version 1.0.0
 * @since 2026-04-23
 */
@Component
@RequiredArgsConstructor
public class GetIntentionListFunction implements AiFunction {

    private final IMerchantIntentionService merchantIntentionService;

    @Override
    public String getName() {
        return "get_intention_list";
    }

    @Override
    public String getDescription() {
        return "查询招商意向商户列表，可按状态筛选（active有效/following跟进中/negotiating洽谈中/confirmed已确认/all全部），返回意向商户列表及统计信息";
    }

    @Override
    public String getParameterSchema() {
        return "{\"type\":\"object\",\"properties\":{\"status\":{\"type\":\"string\",\"description\":\"意向状态筛选\",\"enum\":[\"active\",\"following\",\"negotiating\",\"confirmed\",\"all\"]}},\"required\":[]}";
    }

    @Override
    public String getRequiredPermission() {
        return "merchant:intention:list";
    }

    @Override
    public AiFunctionResult execute(Map<String, Object> params, Long userId) {
        try {
            String status = params.get("status") != null ? params.get("status").toString() : "active";

            // 根据状态获取意向列表
            List<MerchantIntention> intentions;
            if ("all".equals(status)) {
                intentions = merchantIntentionService.getAllIntentions(null);
            } else {
                String intentionStatus = mapStatus(status);
                intentions = merchantIntentionService.getIntentionsByStatus(intentionStatus, null);
            }

            // 提取关键字段
            List<Map<String, Object>> intentionList = new ArrayList<>();
            for (MerchantIntention intention : intentions) {
                Map<String, Object> item = new HashMap<>();
                item.put("id", intention.getId());
                item.put("intentionNo", intention.getIntentionNo());
                item.put("merchantName", intention.getMerchantName());
                item.put("brandName", intention.getBrandName());
                item.put("assetName", intention.getAssetName());
                item.put("intentionStatus", intention.getIntentionStatus());
                item.put("confirmationStatus", intention.getConfirmationStatus());
                item.put("priorityLevel", intention.getPriorityLevel());
                item.put("proposedRent", intention.getProposedRent());
                item.put("proposedArea", intention.getProposedArea());
                item.put("proposedStartDate", intention.getProposedStartDate());
                item.put("proposedEndDate", intention.getProposedEndDate());
                item.put("intentionDate", intention.getIntentionDate());
                item.put("expiryDate", intention.getExpiryDate());
                item.put("depositPaidAmount", intention.getDepositPaidAmount());
                item.put("createTime", intention.getCreateTime());
                intentionList.add(item);
            }

            // 获取统计信息
            Map<String, Object> statistics = merchantIntentionService.getIntentionStatistics(null);

            Map<String, Object> data = new HashMap<>();
            data.put("intentions", intentionList);
            data.put("total", intentionList.size());
            data.put("statistics", statistics);
            data.put("filterStatus", status);

            return AiFunctionResult.success(data);
        } catch (Exception e) {
            return AiFunctionResult.error("查询意向商户列表失败: " + e.getMessage());
        }
    }

    /**
     * 将前端/AI传入的状态映射为数据库中的意向状态
     */
    private String mapStatus(String status) {
        switch (status) {
            case "active":
                return "ACTIVE";
            case "following":
                return "ACTIVE";
            case "negotiating":
                return "ACTIVE";
            case "confirmed":
                return "CONVERTED";
            default:
                return "ACTIVE";
        }
    }
}
