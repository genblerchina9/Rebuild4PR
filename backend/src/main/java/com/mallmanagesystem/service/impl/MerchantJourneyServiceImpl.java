package com.mallmanagesystem.service.impl;

import com.mallmanagesystem.entity.MerchantBrand;
import com.mallmanagesystem.entity.MerchantInfo;
import com.mallmanagesystem.mapper.MerchantBrandMapper;
import com.mallmanagesystem.mapper.MerchantInfoMapper;
import com.mallmanagesystem.mapper.MerchantJourneyMapper;
import com.mallmanagesystem.service.IMerchantJourneyService;
import com.mallmanagesystem.vo.MerchantJourneyStageVO;
import com.mallmanagesystem.vo.MerchantJourneyVO;
import com.mallmanagesystem.vo.SalesSummaryVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

/**
 * 商户旅程服务实现
 * 聚合商户全生命周期数据，构建旅程时间线
 *
 * @author system
 * @version 1.0.0
 * @since 2026-04-24
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MerchantJourneyServiceImpl implements IMerchantJourneyService {

    private final MerchantJourneyMapper journeyMapper;
    private final MerchantInfoMapper merchantInfoMapper;
    private final MerchantBrandMapper merchantBrandMapper;

    @Override
    public MerchantJourneyVO getJourney(Long merchantId) {
        // 1. 获取商户基本信息
        MerchantInfo merchant = merchantInfoMapper.selectById(merchantId);
        if (merchant == null) {
            throw new RuntimeException("商户不存在，merchantId: " + merchantId);
        }

        // 获取品牌信息
        String brandName = null;
        String brandLogo = null;
        if (merchant.getBrandId() != null) {
            MerchantBrand brand = merchantBrandMapper.selectById(merchant.getBrandId());
            if (brand != null) {
                brandName = brand.getBrandName();
                brandLogo = brand.getBrandLogo();
            }
        }

        // 2. 获取首次接触日期
        LocalDate firstContactDate = null;
        Map<String, Object> firstContactMap = journeyMapper.selectFirstContactDate(merchantId);
        if (firstContactMap != null && firstContactMap.get("first_contact_date") != null) {
            Object dateObj = firstContactMap.get("first_contact_date");
            if (dateObj instanceof LocalDateTime) {
                firstContactDate = ((LocalDateTime) dateObj).toLocalDate();
            } else if (dateObj instanceof LocalDate) {
                firstContactDate = (LocalDate) dateObj;
            } else if (dateObj instanceof java.sql.Timestamp) {
                firstContactDate = ((java.sql.Timestamp) dateObj).toLocalDateTime().toLocalDate();
            } else if (dateObj instanceof java.sql.Date) {
                firstContactDate = ((java.sql.Date) dateObj).toLocalDate();
            }
        }

        // 3. 获取关联铺位和合同数
        List<String> relatedShops = journeyMapper.selectRelatedShopCodes(merchantId);
        if (relatedShops == null) {
            relatedShops = new ArrayList<>();
        }
        Integer contractCount = journeyMapper.selectContractCount(merchantId);
        if (contractCount == null) {
            contractCount = 0;
        }

        // 4. 构建阶段列表
        List<MerchantJourneyStageVO> stages = buildStages(merchantId);

        // 5. 确定当前状态
        String currentStatus = determineCurrentStatus(merchant, stages);

        // 6. 构建销售汇总
        SalesSummaryVO salesSummary = buildSalesSummary(merchantId);

        return MerchantJourneyVO.builder()
                .merchantId(merchantId)
                .merchantName(merchant.getMerchantName())
                .brandName(brandName)
                .brandLogo(brandLogo)
                .currentStatus(currentStatus)
                .firstContactDate(firstContactDate)
                .relatedShops(relatedShops)
                .contractCount(contractCount)
                .stages(stages)
                .salesSummary(salesSummary)
                .build();
    }

    @Override
    public List<Map<String, Object>> searchMerchants(String keyword) {
        if (keyword == null || keyword.trim().isEmpty()) {
            return new ArrayList<>();
        }
        return journeyMapper.searchMerchants(keyword.trim());
    }

    /**
     * 构建商户旅程阶段列表
     * 阶段顺序: FIRST_CONTACT -> INTENTION -> CONTRACT_SIGNED -> RENOVATION -> OPERATION -> EXIT
     */
    private List<MerchantJourneyStageVO> buildStages(Long merchantId) {
        List<MerchantJourneyStageVO> stages = new ArrayList<>();
        LocalDate today = LocalDate.now();

        // 1. 首次接触阶段
        MerchantJourneyStageVO firstContactStage = buildFirstContactStage(merchantId, today);
        if (firstContactStage != null) {
            stages.add(firstContactStage);
        }

        // 2. 意向阶段
        List<Map<String, Object>> intentionStages = journeyMapper.selectIntentionStages(merchantId);
        if (intentionStages != null) {
            for (Map<String, Object> intention : intentionStages) {
                MerchantJourneyStageVO stage = buildIntentionStage(intention, today);
                if (stage != null) {
                    stages.add(stage);
                }
            }
        }

        // 3. 合同签约阶段 + 装修阶段
        List<Map<String, Object>> contractStages = journeyMapper.selectContractStages(merchantId);
        List<Long> contractIds = new ArrayList<>();
        if (contractStages != null) {
            for (Map<String, Object> contract : contractStages) {
                // 合同签约阶段
                MerchantJourneyStageVO contractStage = buildContractStage(contract, today);
                if (contractStage != null) {
                    stages.add(contractStage);
                }

                // 收集合同ID用于查询装修
                Object contractIdObj = contract.get("id");
                if (contractIdObj != null) {
                    contractIds.add(((Number) contractIdObj).longValue());
                }
            }
        }

        // 4. 装修阶段
        if (!contractIds.isEmpty()) {
            List<Map<String, Object>> renovationStages = journeyMapper.selectRenovationStages(contractIds);
            if (renovationStages != null) {
                for (Map<String, Object> renovation : renovationStages) {
                    MerchantJourneyStageVO stage = buildRenovationStage(renovation, today);
                    if (stage != null) {
                        stages.add(stage);
                    }
                }
            }
        }

        // 5. 退场阶段
        List<Map<String, Object>> terminationStages = journeyMapper.selectTerminationStages(merchantId);
        if (terminationStages != null) {
            for (Map<String, Object> termination : terminationStages) {
                MerchantJourneyStageVO stage = buildExitStage(termination, today);
                if (stage != null) {
                    stages.add(stage);
                }
            }
        }

        return stages;
    }

    /**
     * 构建首次接触阶段
     */
    private MerchantJourneyStageVO buildFirstContactStage(Long merchantId, LocalDate today) {
        Map<String, Object> firstContactMap = journeyMapper.selectFirstContactDate(merchantId);
        if (firstContactMap == null || firstContactMap.get("first_contact_date") == null) {
            return null;
        }

        LocalDate contactDate = convertToLocalDate(firstContactMap.get("first_contact_date"));
        if (contactDate == null) {
            return null;
        }

        Map<String, Object> details = new HashMap<>();
        details.put("contactDate", contactDate.toString());

        return MerchantJourneyStageVO.builder()
                .stageType("FIRST_CONTACT")
                .startDate(contactDate)
                .endDate(contactDate)
                .status("COMPLETED")
                .details(details)
                .build();
    }

    /**
     * 构建意向阶段
     */
    private MerchantJourneyStageVO buildIntentionStage(Map<String, Object> intention, LocalDate today) {
        LocalDate createDate = convertToLocalDate(intention.get("create_time"));
        String intentionStatus = intention.get("intention_status") != null
                ? intention.get("intention_status").toString() : "UNKNOWN";

        LocalDate confirmDate = convertToLocalDate(intention.get("confirm_time"));

        Map<String, Object> details = new HashMap<>();
        details.put("intentionId", intention.get("id"));
        details.put("assetId", intention.get("asset_id"));
        details.put("intentionStatus", intentionStatus);

        String status;
        if ("CONVERTED".equals(intentionStatus) || "CANCELLED".equals(intentionStatus) || "EXPIRED".equals(intentionStatus)) {
            status = "COMPLETED";
        } else {
            status = "IN_PROGRESS";
        }

        return MerchantJourneyStageVO.builder()
                .stageType("INTENTION")
                .startDate(createDate)
                .endDate(confirmDate)
                .status(status)
                .details(details)
                .build();
    }

    /**
     * 构建合同签约阶段
     */
    private MerchantJourneyStageVO buildContractStage(Map<String, Object> contract, LocalDate today) {
        LocalDate contractStart = convertToLocalDate(contract.get("contract_start"));
        LocalDate contractEnd = convertToLocalDate(contract.get("contract_end"));
        String contractStatus = contract.get("contract_status") != null
                ? contract.get("contract_status").toString() : "UNKNOWN";

        Map<String, Object> details = new HashMap<>();
        details.put("contractId", contract.get("id"));
        details.put("contractNo", contract.get("contract_no"));
        details.put("shopCode", contract.get("shop_code"));
        details.put("shopName", contract.get("shop_name"));
        details.put("brandName", contract.get("brand_name"));
        details.put("contractStatus", contractStatus);

        Object standardRent = contract.get("standard_rent");
        if (standardRent != null) {
            details.put("standardRent", standardRent);
        }

        String status;
        if ("ACTIVE".equals(contractStatus)) {
            // 活跃合同判断是否仍在有效期内
            if (contractEnd != null && !today.isAfter(contractEnd)) {
                status = "IN_PROGRESS";
            } else {
                status = "COMPLETED";
            }
        } else if ("EXPIRED".equals(contractStatus) || "TERMINATED".equals(contractStatus)) {
            status = "COMPLETED";
        } else {
            status = "IN_PROGRESS";
        }

        return MerchantJourneyStageVO.builder()
                .stageType("CONTRACT_SIGNED")
                .startDate(contractStart)
                .endDate(contractEnd)
                .status(status)
                .details(details)
                .build();
    }

    /**
     * 构建装修阶段
     */
    private MerchantJourneyStageVO buildRenovationStage(Map<String, Object> renovation, LocalDate today) {
        LocalDate startDate = convertToLocalDate(renovation.get("start_date"));
        LocalDate endDate = convertToLocalDate(renovation.get("end_date"));
        String renovationStatus = renovation.get("status") != null
                ? renovation.get("status").toString() : "UNKNOWN";

        Map<String, Object> details = new HashMap<>();
        details.put("contractId", renovation.get("contract_id"));
        details.put("renovationType", renovation.get("renovation_type"));
        details.put("renovationStatus", renovationStatus);

        String status;
        if ("OPENED".equals(renovationStatus) || "TERMINATED".equals(renovationStatus)) {
            status = "COMPLETED";
        } else if ("PENDING_ENTRY".equals(renovationStatus)) {
            status = "UPCOMING";
        } else {
            status = "IN_PROGRESS";
        }

        return MerchantJourneyStageVO.builder()
                .stageType("RENOVATION")
                .startDate(startDate)
                .endDate(endDate)
                .status(status)
                .details(details)
                .build();
    }

    /**
     * 构建退场阶段
     */
    private MerchantJourneyStageVO buildExitStage(Map<String, Object> termination, LocalDate today) {
        LocalDate terminationDate = convertToLocalDate(termination.get("termination_date"));

        Map<String, Object> details = new HashMap<>();
        details.put("contractId", termination.get("contract_id"));
        details.put("contractNo", termination.get("contract_no"));
        details.put("terminationReason", termination.get("termination_reason"));

        return MerchantJourneyStageVO.builder()
                .stageType("EXIT")
                .startDate(terminationDate)
                .endDate(terminationDate)
                .status("COMPLETED")
                .details(details)
                .build();
    }

    /**
     * 确定商户当前状态
     */
    private String determineCurrentStatus(MerchantInfo merchant, List<MerchantJourneyStageVO> stages) {
        // 如果有退场阶段，状态为EXITED
        for (MerchantJourneyStageVO stage : stages) {
            if ("EXIT".equals(stage.getStageType())) {
                return "EXITED";
            }
        }

        // 检查是否有进行中的阶段，从后往前判断
        List<String> stageOrder = Arrays.asList(
                "OPERATION", "RENOVATION", "CONTRACT_SIGNED", "INTENTION", "FIRST_CONTACT"
        );

        for (String stageType : stageOrder) {
            for (MerchantJourneyStageVO stage : stages) {
                if (stageType.equals(stage.getStageType()) && "IN_PROGRESS".equals(stage.getStatus())) {
                    return stageTypeToStatus(stageType);
                }
            }
        }

        // 根据商户状态判断
        String merchantStatus = merchant.getMerchantStatus();
        if ("SIGNED".equals(merchantStatus)) {
            return "OPERATING";
        } else if ("INTENTION".equals(merchantStatus)) {
            return "INTENTION";
        }

        return "RECRUITING";
    }

    /**
     * 阶段类型映射到商户状态
     */
    private String stageTypeToStatus(String stageType) {
        switch (stageType) {
            case "OPERATION":
                return "OPERATING";
            case "RENOVATION":
                return "OPERATING";
            case "CONTRACT_SIGNED":
                return "CONTRACTING";
            case "INTENTION":
                return "NEGOTIATING";
            case "FIRST_CONTACT":
                return "RECRUITING";
            default:
                return "RECRUITING";
        }
    }

    /**
     * 构建销售汇总
     */
    private SalesSummaryVO buildSalesSummary(Long merchantId) {
        List<Map<String, Object>> monthlyTrend = journeyMapper.selectSalesMonthlyTrend(merchantId);
        if (monthlyTrend == null) {
            monthlyTrend = new ArrayList<>();
        }

        BigDecimal totalSales = BigDecimal.ZERO;
        for (Map<String, Object> item : monthlyTrend) {
            Object amountObj = item.get("amount");
            if (amountObj != null) {
                totalSales = totalSales.add(new BigDecimal(amountObj.toString()));
            }
        }

        BigDecimal avgMonthlySales = BigDecimal.ZERO;
        if (!monthlyTrend.isEmpty()) {
            avgMonthlySales = totalSales.divide(new BigDecimal(monthlyTrend.size()), 2, RoundingMode.HALF_UP);
        }

        Integer paymentRecordCount = journeyMapper.selectPaymentRecordCount(merchantId);
        if (paymentRecordCount == null) {
            paymentRecordCount = 0;
        }

        return SalesSummaryVO.builder()
                .totalSales(totalSales)
                .avgMonthlySales(avgMonthlySales)
                .monthlyTrend(monthlyTrend)
                .paymentRecordCount(paymentRecordCount)
                .build();
    }

    /**
     * 将数据库返回的日期对象转换为LocalDate
     */
    private LocalDate convertToLocalDate(Object dateObj) {
        if (dateObj == null) {
            return null;
        }
        if (dateObj instanceof LocalDate) {
            return (LocalDate) dateObj;
        }
        if (dateObj instanceof LocalDateTime) {
            return ((LocalDateTime) dateObj).toLocalDate();
        }
        if (dateObj instanceof java.sql.Timestamp) {
            return ((java.sql.Timestamp) dateObj).toLocalDateTime().toLocalDate();
        }
        if (dateObj instanceof java.sql.Date) {
            return ((java.sql.Date) dateObj).toLocalDate();
        }
        if (dateObj instanceof java.util.Date) {
            return new java.sql.Timestamp(((java.util.Date) dateObj).getTime()).toLocalDateTime().toLocalDate();
        }
        return null;
    }
}
