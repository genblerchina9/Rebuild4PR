package com.mallmanagesystem.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mallmanagesystem.common.BusinessException;
import com.mallmanagesystem.entity.ContractAmendment;
import com.mallmanagesystem.entity.ContractPeriod;
import com.mallmanagesystem.entity.MerchantContract;
import com.mallmanagesystem.entity.MerchantInfo;
import com.mallmanagesystem.entity.AssetShop;
import com.mallmanagesystem.mapper.ContractAmendmentMapper;
import com.mallmanagesystem.mapper.ContractPeriodMapper;
import com.mallmanagesystem.mapper.MerchantContractMapper;
import com.mallmanagesystem.mapper.MerchantInfoMapper;
import com.mallmanagesystem.mapper.AssetShopMapper;
import com.mallmanagesystem.service.IContractAmendmentService;
import com.mallmanagesystem.service.IContractHistoryService;
import com.mallmanagesystem.service.IContractPaymentPlanService;
import com.mallmanagesystem.service.IContractPeriodService;
import com.mallmanagesystem.vo.ContractAmendmentPageVO;
import com.mallmanagesystem.vo.ContractDetailVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 合同变更服务实现类
 *
 * <p>重构后的变更逻辑：
 * <ul>
 *   <li>变更数据按分段存储（afterData 存储分段 JSON）</li>
 *   <li>应用变更时：切割分段、删除生效日后旧分段、保存新分段</li>
 *   <li>联动更新：删除生效日后未支付账单、重新生成账单</li>
 * </ul>
 * </p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ContractAmendmentServiceImpl extends ServiceImpl<ContractAmendmentMapper, ContractAmendment>
        implements IContractAmendmentService {

    private final ContractAmendmentMapper contractAmendmentMapper;
    private final MerchantContractMapper merchantContractMapper;
    private final ContractPeriodMapper contractPeriodMapper;
    private final MerchantInfoMapper merchantInfoMapper;
    private final AssetShopMapper assetShopMapper;
    private final IContractHistoryService contractHistoryService;
    private final IContractPeriodService periodService;
    private final IContractPaymentPlanService paymentPlanService;
    private final ObjectMapper objectMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ContractAmendment createAmendment(Long contractId) {
        // 1. 校验合同
        MerchantContract contract = getAndValidateContract(contractId);

        // 2. 检查无进行中的变更
        if (contractAmendmentMapper.countActiveAmendments(contractId) > 0) {
            throw BusinessException.badRequest("该合同已有进行中的变更申请");
        }

        // 3. 生成变更编号
        int seq = contractAmendmentMapper.countAmendments(contractId) + 1;
        String amendmentNo = "BG-" + contract.getContractNo() + "-" + String.format("%02d", seq);

        // 4. 保存当前合同完整快照（含分段数据）
        ContractDetailVO detail = merchantContractMapper.selectContractDetail(contractId);
        String beforeSnapshot;
        try {
            beforeSnapshot = objectMapper.writeValueAsString(detail);
        } catch (Exception e) {
            throw new RuntimeException("序列化合同快照失败");
        }

        // 5. 创建变更申请
        ContractAmendment amendment = new ContractAmendment();
        amendment.setAmendmentNo(amendmentNo);
        amendment.setContractId(contractId);
        amendment.setContractNo(contract.getContractNo());
        amendment.setAmendmentType("COMPREHENSIVE");
        amendment.setBeforeSnapshot(beforeSnapshot);
        // 默认生效日期为当天
        amendment.setEffectiveDate(LocalDate.now());
        amendment.setStatus("DRAFT");

        this.save(amendment);
        log.info("变更申请已创建: {}, 合同={}", amendmentNo, contract.getContractNo());
        return amendment;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean updateAmendment(ContractAmendment amendment) {
        if (amendment == null || amendment.getId() == null) {
            throw BusinessException.badRequest("变更申请ID不能为空");
        }

        ContractAmendment existing = this.getById(amendment.getId());
        if (existing == null) {
            throw BusinessException.notFound("变更申请不存在");
        }
        if (!"DRAFT".equals(existing.getStatus())) {
            throw BusinessException.badRequest("仅草稿状态的变更申请可以修改");
        }

        // 验证生效日期
        if (amendment.getEffectiveDate() == null) {
            throw BusinessException.badRequest("生效日期不能为空");
        }

        // 验证分段数据格式（如果有）
        if (StringUtils.hasText(amendment.getAfterData())) {
            validatePeriodsData(amendment.getAfterData());
            // 生成变更摘要
            generateChangeSummaryFromPeriods(amendment, existing.getBeforeSnapshot());
        }

        // 更新字段
        existing.setAmendmentType(amendment.getAmendmentType());
        existing.setReason(amendment.getReason());
        existing.setEffectiveDate(amendment.getEffectiveDate());
        existing.setAfterData(amendment.getAfterData());
        existing.setChangeFields(amendment.getChangeFields());
        existing.setChangeSummary(amendment.getChangeSummary());

        return this.updateById(existing);
    }

    @Override
    public ContractAmendment getAmendmentDetail(Long amendmentId) {
        ContractAmendment amendment = this.getById(amendmentId);
        if (amendment == null) {
            throw BusinessException.notFound("变更申请不存在");
        }
        return amendment;
    }

    @Override
    public List<ContractAmendment> getAmendmentList(Long contractId) {
        return contractAmendmentMapper.selectByContractId(contractId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean submitAmendment(Long amendmentId) {
        ContractAmendment amendment = this.getById(amendmentId);
        if (amendment == null) {
            throw BusinessException.notFound("变更申请不存在");
        }
        if (!"DRAFT".equals(amendment.getStatus())) {
            throw BusinessException.badRequest("仅草稿状态可以提交审批");
        }
        if (!StringUtils.hasText(amendment.getAfterData())) {
            throw BusinessException.badRequest("请先填写变更内容");
        }
        if (amendment.getEffectiveDate() == null) {
            throw BusinessException.badRequest("请设置变更生效日期");
        }

        // 源头把关：校验生效日期对齐周期边界且晚于已锁定区间
        validateEffectiveDate(amendment.getContractId(), amendment.getEffectiveDate());

        amendment.setStatus("PENDING");
        return this.updateById(amendment);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deleteAmendment(Long amendmentId) {
        ContractAmendment amendment = this.getById(amendmentId);
        if (amendment == null) {
            throw BusinessException.notFound("变更申请不存在");
        }
        if (!"DRAFT".equals(amendment.getStatus())) {
            throw BusinessException.badRequest("仅草稿状态可以删除");
        }
        return this.removeById(amendmentId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void applyAmendment(Long amendmentId, String operator) {
        ContractAmendment amendment = this.getById(amendmentId);
        if (amendment == null || !"PENDING".equals(amendment.getStatus())) {
            return;
        }

        MerchantContract contract = getAndValidateContract(amendment.getContractId());
        LocalDate effectiveDate = amendment.getEffectiveDate();
        // 源头把关：应用前再次校验生效日期（防止审批期间账单状态变化导致生效日落入锁定区间）
        validateEffectiveDate(amendment.getContractId(), effectiveDate);
        // 禁止通过变更修改签约公司/收费主体（应走合同终止+重新签约）
        if (amendment.getChangeFields() != null
                && amendment.getChangeFields().toLowerCase().contains("signcompan")) {
            throw BusinessException.badRequest("不允许通过变更修改签约公司/收费主体，请走合同终止+重新签约流程");
        }
        int currentVersion = contract.getVersion() != null ? contract.getVersion() : 1;

        // 1. 保存历史快照（包含完整的分段和账单数据）
        String changeDiff = buildChangeDiff(amendment);
        contractHistoryService.saveSnapshot(contract.getId(), currentVersion, "AMENDMENT",
                amendmentId, amendment.getChangeSummary(), changeDiff, operator);

        // 2. 处理分段数据
        if (StringUtils.hasText(amendment.getAfterData())) {
            applyPeriodsAmendment(contract.getId(), effectiveDate, amendment.getAfterData());
        }

        // 3. 更新合同到期日（如果变更）
        if (contract.getContractEnd() != null && effectiveDate != null) {
            // 检查分段中是否有延长到期日的
            List<ContractPeriod> newPeriods = parsePeriodsFromJson(amendment.getAfterData());
            if (!newPeriods.isEmpty()) {
                LocalDate maxEndDate = newPeriods.stream()
                        .map(ContractPeriod::getEndDate)
                        .max(LocalDate::compareTo)
                        .orElse(contract.getContractEnd());
                if (maxEndDate.isAfter(contract.getContractEnd())) {
                    contract.setContractEnd(maxEndDate);
                }
            }
        }

        // 4. 版本号+1
        contract.setVersion(currentVersion + 1);
        merchantContractMapper.updateById(contract);

        // 5. 联动重算生效日后的账单（源头校验已保证该区间无 CONFIRMED/PAID/PARTIAL 账单）
        //    流程：删除生效日后未支付计划 → 重算月度费用 → 按期数+收费主体重新汇总生成计划
        paymentPlanService.regeneratePlansFromDate(contract.getId(), effectiveDate);
        log.info("合同变更账单重算完成: contractId={}, effectiveDate={}", contract.getId(), effectiveDate);

        // 7. 更新变更申请状态
        amendment.setStatus("APPROVED");
        amendment.setAppliedTime(LocalDateTime.now());
        amendment.setAppliedBy(operator);
        this.updateById(amendment);

        log.info("合同变更已应用: 变更={}, 合同={}, 新版本=v{}, 生效日期={}",
                amendment.getAmendmentNo(), contract.getContractNo(), currentVersion + 1, effectiveDate);
    }

    /**
     * 应用分段变更
     */
    private void applyPeriodsAmendment(Long contractId, LocalDate effectiveDate, String afterData) {
        // 1. 解析新分段数据
        List<ContractPeriod> newPeriods = parsePeriodsFromJson(afterData);
        if (newPeriods.isEmpty()) {
            log.warn("变更数据中没有分段信息, contractId={}", contractId);
            return;
        }

        // 2. 获取当前所有分段
        List<ContractPeriod> existingPeriods = periodService.getPeriodsByContractId(contractId);

        // 3. 删除生效日期后的旧分段（物理删除）
        int deletedCount = deletePeriodsAfterDate(contractId, effectiveDate);
        log.info("删除生效日期后分段 {} 条, contractId={}, effectiveDate={}", deletedCount, contractId, effectiveDate);

        // 4. 修改生效日期所在分段（如果生效日期在分段中间，需要切割）
        int startIndex = 1;
        for (ContractPeriod period : existingPeriods) {
            if (period.getEndDate() != null && period.getEndDate().isBefore(effectiveDate)) {
                startIndex++;
            }
        }

        // 5. 保存新分段
        periodService.batchSaveAmendmentPeriods(contractId, newPeriods, startIndex);
        log.info("保存变更分段 {} 条, contractId={}, startIndex={}", newPeriods.size(), contractId, startIndex);
    }

    /**
     * 删除指定日期后的分段（物理删除）
     */
    private int deletePeriodsAfterDate(Long contractId, LocalDate effectiveDate) {
        LambdaQueryWrapper<ContractPeriod> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(ContractPeriod::getContractId, contractId)
                .ge(ContractPeriod::getStartDate, effectiveDate);
        List<ContractPeriod> periodsToDelete = contractPeriodMapper.selectList(queryWrapper);

        // 物理删除分段及其子表
        for (ContractPeriod period : periodsToDelete) {
            periodService.deletePeriod(period.getId());
        }

        return periodsToDelete.size();
    }

    /**
     * 验证分段数据格式
     */
    private void validatePeriodsData(String afterData) {
        try {
            List<ContractPeriod> periods = objectMapper.readValue(afterData,
                    new TypeReference<List<ContractPeriod>>() {});
            if (periods == null || periods.isEmpty()) {
                throw BusinessException.badRequest("变更内容不能为空");
            }
            // 验证每个分段的必要字段
            for (int i = 0; i < periods.size(); i++) {
                ContractPeriod period = periods.get(i);
                if (period.getStartDate() == null || period.getEndDate() == null) {
                    throw BusinessException.badRequest("第 " + (i + 1) + " 个分段缺少日期信息");
                }
                if (period.getStartDate().isAfter(period.getEndDate())) {
                    throw BusinessException.badRequest("第 " + (i + 1) + " 个分段开始日期不能晚于结束日期");
                }
            }
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("解析分段数据失败", e);
            throw BusinessException.badRequest("变更数据格式错误: " + e.getMessage());
        }
    }

    /**
     * 从 JSON 解析分段数据
     */
    private List<ContractPeriod> parsePeriodsFromJson(String afterData) {
        try {
            return objectMapper.readValue(afterData,
                    new TypeReference<List<ContractPeriod>>() {});
        } catch (Exception e) {
            log.error("解析分段数据失败", e);
            return new ArrayList<>();
        }
    }

    /**
     * 生成变更摘要（基于分段数据）
     */
    private void generateChangeSummaryFromPeriods(ContractAmendment amendment, String beforeSnapshot) {
        try {
            List<ContractPeriod> newPeriods = parsePeriodsFromJson(amendment.getAfterData());
            if (newPeriods.isEmpty()) {
                amendment.setChangeSummary("无变更内容");
                amendment.setChangeFields("");
                return;
            }

            List<String> changedFields = new ArrayList<>();
            List<String> summaries = new ArrayList<>();

            // 检查分段数量变化
            int newPeriodCount = newPeriods.size();

            // 检查主要费用项变化（对比第一个分段）
            if (!newPeriods.isEmpty()) {
                ContractPeriod firstPeriod = newPeriods.get(0);

                if (firstPeriod.getRentStandard() != null) {
                    changedFields.add("standardRent");
                    summaries.add("租金标准: " + firstPeriod.getRentStandard());
                }
                if (firstPeriod.getCommissionRate() != null) {
                    changedFields.add("commissionRate");
                    summaries.add("扣率: " + firstPeriod.getCommissionRate() + "%");
                }
                if (firstPeriod.getGuaranteedAmount() != null) {
                    changedFields.add("guaranteedAmount");
                    summaries.add("保底金额: " + firstPeriod.getGuaranteedAmount());
                }
                if (firstPeriod.getPaymentCycle() != null) {
                    changedFields.add("paymentCycle");
                    summaries.add("付款周期: " + getPaymentCycleLabel(firstPeriod.getPaymentCycle()));
                }
            }

            // 检查分段数量
            summaries.add(0, "变更分段数: " + newPeriodCount);

            amendment.setChangeFields(String.join(",", changedFields));
            amendment.setChangeSummary(String.join("；", summaries));
        } catch (Exception e) {
            log.warn("生成变更摘要失败", e);
            amendment.setChangeSummary("分段数据变更");
        }
    }

    /**
     * 构建变更差异 JSON（用于历史快照）
     */
    private String buildChangeDiff(ContractAmendment amendment) {
        try {
            Map<String, Object> diff = new HashMap<>();
            diff.put("effectiveDate", amendment.getEffectiveDate());
            diff.put("changeSummary", amendment.getChangeSummary());
            diff.put("periods", parsePeriodsFromJson(amendment.getAfterData()));
            return objectMapper.writeValueAsString(diff);
        } catch (Exception e) {
            log.error("构建变更差异失败", e);
            return "{}";
        }
    }

    /**
     * 获取付款周期标签
     */
    private String getPaymentCycleLabel(String paymentCycle) {
        if (paymentCycle == null) {
            return "";
        }
        Map<String, String> labels = new HashMap<>();
        labels.put("MONTHLY", "月付");
        labels.put("QUARTERLY", "季付");
        labels.put("SEMI_ANNUAL", "半年付");
        labels.put("HALF_YEARLY", "半年付");
        labels.put("YEARLY", "年付");
        return labels.getOrDefault(paymentCycle, paymentCycle);
    }

    /**
     * 校验变更生效日期（源头把关）
     * <p>规则：
     * <ul>
     *   <li>生效日期必须对齐某分段起始日（账单周期边界），避免周期中间生效导致账单切割</li>
     *   <li>生效日期必须晚于所有已锁定分段的结束日，保证变更只作用于未确认/未收款的未来区间</li>
     * </ul>
     * 这样从源头保证：变更区间内不存在 CONFIRMED/PAID/PARTIAL 账单，
     * 后续账单重算只需处理未支付账单，无需面对"已收款账单如何冲抵"的难题。
     * </p>
     */
    private void validateEffectiveDate(Long contractId, LocalDate effectiveDate) {
        if (effectiveDate == null) {
            throw BusinessException.badRequest("变更生效日期不能为空");
        }
        List<ContractPeriod> periods = periodService.getPeriodsByContractId(contractId);
        if (periods == null || periods.isEmpty()) {
            throw BusinessException.badRequest("合同无分段配置，无法发起变更");
        }

        // 1. 生效日期必须对齐某分段起始日（账单周期边界）
        boolean aligned = false;
        for (ContractPeriod period : periods) {
            if (effectiveDate.equals(period.getStartDate())) {
                aligned = true;
                break;
            }
        }
        if (!aligned) {
            throw BusinessException.badRequest("变更生效日期必须对齐账单周期起始日（某分段的开始日期）");
        }

        // 2. 生效日期必须晚于已锁定区间（已确认/已收款账单所在分段）的结束日
        List<Long> lockedPeriodIds = paymentPlanService.getLockedPeriodIds(contractId);
        if (lockedPeriodIds != null && !lockedPeriodIds.isEmpty()) {
            LocalDate maxLockedEnd = null;
            for (ContractPeriod period : periods) {
                if (period.getId() != null && lockedPeriodIds.contains(period.getId())) {
                    if (period.getEndDate() != null
                            && (maxLockedEnd == null || period.getEndDate().isAfter(maxLockedEnd))) {
                        maxLockedEnd = period.getEndDate();
                    }
                }
            }
            if (maxLockedEnd != null && !effectiveDate.isAfter(maxLockedEnd)) {
                throw BusinessException.badRequest(
                        "变更生效日期必须晚于已确认/已收款的账单周期结束日（" + maxLockedEnd
                                + "），不允许变更已生成账单的区间");
            }
        }
    }

    private MerchantContract getAndValidateContract(Long contractId) {
        MerchantContract contract = merchantContractMapper.selectById(contractId);
        if (contract == null) {
            throw BusinessException.notFound("合同不存在");
        }
        if (!"ACTIVE".equals(contract.getContractStatus())) {
            throw BusinessException.badRequest("仅生效中的合同可以发起变更");
        }
        return contract;
    }

    private BigDecimal toBigDecimal(Object value) {
        if (value == null) {
            return null;
        }
        return new BigDecimal(value.toString());
    }

    @Override
    public ContractAmendmentPageVO getAmendmentPage(Long contractId) {
        // 1. 获取原合同详情
        MerchantContract contract = getAndValidateContract(contractId);

        // 2. 检查是否有进行中的变更
        int activeCount = contractAmendmentMapper.countActiveAmendments(contractId);
        boolean hasPendingAmendment = activeCount > 0;

        // 3. 构建返回对象
        ContractAmendmentPageVO pageVO = new ContractAmendmentPageVO();
        pageVO.setContractId(contractId);
        pageVO.setContractNo(contract.getContractNo());
        pageVO.setContractStatus(contract.getContractStatus());
        pageVO.setMerchantId(contract.getMerchantId());
        pageVO.setAssetName(contract.getAssetName());
        pageVO.setAssetIdStr(contract.getAssetIdStr());
        pageVO.setLeaseArea(contract.getLeaseArea() != null ? contract.getLeaseArea().doubleValue() : null);
        pageVO.setContractStart(contract.getContractStart());
        pageVO.setContractEnd(contract.getContractEnd());

        // 签约信息
        pageVO.setSignPersonId(contract.getSignPersonId());
        pageVO.setSignPerson(contract.getSignPerson());
        pageVO.setSignCompanyIdStr(contract.getSignCompanyIdStr());
        pageVO.setSignCompany(contract.getSignCompany());

        // 租金条款
        pageVO.setRentCalculation(contract.getRentCalculation());
        pageVO.setStandardRent(contract.getStandardRent() != null ? contract.getStandardRent().doubleValue() : null);
        pageVO.setCommissionRate(contract.getCommissionRate() != null ? contract.getCommissionRate().doubleValue() : null);
        pageVO.setGuaranteedAmount(contract.getGuaranteedAmount() != null ? contract.getGuaranteedAmount().doubleValue() : null);
        pageVO.setManagementFee(contract.getManagementFee() != null ? contract.getManagementFee().doubleValue() : null);
        pageVO.setPromotionFund(contract.getPromotionFund() != null ? contract.getPromotionFund().doubleValue() : null);
        pageVO.setRentFreePeriod(contract.getRentFreePeriod());
        pageVO.setOperationFreePeriod(contract.getOperationFreePeriod());
        pageVO.setAnnualIncreaseRate(contract.getAnnualIncreaseRate() != null ? contract.getAnnualIncreaseRate().doubleValue() : null);
        pageVO.setIncreaseCycle(contract.getIncreaseCycle());
        pageVO.setDepositAmount(contract.getDepositAmount() != null ? contract.getDepositAmount().doubleValue() : null);
        pageVO.setDepositMonths(contract.getDepositMonths());
        pageVO.setPaymentMethod(contract.getPaymentMethod());

        // 合同条款
        pageVO.setSpecialTerms(contract.getSpecialTerms());
        pageVO.setRemark(contract.getRemark());

        // 4. 获取商户名称
        if (contract.getMerchantId() != null) {
            MerchantInfo merchant = merchantInfoMapper.selectById(contract.getMerchantId());
            if (merchant != null) {
                pageVO.setMerchantName(merchant.getMerchantName());
            }
        }

        // 5. 获取分段数据
        List<ContractPeriod> periods = periodService.getPeriodsByContractId(contractId);
        List<Map<String, Object>> periodMaps = new ArrayList<>();
        for (ContractPeriod period : periods) {
            Map<String, Object> periodMap = new HashMap<>();
            periodMap.put("id", period.getId());
            periodMap.put("periodName", period.getPeriodName());
            periodMap.put("startDate", period.getStartDate());
            periodMap.put("endDate", period.getEndDate());
            periodMap.put("months", period.getPeriodIndex());
            periodMap.put("standardRent", period.getRentStandard());
            periodMap.put("commissionRate", period.getCommissionRate());
            periodMap.put("guaranteedAmount", period.getGuaranteedAmount());
            periodMap.put("paymentCycle", period.getPaymentCycle());
            periodMap.put("increaseType", period.getIncreaseType());
            periodMap.put("increaseValue", period.getIncreaseValue());
            periodMap.put("sortOrder", period.getPeriodIndex());
            periodMaps.add(periodMap);
        }
        pageVO.setPeriods(periodMaps);

        // 6. 获取锁定的分段ID（已确认账单的分段）
        List<Long> lockedPeriodIds = paymentPlanService.getLockedPeriodIds(contractId);
        pageVO.setLockedPeriodIds(lockedPeriodIds);

        // 7. 如果有进行中的变更，获取变更数据
        if (hasPendingAmendment) {
            LambdaQueryWrapper<ContractAmendment> queryWrapper = new LambdaQueryWrapper<>();
            queryWrapper.eq(ContractAmendment::getContractId, contractId)
                    .in(ContractAmendment::getStatus, "DRAFT", "PENDING")
                    .orderByDesc(ContractAmendment::getCreateTime)
                    .last("LIMIT 1");
            ContractAmendment amendment = this.getOne(queryWrapper);
            if (amendment != null) {
                pageVO.setAmendmentId(amendment.getId());
                pageVO.setAmendmentNo(amendment.getAmendmentNo());
                pageVO.setAmendmentType(amendment.getAmendmentType());
                pageVO.setReason(amendment.getReason());
                pageVO.setEffectiveDate(amendment.getEffectiveDate());
                pageVO.setStatus(amendment.getStatus());
                pageVO.setChangeSummary(amendment.getChangeSummary());

                // 解析afterData
                if (StringUtils.hasText(amendment.getAfterData())) {
                    try {
                        Map<String, Object> afterDataMap = objectMapper.readValue(amendment.getAfterData(),
                                new TypeReference<Map<String, Object>>() {});
                        pageVO.setAfterData(afterDataMap);
                    } catch (Exception e) {
                        log.warn("解析变更数据失败", e);
                    }
                }
            }
        }

        pageVO.setHasPendingAmendment(hasPendingAmendment);
        return pageVO;
    }

    @Override
    public Map<String, Object> getAmendmentPageDetail(Long amendmentId) {
        ContractAmendment amendment = this.getById(amendmentId);
        if (amendment == null) {
            throw BusinessException.notFound("变更申请不存在");
        }

        Map<String, Object> result = new HashMap<>();
        result.put("amendmentId", amendment.getId());
        result.put("amendmentNo", amendment.getAmendmentNo());
        result.put("amendmentType", amendment.getAmendmentType());
        result.put("reason", amendment.getReason());
        result.put("effectiveDate", amendment.getEffectiveDate());
        result.put("status", amendment.getStatus());
        result.put("changeSummary", amendment.getChangeSummary());
        result.put("changeFields", amendment.getChangeFields());
        result.put("contractId", amendment.getContractId());
        result.put("contractNo", amendment.getContractNo());

        // 解析beforeSnapshot
        if (StringUtils.hasText(amendment.getBeforeSnapshot())) {
            try {
                Map<String, Object> beforeSnapshot = objectMapper.readValue(amendment.getBeforeSnapshot(),
                        new TypeReference<Map<String, Object>>() {});
                result.put("beforeSnapshot", beforeSnapshot);
            } catch (Exception e) {
                log.warn("解析原合同快照失败", e);
            }
        }

        // 解析afterData
        if (StringUtils.hasText(amendment.getAfterData())) {
            try {
                Map<String, Object> afterData = objectMapper.readValue(amendment.getAfterData(),
                        new TypeReference<Map<String, Object>>() {});
                result.put("afterData", afterData);
            } catch (Exception e) {
                log.warn("解析变更数据失败", e);
            }
        }

        return result;
    }

    @Override
    public ContractAmendment saveAmendment(Map<String, Object> params) {
        log.info("Service 收到参数: {}", params);
        Object amendmentIdObj = params.get("amendmentId");
        log.info("amendmentIdObj 类型: {}, 值: {}", amendmentIdObj != null ? amendmentIdObj.getClass().getName() : "null", amendmentIdObj);

        // 兼容 String 和 Number 类型
        Long amendmentId;
        if (amendmentIdObj instanceof Long) {
            amendmentId = (Long) amendmentIdObj;
        } else if (amendmentIdObj instanceof Number) {
            amendmentId = ((Number) amendmentIdObj).longValue();
        } else if (amendmentIdObj instanceof String) {
            amendmentId = Long.parseLong((String) amendmentIdObj);
        } else {
            throw BusinessException.badRequest("无效的变更ID");
        }
        String amendmentType = (String) params.get("amendmentType");
        String reason = (String) params.get("reason");
        LocalDate effectiveDate = params.get("effectiveDate") != null
                ? LocalDate.parse(params.get("effectiveDate").toString())
                : null;
        Map<String, Object> afterData = (Map<String, Object>) params.get("afterData");
        String changeFields = (String) params.get("changeFields");
        String changeSummary = (String) params.get("changeSummary");

        if (amendmentId == null) {
            throw BusinessException.badRequest("变更ID不能为空");
        }

        ContractAmendment amendment = this.getById(amendmentId);
        if (amendment == null) {
            throw BusinessException.notFound("变更申请不存在");
        }
        if (!"DRAFT".equals(amendment.getStatus())) {
            throw BusinessException.badRequest("仅草稿状态可以修改");
        }

        // 校验生效日期
        if (effectiveDate == null) {
            throw BusinessException.badRequest("生效日期不能为空");
        }
        MerchantContract contract = merchantContractMapper.selectById(amendment.getContractId());
        if (contract == null) {
            throw BusinessException.notFound("合同不存在");
        }
        if (effectiveDate.isBefore(LocalDate.now())) {
            throw BusinessException.badRequest("生效日期不能早于今天");
        }
        if (effectiveDate.isAfter(contract.getContractEnd())) {
            throw BusinessException.badRequest("生效日期不能超出合同结束日期");
        }

        // 更新字段
        amendment.setAmendmentType(amendmentType);
        amendment.setReason(reason);
        amendment.setEffectiveDate(effectiveDate);

        // 保存afterData
        if (afterData != null && !afterData.isEmpty()) {
            try {
                amendment.setAfterData(objectMapper.writeValueAsString(afterData));
            } catch (Exception e) {
                throw new RuntimeException("序列化变更数据失败");
            }
        }

        amendment.setChangeFields(changeFields);
        amendment.setChangeSummary(changeSummary);

        this.updateById(amendment);
        log.info("变更申请已保存: {}, 合同={}", amendment.getAmendmentNo(), contract.getContractNo());
        return amendment;
    }

    @Override
    public Map<String, Object> getContractForAmendment(Long contractId) {
        MerchantContract contract = getAndValidateContract(contractId);

        Map<String, Object> result = new HashMap<>();
        result.put("id", contract.getId());
        result.put("contractNo", contract.getContractNo());
        result.put("contractStatus", contract.getContractStatus());
        result.put("contractStart", contract.getContractStart());
        result.put("contractEnd", contract.getContractEnd());

        // 商户信息
        result.put("merchantId", contract.getMerchantId());
        if (contract.getMerchantId() != null) {
            MerchantInfo merchant = merchantInfoMapper.selectById(contract.getMerchantId());
            if (merchant != null) {
                result.put("merchantName", merchant.getMerchantName());
            }
        }

        // 铺位信息
        result.put("assetId", contract.getAssetId());
        result.put("assetIdStr", contract.getAssetIdStr());
        result.put("assetName", contract.getAssetName());
        result.put("leaseArea", contract.getLeaseArea());

        // 签约信息
        result.put("signPersonId", contract.getSignPersonId());
        result.put("signPerson", contract.getSignPerson());
        result.put("signCompanyIdStr", contract.getSignCompanyIdStr());
        result.put("signCompany", contract.getSignCompany());

        // 租金条款
        result.put("rentCalculation", contract.getRentCalculation());
        result.put("standardRent", contract.getStandardRent());
        result.put("commissionRate", contract.getCommissionRate());
        result.put("guaranteedAmount", contract.getGuaranteedAmount());
        result.put("managementFee", contract.getManagementFee());
        result.put("promotionFund", contract.getPromotionFund());
        result.put("rentFreePeriod", contract.getRentFreePeriod());
        result.put("operationFreePeriod", contract.getOperationFreePeriod());
        result.put("annualIncreaseRate", contract.getAnnualIncreaseRate());
        result.put("increaseCycle", contract.getIncreaseCycle());
        result.put("depositAmount", contract.getDepositAmount());
        result.put("depositMonths", contract.getDepositMonths());
        result.put("paymentMethod", contract.getPaymentMethod());

        // 合同条款
        result.put("specialTerms", contract.getSpecialTerms());
        result.put("remark", contract.getRemark());

        // 分段数据
        List<ContractPeriod> periods = periodService.getPeriodsByContractId(contractId);
        List<Map<String, Object>> periodMaps = new ArrayList<>();
        for (ContractPeriod period : periods) {
            Map<String, Object> periodMap = new HashMap<>();
            periodMap.put("id", period.getId());
            periodMap.put("periodName", period.getPeriodName());
            periodMap.put("startDate", period.getStartDate());
            periodMap.put("endDate", period.getEndDate());
            periodMap.put("months", period.getPeriodIndex());
            periodMap.put("standardRent", period.getRentStandard());
            periodMap.put("commissionRate", period.getCommissionRate());
            periodMap.put("guaranteedAmount", period.getGuaranteedAmount());
            periodMap.put("paymentCycle", period.getPaymentCycle());
            periodMap.put("increaseType", period.getIncreaseType());
            periodMap.put("increaseMethod", period.getIncreaseMethod());
            periodMap.put("increaseValue", period.getIncreaseValue());
            periodMap.put("sortOrder", period.getPeriodIndex());
            periodMaps.add(periodMap);
        }
        result.put("periods", periodMaps);

        // 锁定的分段ID
        List<Long> lockedPeriodIds = paymentPlanService.getLockedPeriodIds(contractId);
        result.put("lockedPeriodIds", lockedPeriodIds);

        return result;
    }

    @Override
    public boolean withdrawAmendment(Long amendmentId) {
        ContractAmendment amendment = this.getById(amendmentId);
        if (amendment == null) {
            throw BusinessException.notFound("变更申请不存在");
        }
        if (!"PENDING".equals(amendment.getStatus())) {
            throw BusinessException.badRequest("仅待审批状态可以撤回");
        }

        amendment.setStatus("DRAFT");
        return this.updateById(amendment);
    }
}
