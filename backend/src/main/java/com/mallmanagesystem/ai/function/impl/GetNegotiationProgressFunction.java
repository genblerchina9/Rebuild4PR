package com.mallmanagesystem.ai.function.impl;

import com.mallmanagesystem.ai.dto.AiFunctionResult;
import com.mallmanagesystem.ai.function.AiFunction;
import com.mallmanagesystem.entity.MerchantNegotiation;
import com.mallmanagesystem.service.IMerchantNegotiationService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * AI Function: 谈判进度汇总
 * <p>
 * 获取招商谈判的整体统计数据，可按意向ID筛选特定意向的洽谈记录。
 *
 * @author system
 * @version 1.0.0
 * @since 2026-04-23
 */
@Component
@RequiredArgsConstructor
public class GetNegotiationProgressFunction implements AiFunction {

    private final IMerchantNegotiationService merchantNegotiationService;

    @Override
    public String getName() {
        return "get_negotiation_progress";
    }

    @Override
    public String getDescription() {
        return "查询招商谈判进度汇总数据，包括洽谈记录统计、结果分布、方式分布和跟进情况，可按意向ID筛选";
    }

    @Override
    public String getParameterSchema() {
        return "{\"type\":\"object\",\"properties\":{\"intentionId\":{\"type\":\"integer\",\"description\":\"意向ID，传入时只返回该意向的洽谈记录\"}},\"required\":[]}";
    }

    @Override
    public String getRequiredPermission() {
        return "merchant:negotiation:list";
    }

    @Override
    public AiFunctionResult execute(Map<String, Object> params, Long userId) {
        try {
            // 如果指定了 intentionId，返回该意向的洽谈记录详情
            if (params.get("intentionId") != null) {
                Long intentionId = Long.valueOf(params.get("intentionId").toString());
                return getIntentionNegotiations(intentionId);
            }

            // 否则返回全局谈判统计
            return getGlobalStatistics();
        } catch (Exception e) {
            return AiFunctionResult.error("查询谈判进度汇总失败: " + e.getMessage());
        }
    }

    /**
     * 获取全局谈判统计数据
     */
    private AiFunctionResult getGlobalStatistics() {
        Map<String, Object> statistics = merchantNegotiationService.getNegotiationStatistics();

        // 获取最近洽谈记录（最多10条）
        List<MerchantNegotiation> recentNegotiations = merchantNegotiationService.getRecentNegotiations(10);
        List<Map<String, Object>> recentList = new ArrayList<>();
        for (MerchantNegotiation negotiation : recentNegotiations) {
            recentList.add(extractKeyFields(negotiation));
        }

        // 获取需要跟进的洽谈记录
        List<MerchantNegotiation> pendingFollowUps = merchantNegotiationService.getPendingFollowUps();
        List<Map<String, Object>> followUpList = new ArrayList<>();
        for (MerchantNegotiation negotiation : pendingFollowUps) {
            followUpList.add(extractKeyFields(negotiation));
        }

        Map<String, Object> data = new HashMap<>();
        data.put("statistics", statistics);
        data.put("recentNegotiations", recentList);
        data.put("pendingFollowUps", followUpList);
        data.put("pendingFollowUpCount", followUpList.size());

        return AiFunctionResult.success(data);
    }

    /**
     * 获取指定意向的洽谈记录
     */
    private AiFunctionResult getIntentionNegotiations(Long intentionId) {
        List<MerchantNegotiation> negotiations = merchantNegotiationService.getNegotiationsByIntentionId(intentionId);
        List<Map<String, Object>> negotiationList = new ArrayList<>();
        for (MerchantNegotiation negotiation : negotiations) {
            negotiationList.add(extractKeyFields(negotiation));
        }

        // 计算该意向的谈判汇总
        Map<String, Object> summary = new HashMap<>();
        summary.put("intentionId", intentionId);
        summary.put("totalRounds", negotiationList.size());

        // 统计结果分布
        Map<String, Long> resultDist = new HashMap<>();
        for (MerchantNegotiation n : negotiations) {
            if (n.getResult() != null && !n.getResult().isEmpty()) {
                resultDist.merge(n.getResult(), 1L, Long::sum);
            }
        }
        summary.put("resultDistribution", resultDist);

        // 最新洽谈记录
        Map<String, Object> latestNegotiation = negotiationList.isEmpty() ? null : negotiationList.get(0);
        summary.put("latestNegotiation", latestNegotiation);

        Map<String, Object> data = new HashMap<>();
        data.put("summary", summary);
        data.put("negotiations", negotiationList);

        return AiFunctionResult.success(data);
    }

    /**
     * 从洽谈记录中提取关键字段
     */
    private Map<String, Object> extractKeyFields(MerchantNegotiation negotiation) {
        Map<String, Object> item = new HashMap<>();
        item.put("id", negotiation.getId());
        item.put("merchantName", negotiation.getMerchantName());
        item.put("brandName", negotiation.getBrandName());
        item.put("assetName", negotiation.getAssetName());
        item.put("negotiationDate", negotiation.getNegotiationDate());
        item.put("negotiationType", negotiation.getNegotiationType());
        item.put("negotiationRound", negotiation.getNegotiationRound());
        item.put("result", negotiation.getResult());
        item.put("agreementStatus", negotiation.getAgreementStatus());
        item.put("probability", negotiation.getProbability());
        item.put("negotiator", negotiation.getNegotiator());
        item.put("followUpDate", negotiation.getFollowUpDate());
        item.put("nextSteps", negotiation.getNextSteps());
        item.put("intentionId", negotiation.getIntentionId());
        return item;
    }
}
