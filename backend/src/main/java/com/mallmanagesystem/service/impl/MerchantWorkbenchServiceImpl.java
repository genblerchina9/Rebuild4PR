package com.mallmanagesystem.service.impl;

import com.mallmanagesystem.dto.BatchIntentionDTO;
import com.mallmanagesystem.dto.MerchantEntryDTO;
import com.mallmanagesystem.dto.MerchantExitDTO;
import com.mallmanagesystem.dto.QuickIntentionDTO;
import com.mallmanagesystem.entity.MerchantIntention;
import com.mallmanagesystem.enums.LifecycleStageEnum;
import com.mallmanagesystem.mapper.MerchantIntentionMapper;
import com.mallmanagesystem.mapper.MerchantWorkbenchMapper;
import com.mallmanagesystem.mapper.MerchantInfoMapper;
import com.mallmanagesystem.mapper.MerchantBrandMapper;
import com.mallmanagesystem.service.IAssetShopService;
import com.mallmanagesystem.service.IAssetParkingService;
import com.mallmanagesystem.service.IAssetSharedSpaceService;
import com.mallmanagesystem.service.IAssetWarehouseService;
import com.mallmanagesystem.service.IAssetAdvertisingService;
import com.mallmanagesystem.service.IAssetOfficeSpaceService;
import com.mallmanagesystem.service.IMerchantIntentionService;
import com.mallmanagesystem.service.IMerchantWorkbenchService;
import com.mallmanagesystem.entity.AssetParking;
import com.mallmanagesystem.entity.AssetSharedSpace;
import com.mallmanagesystem.entity.AssetWarehouse;
import com.mallmanagesystem.entity.AssetAdvertising;
import com.mallmanagesystem.entity.AssetOfficeSpace;
import com.mallmanagesystem.vo.*;
import com.mallmanagesystem.vo.MerchantStatisticsVO.DistributionItem;
import com.mallmanagesystem.vo.MerchantStatisticsVO.FloorLeaseRate;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import org.springframework.beans.BeanUtils;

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
    private IAssetParkingService assetParkingService;

    @Autowired
    private IAssetSharedSpaceService assetSharedSpaceService;

    @Autowired
    private IAssetWarehouseService assetWarehouseService;

    @Autowired
    private IAssetAdvertisingService assetAdvertisingService;

    @Autowired
    private IAssetOfficeSpaceService assetOfficeSpaceService;

    @Autowired
    private IMerchantIntentionService merchantIntentionService;

    @Autowired
    private com.mallmanagesystem.service.IMerchantPlacementService merchantPlacementService;

    @Autowired
    private MerchantInfoMapper merchantInfoMapper;

    @Autowired
    private MerchantBrandMapper merchantBrandMapper;

    /**
     * 获取楼层数据（核心方法）
     */
    @Override
    public MerchantWorkbenchFloorVO getFloorDataByLayer(Long floorId, String layerType) {
        log.info("查询楼层数据, floorId: {}, layerType: {}", floorId, layerType);

        // 1. 加载铺位（带图层颜色，走动态SQL）
        List<AssetLayerVO> assets = new ArrayList<>(workbenchMapper.selectFloorAssetsWithLayer(floorId, layerType));

        // 2. 加载其他资产类型（使用基础状态着色）
        assets.addAll(loadOtherAssets(floorId));

        // 3. 计算统计数据
        Map<String, Integer> statistics = calculateStatistics(assets);

        // 4. 构建返回结果
        return MerchantWorkbenchFloorVO.builder()
                .layerType(layerType)
                .assets(assets)
                .statistics(statistics)
                .build();
    }

    /**
     * 加载非铺位资产（车位、共享空间、仓库、广告位）
     */
    private List<AssetLayerVO> loadOtherAssets(Long floorId) {
        log.info("开始加载非铺位资产, floorId: {}", floorId);
        List<AssetLayerVO> result = new ArrayList<>();

        // 车位
        try {
            List<AssetParking> parkings = assetParkingService.getByFloorId(floorId);
            log.info("车位数量: {}", parkings.size());
            for (AssetParking p : parkings) {
                AssetLayerVO vo = new AssetLayerVO();
                vo.setId(p.getId());
                vo.setName(p.getParkingName());
                vo.setArea(null);
                vo.setPositionData(p.getPosition());
                vo.setStatus(p.getStatus());
                vo.setCode(p.getParkingCode());
                vo.setAssetType("PARKING");
                vo.setLayerColor(getStatusColor(p.getStatus()));
                vo.setTooltip(buildNonShopTooltip(p.getParkingName(), null, p.getStatus(), "车位"));
                result.add(vo);
            }
        } catch (Exception e) {
            log.warn("加载车位数据失败, floorId: {}", floorId, e);
        }

        // 共享空间
        try {
            List<AssetSharedSpace> spaces = assetSharedSpaceService.getByFloorId(floorId);
            log.info("共享空间数量: {}", spaces.size());
            for (AssetSharedSpace s : spaces) {
                AssetLayerVO vo = new AssetLayerVO();
                vo.setId(s.getId());
                vo.setName(s.getSpaceName());
                vo.setArea(s.getArea());
                vo.setPositionData(s.getPosition());
                vo.setStatus(s.getStatus());
                vo.setCode(s.getSpaceCode());
                vo.setAssetType("SHARED_SPACE");
                vo.setLayerColor(getStatusColor(s.getStatus()));
                vo.setTooltip(buildNonShopTooltip(s.getSpaceName(), s.getArea(), s.getStatus(), "共享空间"));
                result.add(vo);
            }
        } catch (Exception e) {
            log.warn("加载共享空间数据失败, floorId: {}", floorId, e);
        }

        // 仓库
        try {
            List<AssetWarehouse> warehouses = assetWarehouseService.getByFloorId(floorId);
            log.info("仓库数量: {}", warehouses.size());
            for (AssetWarehouse w : warehouses) {
                AssetLayerVO vo = new AssetLayerVO();
                vo.setId(w.getId());
                vo.setName(w.getWarehouseName());
                vo.setArea(w.getTotalArea());
                vo.setPositionData(w.getPosition());
                vo.setStatus(w.getStatus());
                vo.setCode(w.getWarehouseCode());
                vo.setAssetType("WAREHOUSE");
                vo.setLayerColor(getStatusColor(w.getStatus()));
                vo.setTooltip(buildNonShopTooltip(w.getWarehouseName(), w.getTotalArea(), w.getStatus(), "仓库"));
                result.add(vo);
            }
        } catch (Exception e) {
            log.warn("加载仓库数据失败, floorId: {}", floorId, e);
        }

        // 广告位
        try {
            List<AssetAdvertising> ads = assetAdvertisingService.getByFloorId(floorId);
            log.info("广告位数量: {}", ads.size());
            for (AssetAdvertising a : ads) {
                AssetLayerVO vo = new AssetLayerVO();
                vo.setId(a.getId());
                vo.setName(a.getAdvertisingName());
                vo.setArea(a.getArea());
                vo.setPositionData(a.getPosition());
                vo.setStatus(a.getStatus());
                vo.setCode(a.getAdvertisingCode());
                vo.setAssetType("ADVERTISING");
                vo.setLayerColor(getStatusColor(a.getStatus()));
                vo.setTooltip(buildNonShopTooltip(a.getAdvertisingName(), a.getArea(), a.getStatus(), "广告位"));
                result.add(vo);
            }
        } catch (Exception e) {
            log.warn("加载广告位数据失败, floorId: {}", floorId, e);
        }

        // 写字间
        try {
            List<AssetOfficeSpace> offices = assetOfficeSpaceService.getByFloorId(floorId);
            log.info("写字间数量: {}", offices.size());
            for (AssetOfficeSpace o : offices) {
                AssetLayerVO vo = new AssetLayerVO();
                vo.setId(o.getId());
                vo.setName(o.getOfficeName());
                vo.setArea(o.getArea());
                vo.setPositionData(o.getPosition());
                vo.setStatus(o.getStatus());
                vo.setCode(o.getOfficeCode());
                vo.setAssetType("OFFICE_SPACE");
                vo.setLayerColor(getStatusColor(o.getStatus()));
                vo.setTooltip(buildNonShopTooltip(o.getOfficeName(), o.getArea(), o.getStatus(), "写字间"));
                result.add(vo);
            }
        } catch (Exception e) {
            log.warn("加载写字间数据失败, floorId: {}", floorId, e);
        }

        log.info("非铺位资产加载完成, floorId: {}, 总数: {}", floorId, result.size());
        return result;
    }

    /**
     * 根据资产状态获取颜色（非铺位资产统一着色）
     */
    private String getStatusColor(String status) {
        if (status == null) return "#DCDFE6";
        switch (status) {
            case "RENTED":
            case "OPERATING": return "#67C23A";
            case "RESERVED": return "#9B59B6";
            case "MAINTENANCE": return "#F56C6C";
            case "PENDING_EXIT": return "#E6A23C";
            default: return "#DCDFE6";
        }
    }

    /**
     * 构建非铺位资产的tooltip
     */
    private String buildNonShopTooltip(String name, java.math.BigDecimal area, String status, String typeLabel) {
        StringBuilder sb = new StringBuilder();
        sb.append(name != null ? name : "未命名");
        if (area != null) {
            sb.append(" | ").append(area).append("㎡");
        }
        sb.append(" | ");
        switch (status != null ? status : "") {
            case "RENTED": sb.append("已出租"); break;
            case "RESERVED": sb.append("预留"); break;
            case "MAINTENANCE": sb.append("维修"); break;
            case "PENDING_EXIT": sb.append("待退场"); break;
            default: sb.append("空置"); break;
        }
        sb.append(" | ").append(typeLabel);
        return sb.toString();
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

        // 3. 构建6个阶段的状态列表
        List<LifecycleStageVO> stages = buildLifecycleStages(detail, currentStage);

        // 4. 返回生命周期VO
        return AssetLifecycleVO.builder()
                .currentStage(currentStage)
                .stages(stages)
                .build();
    }

    /**
     * 计算当前生命周期阶段（核心算法）
     * 业务流程顺序：业态规划 → 招商政策 → 招商洽谈 → 招商意向 → 正式落位 → 正式签约
     * 算法：从最高阶段向下检查，找到有实际业务进展的最高阶段。
     *       支持跳级场景（如跳过洽谈直接生成意向/合同）。
     *       若无业务阶段数据，则从低到高找第一个未完成的设置阶段。
     */
    private String calculateCurrentStage(AssetMerchantDetailVO detail) {
        // ========== 1. 从最高业务阶段向下检查 ==========

        // 阶段6: 正式签约（有生效合同即到达签约阶段，支持跳过落位直接签约）
        if (detail.getContractId() != null &&
            ("ACTIVE".equals(detail.getContractStatus()) || "PENDING".equals(detail.getContractStatus()))) {
            return LifecycleStageEnum.CONTRACT_SIGNED.getCode();
        }

        // 阶段5: 正式落位（检查是否有正式落位记录）
        List<com.mallmanagesystem.entity.MerchantPlacement> placements = null;
        try {
            placements = merchantPlacementService.getActivePlacementsByShopId(detail.getId());
        } catch (Exception e) {
            log.warn("查询正式落位记录失败, assetId: {}", detail.getId(), e);
        }
        if (placements != null) {
            boolean hasActiveFormal = placements.stream()
                    .anyMatch(p -> Integer.valueOf(1).equals(p.getIsFormal()) && !"CANCELLED".equals(p.getStatus()));
            if (hasActiveFormal) {
                return LifecycleStageEnum.FORMAL_PLACEMENT.getCode();
            }
        }

        // 阶段4: 招商意向（有有效意向即表示已到达此阶段）
        if (detail.getIntentionStatus() != null &&
            ("ACTIVE".equals(detail.getIntentionStatus()) || "CONVERTED".equals(detail.getIntentionStatus()))) {
            return LifecycleStageEnum.INTENTION.getCode();
        }

        // 阶段3: 招商洽谈（有洽谈记录即表示已到达此阶段）
        if (detail.getNegotiationCount() != null && detail.getNegotiationCount() > 0) {
            return LifecycleStageEnum.NEGOTIATION.getCode();
        }

        // ========== 2. 无业务阶段数据时，从低到高找第一个未完成的设置阶段 ==========

        // 阶段1: 业态规划
        if (detail.getBusinessTypeId() == null) {
            return LifecycleStageEnum.BUSINESS_PLAN.getCode();
        }

        // 阶段2: 招商政策
        if (detail.getPolicyId() == null) {
            return LifecycleStageEnum.POLICY_SETTING.getCode();
        }

        // 设置都已完成但没有业务活动 → 处于洽谈阶段（等待开始招商洽谈）
        return LifecycleStageEnum.NEGOTIATION.getCode();
    }

    /**
     * 构建生命周期阶段列表（6阶段）
     */
    private List<LifecycleStageVO> buildLifecycleStages(
            AssetMerchantDetailVO detail,
            String currentStage
    ) {
        // 6个阶段顺序列表
        List<LifecycleStageEnum> stageOrder = Arrays.asList(
                LifecycleStageEnum.BUSINESS_PLAN,
                LifecycleStageEnum.POLICY_SETTING,
                LifecycleStageEnum.NEGOTIATION,
                LifecycleStageEnum.INTENTION,
                LifecycleStageEnum.FORMAL_PLACEMENT,
                LifecycleStageEnum.CONTRACT_SIGNED
        );

        // 特殊逻辑：合同已生效时，所有阶段标记为 COMPLETED
        boolean allCompleted = detail.getContractId() != null
                && "ACTIVE".equals(detail.getContractStatus());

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
            if (allCompleted) {
                status = "COMPLETED";
            } else if (i < currentIndex) {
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

        // 3. 补充字段：商户名称、品牌名称、资产名称、组织ID
        if (intention.getMerchantId() != null) {
            com.mallmanagesystem.entity.MerchantInfo merchant = merchantInfoMapper.selectById(intention.getMerchantId());
            if (merchant != null) {
                intention.setMerchantName(merchant.getMerchantName());
            }
        }
        if (intention.getBrandId() != null && !intention.getBrandId().isEmpty()) {
            java.util.List<Long> ids = new java.util.ArrayList<>();
            for (String s : intention.getBrandId().split(",")) {
                try { ids.add(Long.parseLong(s.trim())); } catch (NumberFormatException e) { /* skip */ }
            }
            if (!ids.isEmpty()) {
                java.util.List<String> names = merchantBrandMapper.selectBatchIds(ids).stream()
                    .map(b -> b.getBrandName()).filter(n -> n != null).collect(java.util.stream.Collectors.toList());
                if (!names.isEmpty()) {
                    intention.setBrandName(String.join(",", names));
                }
            }
        }
        if (intention.getAssetId() != null && "SHOP".equals(intention.getAssetType())) {
            com.mallmanagesystem.entity.AssetShop shop = assetShopService.getShopById(intention.getAssetId());
            if (shop != null) {
                intention.setAssetName(shop.getShopName());
                if (intention.getOrgId() == null && shop.getOrgId() != null) {
                    intention.setOrgId(shop.getOrgId());
                }
            }
        }

        // 4. 插入数据库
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
     * 批量创建意向（多铺位）
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void batchCreateIntention(BatchIntentionDTO dto) {
        log.info("批量创建意向, assetIds: {}, merchantId: {}", dto.getAssetIds(), dto.getMerchantId());

        for (Long assetId : dto.getAssetIds()) {
            QuickIntentionDTO single = new QuickIntentionDTO();
            BeanUtils.copyProperties(dto, single);
            single.setAssetId(assetId);
            quickCreateIntention(single);
        }

        log.info("批量创建意向成功, 共创建 {} 条", dto.getAssetIds().size());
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
        Map<String, String> colorMap = new LinkedHashMap<>();
        colorMap.put("ENTERED", "#67C23A");
        colorMap.put("RENOVATING", "#F39C12");
        colorMap.put("SIGNED", "#409EFF");
        colorMap.put("ACTIVE", "#E6A23C");
        colorMap.put("NEGOTIATING", "#F9C74F");
        colorMap.put("RESERVED", "#9B59B6");
        colorMap.put("MAINTENANCE", "#F56C6C");
        colorMap.put("PENDING_EXIT", "#E6A23C");
        colorMap.put("VACANT", "#909399");

        Map<String, String> nameMap = new HashMap<>();
        nameMap.put("ENTERED", "已开业");
        nameMap.put("RENOVATING", "装修中");
        nameMap.put("SIGNED", "已签约");
        nameMap.put("ACTIVE", "意向中");
        nameMap.put("NEGOTIATING", "洽谈中");
        nameMap.put("RESERVED", "预留");
        nameMap.put("MAINTENANCE", "维修中");
        nameMap.put("PENDING_EXIT", "待退场");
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
     * 设置铺位业态规划
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void setAssetBusinessType(Long assetId, Long businessTypeId) {
        log.info("设置铺位业态, assetId: {}, businessTypeId: {}", assetId, businessTypeId);
        com.mallmanagesystem.entity.AssetShop shop = assetShopService.getShopById(assetId);
        if (shop == null) {
            throw new RuntimeException("铺位不存在");
        }
        shop.setBusinessTypeId(businessTypeId);
        assetShopService.updateShop(shop);
        log.info("设置铺位业态成功, assetId: {}, businessTypeId: {}", assetId, businessTypeId);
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
        List<MerchantIntention> intentions = merchantIntentionService.getIntentionsByAssetId(dto.getAssetId(), null);
        for (MerchantIntention intention : intentions) {
            if ("ACTIVE".equals(intention.getIntentionStatus()) ||
                "CONVERTED".equals(intention.getIntentionStatus())) {
                merchantIntentionService.updateIntentionStatus(intention.getId(), "CANCELLED");
            }
        }
        log.info("商户退场成功, assetId: {}", dto.getAssetId());
    }

    /**
     * 获取铺位档案（完整历史时间线）
     */
    @Override
    public AssetArchiveVO getAssetArchive(Long assetId) {
        log.info("查询铺位档案, assetId: {}", assetId);

        // 1. 查询铺位基本信息
        com.mallmanagesystem.entity.AssetShop shop = assetShopService.getShopById(assetId);
        if (shop == null) {
            throw new RuntimeException("铺位不存在");
        }

        // 2. 查询时间线事件
        List<AssetTimelineEventVO> timelineEvents = workbenchMapper.selectAssetTimelineEvents(assetId);

        // 3. 查询统计数据
        Map<String, Object> stats = workbenchMapper.selectAssetArchiveStats(assetId);

        // 4. 确定当前状态和当前商户信息
        String currentStatus = resolveCurrentStatus(shop.getStatus());
        String currentMerchantName = null;
        String currentBrandName = null;
        Integer remainingDays = null;

        // 从活跃合同中获取当前商户和剩余天数
        for (AssetTimelineEventVO event : timelineEvents) {
            if ("CONTRACT".equals(event.getEventType()) && "ACTIVE".equals(event.getStatus())) {
                currentMerchantName = event.getMerchantName();
                currentBrandName = event.getBrandName();
                if (event.getEndDate() != null) {
                    long days = java.time.temporal.ChronoUnit.DAYS.between(LocalDate.now(), event.getEndDate());
                    remainingDays = days > 0 ? (int) days : 0;
                }
                // 有活跃合同时覆盖状态
                currentStatus = "OPERATING";
                break;
            }
        }

        // 如果没有活跃合同但有有效意向，标记为 UPCOMING
        if (remainingDays == null) {
            boolean hasActiveIntention = false;
            for (AssetTimelineEventVO event : timelineEvents) {
                if ("INTENTION".equals(event.getEventType()) && "UPCOMING".equals(event.getStatus())) {
                    hasActiveIntention = true;
                    break;
                }
            }
            if (hasActiveIntention && "VACANT".equals(currentStatus)) {
                // 保持 VACANT，但前端可通过意向事件判断
            }
        }

        // 5. 构建返回结果
        return AssetArchiveVO.builder()
                .assetId(shop.getId())
                .shopCode(shop.getShopCode())
                .shopName(shop.getShopName())
                .area(shop.getArea())
                .currentStatus(currentStatus)
                .currentMerchantName(currentMerchantName)
                .currentBrandName(currentBrandName)
                .totalMerchants(getIntValue(stats, "totalMerchants"))
                .totalVacantDays(getIntValue(stats, "totalVacantDays"))
                .avgLeaseYears(getBigDecimal(stats, "avgLeaseYears"))
                .remainingDays(remainingDays)
                .timelineEvents(timelineEvents != null ? timelineEvents : new ArrayList<AssetTimelineEventVO>())
                .build();
    }

    /**
     * 解析铺位状态为档案展示状态
     */
    private String resolveCurrentStatus(String shopStatus) {
        if (shopStatus == null) {
            return "VACANT";
        }
        switch (shopStatus) {
            case "RENTED":
            case "OPERATING":
                return "OPERATING";
            case "RESERVED":
                return "RESERVED";
            case "MAINTENANCE":
                return "RENOVATING";
            default:
                return "VACANT";
        }
    }

    /**
     * 从Map中获取Integer值
     */
    private Integer getIntValue(Map<String, Object> map, String key) {
        if (map == null || !map.containsKey(key)) {
            return 0;
        }
        Object value = map.get(key);
        if (value instanceof Number) {
            return ((Number) value).intValue();
        }
        return 0;
    }
}
