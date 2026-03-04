package com.mallmanagesystem.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mallmanagesystem.common.BusinessException;
import com.mallmanagesystem.entity.ContractAmendment;
import com.mallmanagesystem.entity.MerchantContract;
import com.mallmanagesystem.mapper.ContractAmendmentMapper;
import com.mallmanagesystem.mapper.MerchantContractMapper;
import com.mallmanagesystem.service.IContractAmendmentService;
import com.mallmanagesystem.service.IContractHistoryService;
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
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Slf4j
@Service
@RequiredArgsConstructor
public class ContractAmendmentServiceImpl extends ServiceImpl<ContractAmendmentMapper, ContractAmendment>
        implements IContractAmendmentService {

    private final ContractAmendmentMapper contractAmendmentMapper;
    private final MerchantContractMapper merchantContractMapper;
    private final IContractHistoryService contractHistoryService;
    private final ObjectMapper objectMapper;

    /** 变更可修改字段白名单 */
    private static final Set<String> ALLOWED_FIELDS = new HashSet<>(Arrays.asList(
            "standardRent", "commissionRate", "guaranteedAmount",
            "managementFee", "promotionFund", "contractEnd",
            "annualIncreaseRate", "increaseCycle", "paymentMethod", "specialTerms"
    ));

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

        // 4. 保存当前合同快照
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

        // 校验after_data中的字段是否在白名单内
        if (StringUtils.hasText(amendment.getAfterData())) {
            validateAfterData(amendment.getAfterData());
            // 自动生成变更摘要和变更字段列表
            generateChangeSummary(amendment, existing.getBeforeSnapshot());
        }

        // 只更新可编辑字段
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
        int currentVersion = contract.getVersion() != null ? contract.getVersion() : 1;

        // 1. 保存历史快照
        contractHistoryService.saveSnapshot(contract.getId(), currentVersion, "AMENDMENT",
                amendmentId, amendment.getChangeSummary(), operator);

        // 2. 应用变更数据到合同主表
        if (StringUtils.hasText(amendment.getAfterData())) {
            applyAfterDataToContract(contract, amendment.getAfterData());
        }

        // 3. 版本号+1
        contract.setVersion(currentVersion + 1);
        merchantContractMapper.updateById(contract);

        // 4. 更新变更申请状态
        amendment.setStatus("APPROVED");
        amendment.setAppliedTime(LocalDateTime.now());
        amendment.setAppliedBy(operator);
        this.updateById(amendment);

        log.info("合同变更已应用: 变更={}, 合同={}, 新版本=v{}", amendment.getAmendmentNo(),
                contract.getContractNo(), currentVersion + 1);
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

    private void validateAfterData(String afterData) {
        try {
            Map<String, Object> data = objectMapper.readValue(afterData,
                    new TypeReference<Map<String, Object>>() {});
            for (String key : data.keySet()) {
                if (!ALLOWED_FIELDS.contains(key)) {
                    throw BusinessException.badRequest("不允许变更的字段: " + key);
                }
            }
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            throw BusinessException.badRequest("变更数据格式错误");
        }
    }

    private void generateChangeSummary(ContractAmendment amendment, String beforeSnapshot) {
        try {
            Map<String, Object> afterData = objectMapper.readValue(amendment.getAfterData(),
                    new TypeReference<Map<String, Object>>() {});

            List<String> changedFields = new ArrayList<>(afterData.keySet());
            amendment.setChangeFields(String.join(",", changedFields));

            // 生成摘要
            List<String> summaries = new ArrayList<>();
            Map<String, String> fieldLabels = new HashMap<>();
            fieldLabels.put("standardRent", "标准租金");
            fieldLabels.put("commissionRate", "扣率");
            fieldLabels.put("guaranteedAmount", "保底金额");
            fieldLabels.put("managementFee", "物业管理费");
            fieldLabels.put("promotionFund", "推广基金");
            fieldLabels.put("contractEnd", "合同到期日");
            fieldLabels.put("annualIncreaseRate", "年递增率");
            fieldLabels.put("increaseCycle", "递增周期");
            fieldLabels.put("paymentMethod", "付款方式");
            fieldLabels.put("specialTerms", "特殊条款");

            for (String field : changedFields) {
                String label = fieldLabels.get(field);
                if (label == null) {
                    label = field;
                }
                summaries.add(label + "变更");
            }
            amendment.setChangeSummary(String.join("；", summaries));
        } catch (Exception e) {
            log.warn("生成变更摘要失败", e);
        }
    }

    private void applyAfterDataToContract(MerchantContract contract, String afterData) {
        try {
            Map<String, Object> data = objectMapper.readValue(afterData,
                    new TypeReference<Map<String, Object>>() {});

            for (Map.Entry<String, Object> entry : data.entrySet()) {
                String key = entry.getKey();
                Object value = entry.getValue();

                switch (key) {
                    case "standardRent":
                        contract.setStandardRent(toBigDecimal(value));
                        break;
                    case "commissionRate":
                        contract.setCommissionRate(toBigDecimal(value));
                        break;
                    case "guaranteedAmount":
                        contract.setGuaranteedAmount(toBigDecimal(value));
                        break;
                    case "managementFee":
                        contract.setManagementFee(toBigDecimal(value));
                        break;
                    case "promotionFund":
                        contract.setPromotionFund(toBigDecimal(value));
                        break;
                    case "contractEnd":
                        if (value != null) {
                            contract.setContractEnd(LocalDate.parse(value.toString()));
                        }
                        break;
                    case "annualIncreaseRate":
                        contract.setAnnualIncreaseRate(toBigDecimal(value));
                        break;
                    case "increaseCycle":
                        if (value != null) {
                            contract.setIncreaseCycle(Integer.valueOf(value.toString()));
                        }
                        break;
                    case "paymentMethod":
                        contract.setPaymentMethod(value != null ? value.toString() : null);
                        break;
                    case "specialTerms":
                        contract.setSpecialTerms(value != null ? value.toString() : null);
                        break;
                    default:
                        break;
                }
            }
        } catch (Exception e) {
            log.error("应用变更数据失败", e);
            throw new RuntimeException("应用变更数据失败");
        }
    }

    private BigDecimal toBigDecimal(Object value) {
        if (value == null) {
            return null;
        }
        return new BigDecimal(value.toString());
    }
}
