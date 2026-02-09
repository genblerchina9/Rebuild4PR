package com.mallmanagesystem.service.impl;

import com.mallmanagesystem.dto.MerchantEntryDTO;
import com.mallmanagesystem.dto.MerchantExitDTO;
import com.mallmanagesystem.dto.QuickIntentionDTO;
import com.mallmanagesystem.entity.MerchantIntention;
import com.mallmanagesystem.enums.LifecycleStageEnum;
import com.mallmanagesystem.mapper.MerchantIntentionMapper;
import com.mallmanagesystem.mapper.MerchantWorkbenchMapper;
import com.mallmanagesystem.service.IAssetShopService;
import com.mallmanagesystem.service.IMerchantIntentionService;
import com.mallmanagesystem.service.IMerchantWorkbenchService;
import com.mallmanagesystem.vo.*;
import com.mallmanagesystem.vo.MerchantStatisticsVO.DistributionItem;
import com.mallmanagesystem.vo.MerchantStatisticsVO.FloorLeaseRate;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 招商工作台Service实现类
 *
 * @author system
 * @version 1.0.0
 * @since 2026-02-02
 */
@Slf4j
@Service
public class MerchantWorkbenchServiceImpl implements IMerchantWorkbenchService {

    @Autowired
    private MerchantWorkbenchMapper workbenchMapper;

    @Autowired
    private MerchantIntentionMapper intentionMapper;

    @Autowired
    private IAssetShopService assetShopService;

    @Autowired
    private IMerchantIntentionService merchantIntentionService;

    /**
     * 获取楼层数据（核心方法）
     */
    @Override
    public MerchantWorkbenchFloorVO getFloorDataByLayer(Long floorId, String layerType) {
        log.info("查询楼层数据, floorId: {}, layerType: {}", floorId, layerType);

        // 1. 调用动态SQL查询资产列表
        List<AssetLayerVO> assets = workbenchMapper.selectFloorAssetsWithLayer(floorId, layerType);

        // 2. 计算统计数据
        Map<String, Integer> statistics = calculateStatistics(assets);

        // 3. 构建返回结果
        return MerchantWorkbenchFloorVO.builder()
                .layerType(layerType)
                .assets(assets)
                .statistics(statistics)
                .build();
    }

    /**
     * 计算统计数据（按颜色分组统计）
     */
    private Map<String, Integer> calculateStatistics(List<AssetLayerVO> assets) {
        if (assets == null || assets.isEmpty()) {
            return new HashMap<>();
        }

        // 按layerColor分组统计数量
        return assets.stream()
                .collect(Collectors.groupingBy(
                        AssetLayerVO::getLayerColor,
                        Collectors.collectingAndThen(
                                Collectors.counting(),
                                Long::intValue
                        )
                ));
    }

    /**
     * 获取资产详情
     */
    @Override
    public AssetMerchantDetailVO getAssetDetail(Long assetId) {
        log.info("查询资产详情, assetId: {}", assetId);

        AssetMerchantDetailVO detail = workbenchMapper.selectAssetDetailById(assetId);

        if (detail == null) {
            log.warn("资产不存在, assetId: {}", assetId);
            throw new RuntimeException("资产不存在");
        }

        return detail;
    }

    /**
     * 获取生命周期数据
     */
    @Override
    public AssetLifecycleVO getLifecycleData(Long assetId) {
        log.info("查询生命周期数据, assetId: {}", assetId);

        // 1. 查询资产详情
        AssetMerchantDetailVO detail = getAssetDetail(assetId);

        // 2. 计算当前所处阶段
        String currentStage = calculateCurrentStage(detail);

        // 3. 构建7个阶段的状态列表
        List<LifecycleStageVO> stages = buildLifecycleStages(detail, currentStage);

        // 4. 返回生命周期VO
        return AssetLifecycleVO.builder()
                .currentStage(currentStage)
                .stages(stages)
                .build();
    }

    /**
     * 计算当前生命周期阶段（核心算法）
     */
    private String calculateCurrentStage(AssetMerchantDetailVO detail) {
        // 阶段4: 签约入驻（意向已转合同）
        if ("CONVERTED".equals(detail.getIntentionStatus())) {
            log.debug("当前阶段: 签约入驻");
            return LifecycleStageEnum.CONTRACT_SIGNED.getCode();
        }

        // 阶段3: 招商执行（有意向或洽谈记录）
        if ("ACTIVE".equals(detail.getIntentionStatus()) ||
            (detail.getNegotiationCount() != null && detail.getNegotiationCount() > 0)) {
            log.debug("当前阶段: 招商执行");
            return LifecycleStageEnum.MERCHANT_EXECUTION.getCode();
        }

        // 阶段2: 业态规划（有业态且有政策）
        if (detail.getBusinessTypeId() != null && detail.getPolicyId() != null) {
            log.debug("当前阶段: 业态规划");
            return LifecycleStageEnum.BUSINESS_PLANNING.getCode();
        }

        // 阶段1: 资产维护（有基本信息）
        if (detail.getStatus() != null && detail.getArea() != null) {
            log.debug("当前阶段: 资产维护");
            return LifecycleStageEnum.ASSET_SETUP.getCode();
        }

        // 未开始
        log.debug("当前阶段: 未开始");
        return LifecycleStageEnum.NOT_STARTED.getCode();
    }

