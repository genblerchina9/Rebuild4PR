package com.mallmanagesystem.ai.function.impl;

import com.mallmanagesystem.ai.dto.AiFunctionResult;
import com.mallmanagesystem.ai.function.AiFunction;
import com.mallmanagesystem.entity.MerchantBrand;
import com.mallmanagesystem.service.IMerchantBrandService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * AI Function: 品牌分布分析
 * <p>
 * 获取品牌分布统计数据，包括按等级、类型、合作状态的分布情况。
 *
 * @author system
 * @version 1.0.0
 * @since 2026-04-23
 */
@Component
@RequiredArgsConstructor
public class GetBrandDistributionFunction implements AiFunction {

    private final IMerchantBrandService merchantBrandService;

    @Override
    public String getName() {
        return "get_brand_distribution";
    }

    @Override
    public String getDescription() {
        return "查询品牌分布分析数据，包括品牌等级分布、类型分布、合作状态分布等统计信息";
    }

    @Override
    public String getParameterSchema() {
        return "{\"type\":\"object\",\"properties\":{},\"required\":[]}";
    }

    @Override
    public String getRequiredPermission() {
        return "merchant:brand:list";
    }

    @Override
    public AiFunctionResult execute(Map<String, Object> params, Long userId) {
        try {
            // 获取品牌基础统计
            Map<String, Object> statistics = merchantBrandService.getBrandStatistics();

            // 获取全部品牌用于详细分布分析
            List<MerchantBrand> allBrands = merchantBrandService.getAllBrands();

            // 按品牌等级分布
            Map<String, Long> levelDistribution = new HashMap<>();
            // 按品牌类型分布
            Map<String, Long> typeDistribution = new HashMap<>();
            // 按合作状态分布
            Map<String, Long> cooperationStatusDistribution = new HashMap<>();
            // 按审核状态分布
            Map<String, Long> approvalStatusDistribution = new HashMap<>();

            for (MerchantBrand brand : allBrands) {
                // 等级分布
                String level = brand.getBrandLevel();
                if (level != null && !level.isEmpty()) {
                    levelDistribution.merge(level, 1L, Long::sum);
                }

                // 类型分布
                String type = brand.getBrandType();
                if (type != null && !type.isEmpty()) {
                    typeDistribution.merge(type, 1L, Long::sum);
                }

                // 合作状态分布
                String cooperationStatus = brand.getCooperationStatus();
                if (cooperationStatus != null && !cooperationStatus.isEmpty()) {
                    cooperationStatusDistribution.merge(cooperationStatus, 1L, Long::sum);
                }

                // 审核状态分布
                String approvalStatus = brand.getApprovalStatus();
                if (approvalStatus != null && !approvalStatus.isEmpty()) {
                    approvalStatusDistribution.merge(approvalStatus, 1L, Long::sum);
                }
            }

            // 提取首选/备选品牌摘要
            List<Map<String, Object>> preferredBrands = new ArrayList<>();
            List<Map<String, Object>> alternativeBrands = new ArrayList<>();
            for (MerchantBrand brand : allBrands) {
                if (Integer.valueOf(1).equals(brand.getIsPreferred())) {
                    preferredBrands.add(extractBrandSummary(brand));
                }
                if (Integer.valueOf(1).equals(brand.getIsAlternative())) {
                    alternativeBrands.add(extractBrandSummary(brand));
                }
            }

            Map<String, Object> data = new HashMap<>();
            data.put("statistics", statistics);
            data.put("levelDistribution", levelDistribution);
            data.put("typeDistribution", typeDistribution);
            data.put("cooperationStatusDistribution", cooperationStatusDistribution);
            data.put("approvalStatusDistribution", approvalStatusDistribution);
            data.put("preferredBrands", preferredBrands);
            data.put("alternativeBrands", alternativeBrands);
            data.put("totalBrands", allBrands.size());

            return AiFunctionResult.success(data);
        } catch (Exception e) {
            return AiFunctionResult.error("查询品牌分布分析失败: " + e.getMessage());
        }
    }

    /**
     * 从品牌实体中提取摘要字段
     */
    private Map<String, Object> extractBrandSummary(MerchantBrand brand) {
        Map<String, Object> item = new HashMap<>();
        item.put("id", brand.getId());
        item.put("brandName", brand.getBrandName());
        item.put("brandCode", brand.getBrandCode());
        item.put("brandLevel", brand.getBrandLevel());
        item.put("brandType", brand.getBrandType());
        item.put("cooperationStatus", brand.getCooperationStatus());
        item.put("approvalStatus", brand.getApprovalStatus());
        item.put("industryId", brand.getIndustryId());
        item.put("contactPerson", brand.getContactPerson());
        item.put("contactPhone", brand.getContactPhone());
        return item;
    }
}