    /**
     * 构建生命周期阶段列表
     */
    private List<LifecycleStageVO> buildLifecycleStages(
            AssetMerchantDetailVO detail,
            String currentStage
    ) {
        // 阶段顺序列表（排除NOT_STARTED）
        List<LifecycleStageEnum> stageOrder = Arrays.asList(
                LifecycleStageEnum.ASSET_SETUP,
                LifecycleStageEnum.BUSINESS_PLANNING,
                LifecycleStageEnum.MERCHANT_EXECUTION,
                LifecycleStageEnum.CONTRACT_SIGNED,
                LifecycleStageEnum.BILLING_PAYMENT,
                LifecycleStageEnum.OPERATION_MGMT,
                LifecycleStageEnum.CONTRACT_RENEWAL
        );

        // 获取当前阶段的索引
        int currentIndex = -1;
        for (int i = 0; i < stageOrder.size(); i++) {
            if (stageOrder.get(i).getCode().equals(currentStage)) {
                currentIndex = i;
                break;
            }
        }

        // 构建阶段VO列表
        List<LifecycleStageVO> stages = new ArrayList<>();
        for (int i = 0; i < stageOrder.size(); i++) {
            LifecycleStageEnum stageEnum = stageOrder.get(i);

            // 确定状态
            String status;
            if (i < currentIndex) {
                status = "COMPLETED";
            } else if (i == currentIndex) {
                status = "IN_PROGRESS";
            } else {
                status = "PENDING";
            }

            // 获取完成时间（仅COMPLETED状态）
            LocalDateTime completedTime = null;
            String completedBy = null;
            if ("COMPLETED".equals(status)) {
                completedTime = getStageCompletedTime(detail, stageEnum.getCode());
            }

            // 构建阶段VO
            LifecycleStageVO stageVO = LifecycleStageVO.builder()
                    .stageKey(stageEnum.getCode())
                    .stageName(stageEnum.getName())
                    .stageDescription(stageEnum.getDescription())
                    .stageOrder(stageEnum.getOrder())
                    .status(status)
                    .completedTime(completedTime)
                    .completedBy(completedBy)
                    .build();

            stages.add(stageVO);
        }

        return stages;
    }

    /**
     * 获取阶段完成时间（基于现有数据推测）
     */
    private LocalDateTime getStageCompletedTime(AssetMerchantDetailVO detail, String stageKey) {
        // TODO: 实际项目中应该记录每个阶段的完成时间
        // 这里简化处理，返回null或根据现有字段推测
        return null;
    }

    /**
     * 快速创建意向
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void quickCreateIntention(QuickIntentionDTO dto) {
        log.info("快速创建意向, assetId: {}, merchantId: {}", dto.getAssetId(), dto.getMerchantId());

        // 1. 生成意向编号
        String intentionNo = generateIntentionNo();

        // 2. 构建意向实体
        MerchantIntention intention = new MerchantIntention();
        intention.setIntentionNo(intentionNo);
        intention.setAssetId(dto.getAssetId());
        intention.setMerchantId(dto.getMerchantId());
        intention.setAssetType("SHOP"); // 默认铺位类型
        intention.setIntentionDate(dto.getIntentionDate() != null ? dto.getIntentionDate() : LocalDate.now());
        intention.setProposedRent(dto.getProposedRent());
        intention.setProposedArea(dto.getProposedArea());
        intention.setProposedStartDate(dto.getProposedStartDate());
        intention.setProposedEndDate(dto.getProposedEndDate());
        intention.setRentFreePeriod(dto.getRentFreePeriod() != null ? dto.getRentFreePeriod() : 0);
        intention.setDepositAmount(dto.getDepositAmount());
        intention.setPaymentMethod(dto.getPaymentMethod() != null ? dto.getPaymentMethod() : "MONTHLY");
        intention.setIntentionStatus("ACTIVE"); // 默认有效状态
        intention.setRemark(dto.getRemark());

        // 映射前端表单补充字段
        intention.setBrandId(dto.getBrandId());
        intention.setSignCompany(dto.getSignCompany());
        intention.setRentCalculation(dto.getRentCalculation() != null ? dto.getRentCalculation() : "FIXED");
        intention.setCommissionRate(dto.getCommissionRate());
        intention.setGuaranteedAmount(dto.getGuaranteedAmount());
        intention.setManagementFee(dto.getManagementFee());
        intention.setAnnualIncreaseRate(dto.getAnnualIncreaseRate());
        intention.setBusinessPlan(dto.getBusinessPlan());
        intention.setSpecialRequirements(dto.getSpecialRequirements());

        // 意向金字段
        intention.setIntentionDepositStatus(
            dto.getIntentionDepositStatus() != null ? dto.getIntentionDepositStatus() : "UNPAID");
        intention.setDepositPaidAmount(dto.getDepositPaidAmount());

        // 3. 插入数据库
        int result = intentionMapper.insert(intention);

        if (result <= 0) {
            log.error("创建意向失败, dto: {}", dto);
            throw new RuntimeException("创建意向失败");
        }

        // 4. 自动预定铺位: AVAILABLE → RESERVED
        com.mallmanagesystem.entity.AssetShop shop = assetShopService.getShopById(dto.getAssetId());
        if (shop != null && "AVAILABLE".equals(shop.getStatus())) {
            assetShopService.updateShopStatus(dto.getAssetId(), "RESERVED");
            log.info("铺位已自动预定, assetId: {}", dto.getAssetId());
        }

        log.info("创建意向成功, intentionNo: {}", intentionNo);
    }

    /**
     * 生成意向编号
     */
    private String generateIntentionNo() {
        // 生成格式: INT + 年月日 + 4位随机数
        // 例如: INT20260202A1B2
        String date = LocalDate.now().toString().replace("-", "");
        String random = String.format("%04X", new Random().nextInt(65536));
        return "INT" + date + random;
    }

    /**
     * 获取楼层统计数据
     */
    @Override
    public MerchantStatisticsVO getStatistics(Long floorId) {
        log.info("查询楼层统计数据, floorId: {}", floorId);

        // 1. 查询招商进度分布
        List<DistributionItem> progressDistribution = buildProgressDistribution(floorId);

        // 2. 查询业态分布
        List<DistributionItem> businessTypeDistribution = buildBusinessTypeDistribution(floorId);

        // 3. 查询面积统计
        Map<String, Object> areaStats = workbenchMapper.selectAreaStatistics(floorId);

        // 4. 查询各楼层出租率
        List<FloorLeaseRate> floorLeaseRates = buildFloorLeaseRates();

        // 5. 构建返回结果
        return MerchantStatisticsVO.builder()
                .totalArea(getBigDecimal(areaStats, "totalArea"))
                .rentedArea(getBigDecimal(areaStats, "rentedArea"))
                .vacantArea(getBigDecimal(areaStats, "vacantArea"))
                .leaseRate(calculateLeaseRate(areaStats))
                .progressDistribution(progressDistribution)
                .businessTypeDistribution(businessTypeDistribution)
                .floorLeaseRates(floorLeaseRates)
                .build();
    }

    /**
     * 构建招商进度分布
     */
    private List<DistributionItem> buildProgressDistribution(Long floorId) {
        List<Map<String, Object>> rawData = workbenchMapper.selectProgressDistribution(floorId);

        // 预定义颜色映射
        Map<String, String> colorMap = new HashMap<>();
        colorMap.put("CONVERTED", "#67C23A");
        colorMap.put("ACTIVE", "#E6A23C");
        colorMap.put("NEGOTIATING", "#F9C74F");
        colorMap.put("VACANT", "#409EFF");

        Map<String, String> nameMap = new HashMap<>();
        nameMap.put("CONVERTED", "已签约");
        nameMap.put("ACTIVE", "意向中");
        nameMap.put("NEGOTIATING", "洽谈中");
        nameMap.put("VACANT", "待招商");

        // 初始化所有状态
        Map<String, Integer> countMap = new HashMap<>();
        for (String status : colorMap.keySet()) {
            countMap.put(status, 0);
        }

        // 填充实际数据
        for (Map<String, Object> row : rawData) {
            String status = (String) row.get("status");
            Number count = (Number) row.get("count");
            if (status != null && count != null) {
                countMap.put(status, count.intValue());
            }
        }

        // 构建结果列表
        return colorMap.keySet().stream()
                .map(status -> DistributionItem.builder()
                        .name(nameMap.get(status))
                        .value(countMap.get(status))
                        .color(colorMap.get(status))
                        .build())
                .collect(Collectors.toList());
    }

    /**
     * 构建业态分布
     */
    private List<DistributionItem> buildBusinessTypeDistribution(Long floorId) {
        List<Map<String, Object>> rawData = workbenchMapper.selectBusinessTypeDistribution(floorId);

        // 预定义颜色映射
        Map<String, String> colorMap = new HashMap<>();
        colorMap.put("RETAIL", "#409EFF");
        colorMap.put("FOOD", "#E6A23C");
        colorMap.put("ENTERTAINMENT", "#9B59B6");
        colorMap.put("SERVICE", "#67C23A");
        colorMap.put("NONE", "#DCDFE6");

        return rawData.stream()
                .map(row -> {
                    String name = (String) row.get("businessType");
                    String code = (String) row.get("businessTypeCode");
                    Number count = (Number) row.get("count");
                    String color = colorMap.getOrDefault(code, "#DCDFE6");

                    return DistributionItem.builder()
                            .name(name != null ? name : "未规划")
                            .value(count != null ? count.intValue() : 0)
                            .color(color)
                            .build();
                })
                .collect(Collectors.toList());
    }

    /**
     * 构建各楼层出租率
     */
    private List<FloorLeaseRate> buildFloorLeaseRates() {
        List<Map<String, Object>> rawData = workbenchMapper.selectFloorLeaseRates();

        return rawData.stream()
                .map(row -> {
                    String floorName = (String) row.get("floorName");
                    Number rate = (Number) row.get("leaseRate");

                    return FloorLeaseRate.builder()
                            .floor(floorName != null ? floorName : "未知")
                            .rate(rate != null ? new java.math.BigDecimal(rate.toString()) : java.math.BigDecimal.ZERO)
                            .build();
                })
                .collect(Collectors.toList());
    }

    /**
     * 从Map中获取BigDecimal值
     */
    private java.math.BigDecimal getBigDecimal(Map<String, Object> map, String key) {
        if (map == null || !map.containsKey(key)) {
            return java.math.BigDecimal.ZERO;
        }
        Object value = map.get(key);
        if (value instanceof java.math.BigDecimal) {
            return (java.math.BigDecimal) value;
        } else if (value instanceof Number) {
            return new java.math.BigDecimal(value.toString());
        }
        return java.math.BigDecimal.ZERO;
    }

    /**
     * 计算出租率
     */
    private java.math.BigDecimal calculateLeaseRate(Map<String, Object> areaStats) {
        java.math.BigDecimal totalArea = getBigDecimal(areaStats, "totalArea");
        java.math.BigDecimal rentedArea = getBigDecimal(areaStats, "rentedArea");

        if (totalArea.compareTo(java.math.BigDecimal.ZERO) == 0) {
            return java.math.BigDecimal.ZERO;
        }

        return rentedArea.divide(totalArea, 4, java.math.RoundingMode.HALF_UP);
    }

    /**
     * 设置铺位关联政策
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void setAssetPolicy(Long assetId, Long policyId) {
        log.info("设置铺位政策, assetId: {}, policyId: {}", assetId, policyId);
        com.mallmanagesystem.entity.AssetShop shop = assetShopService.getShopById(assetId);
        if (shop == null) {
            throw new RuntimeException("铺位不存在");
        }
        shop.setPolicyId(policyId);
        assetShopService.updateShop(shop);
        log.info("设置铺位政策成功, assetId: {}, policyId: {}", assetId, policyId);
    }

    /**
     * 商户进场（直接执行，不走工作流时调用）
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void merchantEntry(MerchantEntryDTO dto) {
        log.info("商户进场, assetId: {}", dto.getAssetId());
        assetShopService.updateShopStatus(dto.getAssetId(), "RENTED");
        log.info("商户进场成功, assetId: {}", dto.getAssetId());
    }

    /**
     * 商户退场（直接执行，不走工作流时调用）
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void merchantExit(MerchantExitDTO dto) {
        log.info("商户退场, assetId: {}", dto.getAssetId());
        // 1. 更新铺位状态为空置
        assetShopService.updateShopStatus(dto.getAssetId(), "AVAILABLE");
        // 2. 关闭该铺位的所有活跃意向
        List<MerchantIntention> intentions = merchantIntentionService.getIntentionsByAssetId(dto.getAssetId());
        for (MerchantIntention intention : intentions) {
            if ("ACTIVE".equals(intention.getIntentionStatus()) ||
                "CONVERTED".equals(intention.getIntentionStatus())) {
                merchantIntentionService.updateIntentionStatus(intention.getId(), "CANCELLED");
            }
        }
        log.info("商户退场成功, assetId: {}", dto.getAssetId());
    }
}
