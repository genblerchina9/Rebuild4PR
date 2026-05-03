package com.mallmanagesystem.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.mallmanagesystem.annotation.DataPermission;
import com.mallmanagesystem.annotation.DataPermission.DataScope;
import com.mallmanagesystem.common.BusinessException;
import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.entity.ContractAmendment;
import com.mallmanagesystem.entity.ContractHistory;
import com.mallmanagesystem.entity.MerchantContract;
import com.mallmanagesystem.entity.MerchantIntention;
import com.mallmanagesystem.mapper.ContractAmendmentMapper;
import com.mallmanagesystem.mapper.ContractHistoryMapper;
import com.mallmanagesystem.mapper.MerchantContractMapper;
import com.mallmanagesystem.mapper.MerchantIntentionMapper;
import com.mallmanagesystem.mapper.BaseBusinessTypeMapper;
import com.mallmanagesystem.mapper.SysDeptMapper;
import com.mallmanagesystem.mapper.AssetShopMapper;
import com.mallmanagesystem.mapper.AssetOfficeSpaceMapper;
import com.mallmanagesystem.mapper.AssetAdvertisingMapper;
import com.mallmanagesystem.mapper.AssetWarehouseMapper;
import com.mallmanagesystem.mapper.AssetParkingMapper;
import com.mallmanagesystem.mapper.AssetSharedSpaceMapper;
import com.mallmanagesystem.entity.AssetShop;
import com.mallmanagesystem.entity.AssetOfficeSpace;
import com.mallmanagesystem.entity.AssetAdvertising;
import com.mallmanagesystem.entity.AssetWarehouse;
import com.mallmanagesystem.entity.AssetParking;
import com.mallmanagesystem.entity.AssetSharedSpace;
import com.mallmanagesystem.entity.BaseBusinessType;
import com.mallmanagesystem.entity.ContractFeeItem;
import com.mallmanagesystem.entity.ContractPeriod;
import com.mallmanagesystem.service.IContractPeriodService;
import com.mallmanagesystem.service.ICodeRuleService;
import com.mallmanagesystem.service.IMerchantContractService;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mallmanagesystem.util.DataScopeHelper;
import com.mallmanagesystem.util.DataScopeHelper.DataScopeContext;
import com.mallmanagesystem.util.SecurityUtils;
import com.mallmanagesystem.vo.AssetOptionVO;
import com.mallmanagesystem.vo.ContractChainVO;
import com.mallmanagesystem.vo.ContractCompareVO;
import com.mallmanagesystem.vo.ContractDetailVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * 招商合同服务实现
 *
 * @author system
 * @since 2026-02-09
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MerchantContractServiceImpl extends ServiceImpl<MerchantContractMapper, MerchantContract>
        implements IMerchantContractService {

    private final MerchantContractMapper merchantContractMapper;
    private final MerchantIntentionMapper merchantIntentionMapper;
    private final ContractAmendmentMapper contractAmendmentMapper;
    private final BaseBusinessTypeMapper baseBusinessTypeMapper;
    private final SysDeptMapper sysDeptMapper;
    private final ContractHistoryMapper contractHistoryMapper;
    private final ObjectMapper objectMapper;
    private final DataScopeHelper dataScopeHelper;
    private final ICodeRuleService codeRuleService;
    private final AssetShopMapper assetShopMapper;
    private final AssetOfficeSpaceMapper assetOfficeSpaceMapper;
    private final AssetAdvertisingMapper assetAdvertisingMapper;
    private final AssetWarehouseMapper assetWarehouseMapper;
    private final AssetParkingMapper assetParkingMapper;
    private final AssetSharedSpaceMapper assetSharedSpaceMapper;

    @Autowired @Lazy
    private IContractPeriodService contractPeriodService;

    @Override
    // 数据权限：通过buildDataScopeSql()手动注入SQL片段到XML查询
    public PageResult<ContractDetailVO> getContractPage(Integer page, Integer size, String keyword,
                                                         String contractStatus, Long merchantId, Long assetId,
                                                         String contractType, String assetType) {
        try {
            String dataScopeSql = buildDataScopeSql("c.org_id", "c.dept_id", "c.create_by");
            long offset = (long) (page - 1) * size;
            List<ContractDetailVO> records = merchantContractMapper.selectContractPage(
                    keyword, contractStatus, merchantId, assetId, contractType, assetType, offset, size, dataScopeSql);
            long total = merchantContractMapper.selectContractCount(keyword, contractStatus, merchantId, assetId, contractType, assetType, dataScopeSql);
            return PageResult.of(records, total, size, page);
        } catch (Exception e) {
            log.error("查询合同分页列表失败", e);
            throw BusinessException.systemError("查询合同列表失败");
        }
    }

    @Override
    public ContractDetailVO getContractDetail(Long id) {
        ContractDetailVO detail = merchantContractMapper.selectContractDetail(id);
        if (detail == null) {
            throw BusinessException.notFound("合同不存在");
        }
        return detail;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean createContract(MerchantContract contract) {
        try {
            if (contract.getMerchantId() == null) {
                throw BusinessException.badRequest("商户不能为空");
            }
            if (contract.getAssetId() == null) {
                throw BusinessException.badRequest("铺位不能为空");
            }

            // 生成合同编号
            if (!StringUtils.hasText(contract.getContractNo())) {
                contract.setContractNo(generateContractNo(contract.getAssetType()));
            }

            // 防止编号冲突
            if (merchantContractMapper.checkContractNoExists(contract.getContractNo(), null) > 0) {
                contract.setContractNo(generateContractNo(contract.getAssetType()));
            }

            // 设置默认值
            if (contract.getStatus() == null) {
                contract.setStatus(1);
            }
            if (!StringUtils.hasText(contract.getContractStatus())) {
                contract.setContractStatus("DRAFT");
            }

            // 自动填充派生字段（业态名称、分类名称、销售部门名称）
            fillDerivedFields(contract);

            return this.save(contract);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("创建合同失败", e);
            throw BusinessException.systemError("创建合同失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean updateContract(MerchantContract contract) {
        try {
            if (contract == null || contract.getId() == null) {
                throw BusinessException.badRequest("合同ID不能为空");
            }

            MerchantContract existing = this.getById(contract.getId());
            if (existing == null) {
                throw BusinessException.notFound("合同不存在");
            }

            // 仅草稿可修改
            if (!"DRAFT".equals(existing.getContractStatus())) {
                throw BusinessException.badRequest("仅草稿状态的合同可以修改");
            }

            // 保留审计字段
            contract.setCreateBy(existing.getCreateBy());
            contract.setCreateTime(existing.getCreateTime());
            contract.setContractNo(existing.getContractNo());

            // 自动填充派生字段
            fillDerivedFields(contract);

            return this.updateById(contract);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("更新合同失败", e);
            throw BusinessException.systemError("更新合同失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deleteContract(Long id) {
        try {
            MerchantContract contract = this.getById(id);
            if (contract == null) {
                throw BusinessException.notFound("合同不存在");
            }
            // 仅草稿可删除
            if (!"DRAFT".equals(contract.getContractStatus())) {
                throw BusinessException.badRequest("仅草稿状态的合同可以删除");
            }

            // 清除关联意向的 contractId 引用
            if (contract.getIntentionId() != null) {
                try {
                    MerchantIntention intention = merchantIntentionMapper.selectById(contract.getIntentionId());
                    if (intention != null && contract.getId().equals(intention.getContractId())) {
                        intention.setContractId(null);
                        merchantIntentionMapper.updateById(intention);
                    }
                } catch (Exception e) {
                    log.warn("清除意向合同关联失败, intentionId={}", contract.getIntentionId(), e);
                }
            }

            // 物理删除草稿合同
            return merchantContractMapper.physicalDeleteById(id) > 0;
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("删除合同失败, id={}", id, e);
            throw BusinessException.systemError("删除合同失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean updateContractStatus(Long id, String contractStatus) {
        try {
            MerchantContract contract = this.getById(id);
            if (contract == null) {
                throw BusinessException.notFound("合同不存在");
            }

            // 校验状态流转
            validateStatusTransition(contract.getContractStatus(), contractStatus);

            contract.setContractStatus(contractStatus);
            return this.updateById(contract);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("更新合同状态失败, id={}, status={}", id, contractStatus, e);
            throw BusinessException.systemError("更新合同状态失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ContractDetailVO createFromIntention(Long intentionId) {
        try {
            // 1. 查询意向详情
            MerchantIntention intention = merchantIntentionMapper.selectById(intentionId);
            if (intention == null) {
                throw BusinessException.notFound("意向不存在");
            }
            if (!"ACTIVE".equals(intention.getIntentionStatus())) {
                throw BusinessException.badRequest("仅有效意向可以结转为合同");
            }

            // 1.5 检查是否已有关联的草稿合同，有则直接返回
            if (intention.getContractId() != null) {
                MerchantContract existingContract = this.getById(intention.getContractId());
                if (existingContract != null && "DRAFT".equals(existingContract.getContractStatus())) {
                    log.info("意向 {} 已有草稿合同 {}，直接返回", intentionId, existingContract.getContractNo());
                    return merchantContractMapper.selectContractDetail(existingContract.getId());
                }
            }

            // 2. 字段映射：意向 → 合同
            MerchantContract contract = new MerchantContract();
            contract.setAssetType(intention.getAssetType() != null ? intention.getAssetType() : "SHOP");
            contract.setContractNo(generateContractNo(contract.getAssetType()));
            contract.setMerchantId(intention.getMerchantId());
            contract.setAssetId(intention.getAssetId());
            contract.setBrandId(intention.getBrandId() != null && !intention.getBrandId().isEmpty()
                ? Long.parseLong(intention.getBrandId().split(",")[0].trim()) : null);
            contract.setSignCompany(intention.getSignCompany());

            // 租金条款
            contract.setStandardRent(intention.getProposedRent());
            contract.setContractStart(intention.getProposedStartDate());
            contract.setContractEnd(intention.getProposedEndDate());
            contract.setRentFreePeriod(intention.getRentFreePeriod());
            contract.setDepositAmount(intention.getDepositAmount());
            contract.setPaymentMethod(intention.getPaymentMethod());
            contract.setRentCalculation(intention.getRentCalculation());
            contract.setCommissionRate(intention.getCommissionRate());
            contract.setGuaranteedAmount(intention.getGuaranteedAmount());
            contract.setManagementFee(intention.getManagementFee());
            contract.setAnnualIncreaseRate(intention.getAnnualIncreaseRate());

            // 特殊条款
            contract.setSpecialTerms(intention.getSpecialRequirements());

            // 关联
            contract.setIntentionId(intentionId);

            // 租赁面积从铺位获取
            contract.setLeaseArea(intention.getProposedArea());

            // 默认值
            contract.setContractStatus("DRAFT");
            contract.setStatus(1);

            // 3. 保存合同
            this.save(contract);

            // 4. 记录意向与合同的关联（不改变意向状态，待合同审批通过后再标记为CONVERTED）
            intention.setContractId(contract.getId());
            merchantIntentionMapper.updateById(intention);

            log.info("意向 {} 已成功结转为合同 {}", intentionId, contract.getContractNo());

            // 5. 返回合同详情
            return merchantContractMapper.selectContractDetail(contract.getId());

        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("从意向结转创建合同失败, intentionId={}", intentionId, e);
            throw BusinessException.systemError("从意向创建合同失败");
        }
    }

    @Override
    public ContractDetailVO getActiveContractByAssetId(Long assetId) {
        return merchantContractMapper.selectActiveContractByAssetId(assetId);
    }

    @Override
    // 数据权限：通过buildDataScopeSql()手动注入SQL片段到XML查询
    public List<ContractDetailVO> getActiveContracts() {
        String dataScopeSql = buildDataScopeSql("c.org_id", "c.dept_id", "c.create_by");
        return merchantContractMapper.selectActiveContracts(dataScopeSql);
    }

    @Override
    // 数据权限：通过buildDataScopeSql()手动注入SQL片段到XML查询
    public List<ContractDetailVO> getActiveContracts(String keyword) {
        String dataScopeSql = buildDataScopeSql("c.org_id", "c.dept_id", "c.create_by");
        return merchantContractMapper.selectActiveContractsByKeyword(keyword, dataScopeSql);
    }

    @Override
    // 数据权限：通过applyDataScopeToWrapper()手动注入到内部创建的QueryWrapper
    public List<MerchantContract> getActiveContractsByMerchantId(Long merchantId) {
        if (merchantId == null) {
            return Collections.emptyList();
        }
        QueryWrapper<MerchantContract> w = new QueryWrapper<>();
        w.eq("merchant_id", merchantId)
         .eq("deleted", 0)
         .eq("contract_status", "ACTIVE");

        applyDataScopeToWrapper(w, "org_id", "dept_id", "create_by");

        return this.list(w);
    }

    // ==================== 数据权限辅助方法（薄壳，转 DataScopeHelper） ====================
    // 历史上这里有 100+ 行复制粘贴的辅助方法；2026-04-26 提取到 DataScopeHelper 统一维护。

    /**
     * 构建数据权限 SQL 片段（XML Mapper 用 ${dataScopeSql} 接收）。
     * 默认字段名走 org_id/dept_id/create_by；如需带表别名（如 "c.org_id"），传具体字段名。
     */
    private String buildDataScopeSql(String orgField, String deptField, String userField) {
        return dataScopeHelper.buildSqlSnippet(orgField, deptField, userField);
    }

    /**
     * 向 QueryWrapper 手动注入数据权限条件（Service 内部构建 wrapper 的场景）。
     */
    private void applyDataScopeToWrapper(QueryWrapper<?> wrapper, String orgField, String deptField, String userField) {
        dataScopeHelper.applyTo(wrapper, orgField, deptField, userField);
    }

    private static final Map<String, String> CONTRACT_RULE_MAP = new HashMap<String, String>();
    static {
        CONTRACT_RULE_MAP.put("SHOP", "CONTRACT_SHOP");
        CONTRACT_RULE_MAP.put("OFFICE_SPACE", "CONTRACT_OFFICE_SPACE");
        CONTRACT_RULE_MAP.put("ADVERTISING", "CONTRACT_ADVERTISING");
        CONTRACT_RULE_MAP.put("WAREHOUSE", "CONTRACT_WAREHOUSE");
        CONTRACT_RULE_MAP.put("PARKING", "CONTRACT_PARKING");
        CONTRACT_RULE_MAP.put("SHARED_SPACE", "CONTRACT_SHARED_SPACE");
    }

    /**
     * 根据资产类型生成合同编号，格式如 HT-SH-20260424-001
     */
    private String generateContractNo(String assetType) {
        String ruleCode = CONTRACT_RULE_MAP.get(assetType);
        if (ruleCode == null) {
            ruleCode = "CONTRACT_SHOP";
        }
        try {
            return codeRuleService.generateNextCode(ruleCode);
        } catch (Exception e) {
            log.warn("编码规则生成失败，降级为旧规则, assetType={}", assetType, e);
            return generateContractNoFallback();
        }
    }

    /**
     * 旧版合同编号生成（降级方案）
     */
    private String generateContractNoFallback() {
        String dateStr = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        String prefix = "HT-" + dateStr + "-";
        String maxContractNo = merchantContractMapper.selectMaxContractNo(prefix);
        int seq = 1;
        if (maxContractNo != null) {
            try {
                String seqStr = maxContractNo.substring(prefix.length());
                seq = Integer.parseInt(seqStr) + 1;
            } catch (Exception ignored) {
            }
        }
        return prefix + String.format("%04d", seq);
    }

    /**
     * 续签时复制原合同分段配置，日期平移到新合同范围
     */
    private void copyPeriodsForRenewal(MerchantContract original, MerchantContract renewal) {
        List<ContractPeriod> sourcePeriods = contractPeriodService
                .getPeriodsByContractId(original.getId());
        if (sourcePeriods == null || sourcePeriods.isEmpty()) {
            return;
        }

        // 计算日期偏移量
        java.time.Period dateOffset = java.time.Period.between(
                original.getContractStart(), renewal.getContractStart());

        for (ContractPeriod period : sourcePeriods) {
            period.setStartDate(period.getStartDate().plus(dateOffset));
            period.setEndDate(period.getEndDate().plus(dateOffset));

            // 清空免租期（续签一般不需要原合同的免租配置）
            period.setFreePeriods(null);

            // 清空基数分段ID引用（新分段会有新ID）
            period.setBasePeriodId(null);
        }

        // 确保最后一个分段的结束日期不超出新合同范围
        ContractPeriod lastPeriod = sourcePeriods.get(sourcePeriods.size() - 1);
        if (renewal.getContractEnd() != null
                && lastPeriod.getEndDate().isAfter(renewal.getContractEnd())) {
            lastPeriod.setEndDate(renewal.getContractEnd());
        }

        // 批量保存（batchSavePeriods 内部会自动清空ID、设置contractId、级联保存关联数据）
        contractPeriodService.batchSavePeriods(renewal.getId(), sourcePeriods);

        log.info("续签合同分段已复制: contractId={}, 分段数={}", renewal.getId(), sourcePeriods.size());
    }

    /**
     * 校验状态流转是否合法
     * DRAFT → PENDING → ACTIVE → EXPIRED/TERMINATED
     */
    private void validateStatusTransition(String currentStatus, String targetStatus) {
        List<String> validTransitions;
        switch (currentStatus) {
            case "DRAFT":
                validTransitions = Arrays.asList("PENDING", "ACTIVE", "PENDING_EFFECTIVE");
                break;
            case "PENDING":
                validTransitions = Arrays.asList("ACTIVE", "DRAFT", "PENDING_EFFECTIVE");
                break;
            case "PENDING_EFFECTIVE":
                validTransitions = Arrays.asList("ACTIVE");
                break;
            case "ACTIVE":
                validTransitions = Arrays.asList("EXPIRED", "TERMINATED", "ARCHIVED", "TERMINATING");
                break;
            case "TERMINATING":
                validTransitions = Arrays.asList("TERMINATED", "ACTIVE");
                break;
            default:
                throw BusinessException.badRequest("当前状态不允许变更: " + currentStatus);
        }

        if (!validTransitions.contains(targetStatus)) {
            throw BusinessException.badRequest(
                    String.format("状态不允许从 %s 变更为 %s", currentStatus, targetStatus));
        }
    }

    // ==================== 续签相关 ====================

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ContractDetailVO renewContract(Long contractId) {
        // 1. 校验原合同
        MerchantContract original = this.getById(contractId);
        if (original == null) {
            throw BusinessException.notFound("合同不存在");
        }
        if (!"ACTIVE".equals(original.getContractStatus()) && !"EXPIRED".equals(original.getContractStatus())) {
            throw BusinessException.badRequest("仅生效中或已到期的合同可以续签");
        }

        // 2. 检查是否有进行中的变更或续签草稿
        if (contractAmendmentMapper.countActiveAmendments(contractId) > 0) {
            throw BusinessException.badRequest("该合同有进行中的变更申请，请先处理完变更再续签");
        }
        // 检查是否已有续签草稿
        Long rootId = original.getRootContractId() != null ? original.getRootContractId() : original.getId();
        LambdaQueryWrapper<MerchantContract> draftCheck = new LambdaQueryWrapper<>();
        draftCheck.eq(MerchantContract::getParentContractId, contractId)
                  .eq(MerchantContract::getContractType, "RENEWAL")
                  .in(MerchantContract::getContractStatus, Arrays.asList("DRAFT", "PENDING", "PENDING_EFFECTIVE"))
                  .eq(MerchantContract::getDeleted, 0);
        MerchantContract existingDraft = this.getOne(draftCheck, false);
        if (existingDraft != null) {
            // 已有审批中或待生效的续签合同，不允许重复续签
            if (!"DRAFT".equals(existingDraft.getContractStatus())) {
                throw BusinessException.badRequest("该合同已有审批中或待生效的续签合同");
            }
            // 已有续签草稿 → 检查是否缺少分段，补充复制后直接返回
            List<ContractPeriod> existingPeriods = contractPeriodService
                    .getPeriodsByContractId(existingDraft.getId());
            if (existingPeriods == null || existingPeriods.isEmpty()) {
                copyPeriodsForRenewal(original, existingDraft);
            }
            return merchantContractMapper.selectContractDetail(existingDraft.getId());
        }

        // 3. 复制合同数据
        MerchantContract renewal = new MerchantContract();
        BeanUtils.copyProperties(original, renewal,
                "id", "contractNo", "contractStatus", "approvalStatus", "approvalInstanceId",
                "createBy", "createTime", "updateBy", "updateTime", "deleted");

        // 4. 设置续签特有字段
        renewal.setContractType("RENEWAL");
        renewal.setParentContractId(contractId);
        renewal.setRootContractId(rootId);
        renewal.setVersion(1);
        renewal.setContractStatus("DRAFT");
        renewal.setApprovalStatus(null);
        renewal.setApprovalInstanceId(null);
        renewal.setStatus(1);

        // 5. 生成续签编号: XQ-原编号-序号
        int renewalSeq = merchantContractMapper.countRenewals(rootId) + 1;
        String originalNo = original.getContractNo();
        // 如果原编号是续签编号(XQ-xxx-nn)，取原始编号部分
        if (originalNo.startsWith("XQ-")) {
            int lastDash = originalNo.lastIndexOf('-');
            originalNo = originalNo.substring(3, lastDash);
        }
        renewal.setContractNo("XQ-" + originalNo + "-" + String.format("%02d", renewalSeq));

        // 6. 默认续签日期: 原合同结束日+1天
        if (original.getContractEnd() != null) {
            renewal.setContractStart(original.getContractEnd().plusDays(1));
            // 默认续签同等时长
            if (original.getContractStart() != null) {
                long originalDays = java.time.temporal.ChronoUnit.DAYS.between(
                        original.getContractStart(), original.getContractEnd());
                renewal.setContractEnd(renewal.getContractStart().plusDays(originalDays));
            }
        }

        // 7. 清空装修期和开业日期（续签不需要）
        renewal.setRenovationStart(null);
        renewal.setRenovationEnd(null);
        renewal.setOpeningDate(null);

        // 8. 保存
        this.save(renewal);

        // 8.5 复制原合同分段配置（按新日期平移）
        copyPeriodsForRenewal(original, renewal);

        log.info("续签合同草稿已创建: {} → {}, 原合同ID={}", original.getContractNo(),
                renewal.getContractNo(), contractId);

        return merchantContractMapper.selectContractDetail(renewal.getId());
    }

    @Override
    public ContractCompareVO getRenewalCompare(Long newContractId) {
        ContractDetailVO newContract = merchantContractMapper.selectContractDetail(newContractId);
        if (newContract == null) {
            throw BusinessException.notFound("合同不存在");
        }
        if (newContract.getParentContractId() == null) {
            throw BusinessException.badRequest("该合同不是续签合同");
        }

        ContractDetailVO originalContract = merchantContractMapper.selectContractDetail(newContract.getParentContractId());
        if (originalContract == null) {
            throw BusinessException.notFound("原合同不存在");
        }

        ContractCompareVO compareVO = new ContractCompareVO();
        compareVO.setOriginal(buildSummary(originalContract));
        compareVO.setCurrent(buildSummary(newContract));

        // 计算结构化 diff
        buildContractDiff(compareVO, originalContract, newContract);
        return compareVO;
    }

    @Override
    public ContractChainVO getContractChain(Long contractId) {
        MerchantContract contract = this.getById(contractId);
        if (contract == null) {
            throw BusinessException.notFound("合同不存在");
        }

        Long rootId = contract.getRootContractId() != null ? contract.getRootContractId() : contract.getId();

        ContractChainVO chainVO = new ContractChainVO();

        // 查询合同链路
        List<MerchantContract> chainContracts = merchantContractMapper.selectContractChain(rootId);
        List<ContractChainVO.ChainNode> chainNodes = new ArrayList<>();
        for (MerchantContract c : chainContracts) {
            ContractChainVO.ChainNode node = new ContractChainVO.ChainNode();
            node.setId(c.getId());
            node.setContractNo(c.getContractNo());
            node.setContractType(c.getContractType());
            node.setContractStatus(c.getContractStatus());
            node.setVersion(c.getVersion());
            node.setContractStart(c.getContractStart());
            node.setContractEnd(c.getContractEnd());
            node.setCreateTime(c.getCreateTime());
            node.setCurrent(c.getId().equals(contractId));
            chainNodes.add(node);
        }
        chainVO.setChain(chainNodes);

        // 查询当前合同的历史版本
        List<ContractHistory> histories = contractHistoryMapper.selectByContractId(contractId);
        List<ContractChainVO.HistoryNode> historyNodes = new ArrayList<>();
        for (ContractHistory h : histories) {
            ContractChainVO.HistoryNode hNode = new ContractChainVO.HistoryNode();
            hNode.setId(h.getId());
            hNode.setContractId(h.getContractId());
            hNode.setVersion(h.getVersion());
            hNode.setActionType(h.getActionType());
            hNode.setActionRefId(h.getActionRefId());
            hNode.setChangeSummary(h.getChangeSummary());
            hNode.setOperator(h.getOperator());
            hNode.setCreateTime(h.getCreateTime());
            historyNodes.add(hNode);
        }
        chainVO.setHistories(historyNodes);

        return chainVO;
    }

    // ==================== 结构化 Diff ====================

    /** 租金计算方式枚举映射 */
    private static final Map<String, String> RENT_CALC_LABELS = new HashMap<String, String>();
    /** 分解方式枚举映射 */
    private static final Map<String, String> SPLIT_TYPE_LABELS = new HashMap<String, String>();

    static {
        RENT_CALC_LABELS.put("FIXED", "固定租金");
        RENT_CALC_LABELS.put("COMMISSION", "扣率租金");
        RENT_CALC_LABELS.put("GUARANTEED", "保底扣率");

        SPLIT_TYPE_LABELS.put("NATURAL_YEAR", "自然年");
        SPLIT_TYPE_LABELS.put("CONTRACT_YEAR", "合同年");
    }

    /**
     * 计算两合同的结构化差异并填充到 compareVO。
     * 费用对比逻辑：跨所有分段聚合计算合同期总额，再对比差异。
     * 这样无论修改哪个分段、新增或删除分段，都能通过总额差异体现。
     * 主表字段作为补充：分段未覆盖的字段回退到主表对比。
     */
    private void buildContractDiff(ContractCompareVO compareVO,
                                   ContractDetailVO original, ContractDetailVO current) {
        List<ContractCompareVO.FeeChangeItem> feeChanges = new ArrayList<>();
        List<ContractCompareVO.TermChangeItem> termChanges = new ArrayList<>();
        List<ContractCompareVO.OtherChangeItem> otherChanges = new ArrayList<>();

        BigDecimal area = current.getLeaseArea() != null ? current.getLeaseArea() : BigDecimal.ZERO;

        // ===== 加载所有分段 =====
        List<ContractPeriod> origPeriods = contractPeriodService.getPeriodsByContractId(original.getId());
        List<ContractPeriod> currPeriods = contractPeriodService.getPeriodsByContractId(current.getId());

        // ===== 费用对比：跨分段聚合 =====
        Set<String> coveredFields = new HashSet<String>();
        comparePeriodicFees(feeChanges, origPeriods, currPeriods, area, coveredFields);

        // ===== 主表费用字段（分段未覆盖的回退到主表） =====
        long months = 0;
        if (current.getContractStart() != null && current.getContractEnd() != null) {
            months = ChronoUnit.MONTHS.between(current.getContractStart(), current.getContractEnd());
        }
        BigDecimal monthsBd = BigDecimal.valueOf(months);
        BigDecimal areaMonths = area.multiply(monthsBd);

        if (!coveredFields.contains("standardRent")) {
            addFeeChangeIfDiff(feeChanges, "standardRent", "标准租金(元/㎡/月)",
                    original.getStandardRent(), current.getStandardRent(), areaMonths);
        }
        if (!coveredFields.contains("managementFee")) {
            addFeeChangeIfDiff(feeChanges, "managementFee", "物业管理费(元/㎡/月)",
                    original.getManagementFee(), current.getManagementFee(), areaMonths);
        }
        if (!coveredFields.contains("promotionFund")) {
            addFeeChangeIfDiff(feeChanges, "promotionFund", "推广基金(元/㎡/月)",
                    original.getPromotionFund(), current.getPromotionFund(), areaMonths);
        }
        if (!coveredFields.contains("guaranteedAmount")) {
            addFeeChangeIfDiff(feeChanges, "guaranteedAmount", "保底金额(元/月)",
                    original.getGuaranteedAmount(), current.getGuaranteedAmount(), monthsBd);
        }
        if (!coveredFields.contains("commissionRate")) {
            addFeeChangeIfDiff(feeChanges, "commissionRate", "扣率(%)",
                    original.getCommissionRate(), current.getCommissionRate(), null);
        }
        // 保证金: 直接值（仅主表）
        addFeeChangeIfDiff(feeChanges, "depositAmount", "保证金",
                original.getDepositAmount(), current.getDepositAmount(), BigDecimal.ONE);

        // ===== 合同期限（始终输出，续签日期必然不同） =====
        String oldPeriod = formatPeriod(original.getContractStart(), original.getContractEnd());
        String newPeriod = formatPeriod(current.getContractStart(), current.getContractEnd());
        if (!Objects.equals(oldPeriod, newPeriod)) {
            ContractCompareVO.TermChangeItem periodItem = new ContractCompareVO.TermChangeItem();
            periodItem.setField("contractPeriod");
            periodItem.setLabel("合同期限");
            periodItem.setOldValue(oldPeriod);
            periodItem.setNewValue(newPeriod);
            periodItem.setOldLabel(oldPeriod);
            periodItem.setNewLabel(newPeriod);
            termChanges.add(periodItem);
        }

        // ===== 条款字段 =====
        addTermChangeIfDiff(termChanges, "rentCalculation", "计租方式",
                original.getRentCalculation(), current.getRentCalculation(), RENT_CALC_LABELS);

        addTermChangeIfDiff(termChanges, "splitType", "分解方式",
                original.getSplitType(), current.getSplitType(), SPLIT_TYPE_LABELS);

        addTermChangeIfDiff(termChanges, "paymentMethod", "付款方式",
                original.getPaymentMethod(), current.getPaymentMethod(), null);

        addTermChangeNumIfDiff(termChanges, "annualIncreaseRate", "年递增率(%)",
                original.getAnnualIncreaseRate(), current.getAnnualIncreaseRate());

        addTermChangeIntIfDiff(termChanges, "increaseCycle", "递增周期(年)",
                original.getIncreaseCycle(), current.getIncreaseCycle());

        addTermChangeIntIfDiff(termChanges, "rentFreePeriod", "免租期(月)",
                original.getRentFreePeriod(), current.getRentFreePeriod());

        addTermChangeIntIfDiff(termChanges, "operationFreePeriod", "运营免租期(月)",
                original.getOperationFreePeriod(), current.getOperationFreePeriod());

        // ===== 其他字段 =====
        addOtherChangeIfDiff(otherChanges, "specialTerms", "特殊约定",
                original.getSpecialTerms(), current.getSpecialTerms());

        addOtherChangeIfDiff(otherChanges, "signCompany", "收费主体",
                original.getSignCompany(), current.getSignCompany());

        addOtherChangeIfDiff(otherChanges, "remark", "备注",
                original.getRemark(), current.getRemark());

        addOtherChangeIfDiff(otherChanges, "paymentCollectionType", "收款方式",
                original.getPaymentCollectionType(), current.getPaymentCollectionType());

        compareVO.setFeeChanges(feeChanges);
        compareVO.setTermChanges(termChanges);
        compareVO.setOtherChanges(otherChanges);
    }

    /**
     * 跨所有分段聚合对比：租金、保底、扣率、费用项。
     * 对每类费用，遍历所有分段计算合同期总额，再比较差异。
     * oldValue/newValue 取首个分段值作为"单价"展示。
     */
    private void comparePeriodicFees(List<ContractCompareVO.FeeChangeItem> feeChanges,
                                      List<ContractPeriod> origPeriods,
                                      List<ContractPeriod> currPeriods,
                                      BigDecimal area,
                                      Set<String> coveredFields) {
        // --- 租金聚合：rent_standard × area × 分段月数 ---
        BigDecimal origRentTotal = BigDecimal.ZERO;
        BigDecimal currRentTotal = BigDecimal.ZERO;
        BigDecimal origRentUnit = null;
        BigDecimal currRentUnit = null;

        for (ContractPeriod p : origPeriods) {
            long m = periodMonths(p);
            if (p.getRentStandard() != null && m > 0) {
                origRentTotal = origRentTotal.add(
                        p.getRentStandard().multiply(area).multiply(BigDecimal.valueOf(m)));
                if (origRentUnit == null) origRentUnit = p.getRentStandard();
            }
        }
        for (ContractPeriod p : currPeriods) {
            long m = periodMonths(p);
            if (p.getRentStandard() != null && m > 0) {
                currRentTotal = currRentTotal.add(
                        p.getRentStandard().multiply(area).multiply(BigDecimal.valueOf(m)));
                if (currRentUnit == null) currRentUnit = p.getRentStandard();
            }
        }

        if (!bdEquals(origRentUnit, currRentUnit) || origRentTotal.compareTo(currRentTotal) != 0) {
            ContractCompareVO.FeeChangeItem item = new ContractCompareVO.FeeChangeItem();
            item.setField("standardRent");
            item.setLabel("标准租金(元/㎡/月)");
            item.setOldValue(origRentUnit);
            item.setNewValue(currRentUnit);
            item.setOldTotal(origRentTotal.setScale(2, RoundingMode.HALF_UP));
            item.setNewTotal(currRentTotal.setScale(2, RoundingMode.HALF_UP));
            item.setImpact(currRentTotal.subtract(origRentTotal).setScale(2, RoundingMode.HALF_UP));
            feeChanges.add(item);
            coveredFields.add("standardRent");
        }

        // --- 保底金额聚合：guaranteed_amount × 分段月数 ---
        BigDecimal origGuarTotal = BigDecimal.ZERO;
        BigDecimal currGuarTotal = BigDecimal.ZERO;
        BigDecimal origGuarUnit = null;
        BigDecimal currGuarUnit = null;

        for (ContractPeriod p : origPeriods) {
            long m = periodMonths(p);
            if (p.getGuaranteedAmount() != null && m > 0) {
                origGuarTotal = origGuarTotal.add(
                        p.getGuaranteedAmount().multiply(BigDecimal.valueOf(m)));
                if (origGuarUnit == null) origGuarUnit = p.getGuaranteedAmount();
            }
        }
        for (ContractPeriod p : currPeriods) {
            long m = periodMonths(p);
            if (p.getGuaranteedAmount() != null && m > 0) {
                currGuarTotal = currGuarTotal.add(
                        p.getGuaranteedAmount().multiply(BigDecimal.valueOf(m)));
                if (currGuarUnit == null) currGuarUnit = p.getGuaranteedAmount();
            }
        }

        if (!bdEquals(origGuarUnit, currGuarUnit) || origGuarTotal.compareTo(currGuarTotal) != 0) {
            ContractCompareVO.FeeChangeItem item = new ContractCompareVO.FeeChangeItem();
            item.setField("guaranteedAmount");
            item.setLabel("保底金额(元/月)");
            item.setOldValue(origGuarUnit);
            item.setNewValue(currGuarUnit);
            item.setOldTotal(origGuarTotal.setScale(2, RoundingMode.HALF_UP));
            item.setNewTotal(currGuarTotal.setScale(2, RoundingMode.HALF_UP));
            item.setImpact(currGuarTotal.subtract(origGuarTotal).setScale(2, RoundingMode.HALF_UP));
            feeChanges.add(item);
            coveredFields.add("guaranteedAmount");
        }

        // --- 扣率：不可聚合，比较首个分段 ---
        BigDecimal origRate = null;
        BigDecimal currRate = null;
        if (!origPeriods.isEmpty()) origRate = origPeriods.get(0).getCommissionRate();
        if (!currPeriods.isEmpty()) currRate = currPeriods.get(0).getCommissionRate();
        if (!bdEquals(origRate, currRate)) {
            ContractCompareVO.FeeChangeItem item = new ContractCompareVO.FeeChangeItem();
            item.setField("commissionRate");
            item.setLabel("扣率(%)");
            item.setOldValue(origRate);
            item.setNewValue(currRate);
            feeChanges.add(item);
            coveredFields.add("commissionRate");
        }

        // --- 费用项聚合：按名称跨分段求和 ---
        aggregateAndCompareFeeItems(feeChanges, origPeriods, currPeriods, area);
    }

    /**
     * 跨所有分段聚合费用项（contract_fee_item）并对比
     */
    private void aggregateAndCompareFeeItems(List<ContractCompareVO.FeeChangeItem> feeChanges,
                                              List<ContractPeriod> origPeriods,
                                              List<ContractPeriod> currPeriods,
                                              BigDecimal area) {
        Map<String, BigDecimal> origTotals = new LinkedHashMap<String, BigDecimal>();
        Map<String, BigDecimal> currTotals = new LinkedHashMap<String, BigDecimal>();
        Map<String, BigDecimal> origUnits = new LinkedHashMap<String, BigDecimal>();
        Map<String, BigDecimal> currUnits = new LinkedHashMap<String, BigDecimal>();
        Map<String, String> calcTypes = new LinkedHashMap<String, String>();

        for (ContractPeriod p : origPeriods) {
            if (p.getFeeItems() == null) continue;
            long m = periodMonths(p);
            for (ContractFeeItem fi : p.getFeeItems()) {
                String name = fi.getFeeItemName();
                BigDecimal periodTotal = calcFeeItemPeriodTotal(fi, area, m);
                BigDecimal prev = origTotals.get(name);
                origTotals.put(name, prev != null ? prev.add(periodTotal) : periodTotal);
                if (!origUnits.containsKey(name)) {
                    origUnits.put(name, fi.getCalcValue());
                    calcTypes.put(name, fi.getCalcType());
                }
            }
        }

        for (ContractPeriod p : currPeriods) {
            if (p.getFeeItems() == null) continue;
            long m = periodMonths(p);
            for (ContractFeeItem fi : p.getFeeItems()) {
                String name = fi.getFeeItemName();
                BigDecimal periodTotal = calcFeeItemPeriodTotal(fi, area, m);
                BigDecimal prev = currTotals.get(name);
                currTotals.put(name, prev != null ? prev.add(periodTotal) : periodTotal);
                if (!currUnits.containsKey(name)) {
                    currUnits.put(name, fi.getCalcValue());
                    if (!calcTypes.containsKey(name)) calcTypes.put(name, fi.getCalcType());
                }
            }
        }

        Set<String> allNames = new LinkedHashSet<String>();
        allNames.addAll(origTotals.keySet());
        allNames.addAll(currTotals.keySet());

        for (String name : allNames) {
            BigDecimal origTotal = origTotals.containsKey(name) ? origTotals.get(name) : BigDecimal.ZERO;
            BigDecimal currTotal = currTotals.containsKey(name) ? currTotals.get(name) : BigDecimal.ZERO;

            if (origTotal.compareTo(currTotal) != 0) {
                String calcType = calcTypes.get(name);
                String label = name;
                if (calcType != null) label = name + "(" + getFeeCalcTypeLabel(calcType) + ")";

                ContractCompareVO.FeeChangeItem item = new ContractCompareVO.FeeChangeItem();
                item.setField("feeItem_" + name);
                item.setLabel(label);
                item.setOldValue(origUnits.get(name));
                item.setNewValue(currUnits.get(name));
                item.setOldTotal(origTotal.setScale(2, RoundingMode.HALF_UP));
                item.setNewTotal(currTotal.setScale(2, RoundingMode.HALF_UP));
                item.setImpact(currTotal.subtract(origTotal).setScale(2, RoundingMode.HALF_UP));
                feeChanges.add(item);
            }
        }
    }

    /** 计算单个费用项在单个分段内的总额 */
    private BigDecimal calcFeeItemPeriodTotal(ContractFeeItem fi, BigDecimal area, long periodMonths) {
        BigDecimal val = fi.getCalcValue();
        if (val == null || periodMonths <= 0) return BigDecimal.ZERO;
        String calcType = fi.getCalcType();
        if (calcType == null) return val;

        BigDecimal months = BigDecimal.valueOf(periodMonths);
        switch (calcType) {
            case "SQM_MONTHLY":  return val.multiply(area).multiply(months);
            case "FIXED_MONTHLY": return val.multiply(months);
            case "FIXED_YEARLY":  return val.multiply(months).divide(BigDecimal.valueOf(12), 4, RoundingMode.HALF_UP);
            case "FIXED_ONCE":    return val;
            default:              return val;
        }
    }

    /** BigDecimal 空安全比较 */
    private boolean bdEquals(BigDecimal a, BigDecimal b) {
        if (a == null && b == null) return true;
        if (a == null || b == null) return false;
        return a.compareTo(b) == 0;
    }

    /** 计算分段月数 */
    private long periodMonths(ContractPeriod p) {
        if (p.getStartDate() == null || p.getEndDate() == null) return 0;
        return ChronoUnit.MONTHS.between(p.getStartDate(), p.getEndDate());
    }

    /**
     * 费用字段对比：只在有变化时加入列表
     *
     * @param multiplier 总额乘数（面积×月数），null 表示不计算总额（如扣率）
     */
    private void addFeeChangeIfDiff(List<ContractCompareVO.FeeChangeItem> list,
                                    String field, String label,
                                    BigDecimal oldVal, BigDecimal newVal,
                                    BigDecimal multiplier) {
        BigDecimal o = oldVal != null ? oldVal : BigDecimal.ZERO;
        BigDecimal n = newVal != null ? newVal : BigDecimal.ZERO;
        if (o.compareTo(n) == 0) {
            return;
        }

        ContractCompareVO.FeeChangeItem item = new ContractCompareVO.FeeChangeItem();
        item.setField(field);
        item.setLabel(label);
        item.setOldValue(oldVal);
        item.setNewValue(newVal);

        if (multiplier != null && multiplier.compareTo(BigDecimal.ZERO) > 0) {
            BigDecimal oldTotal = o.multiply(multiplier).setScale(2, RoundingMode.HALF_UP);
            BigDecimal newTotal = n.multiply(multiplier).setScale(2, RoundingMode.HALF_UP);
            item.setOldTotal(oldTotal);
            item.setNewTotal(newTotal);
            item.setImpact(newTotal.subtract(oldTotal));
        }

        list.add(item);
    }

    /** 条款字段对比（字符串枚举类型） */
    private void addTermChangeIfDiff(List<ContractCompareVO.TermChangeItem> list,
                                     String field, String label,
                                     String oldVal, String newVal,
                                     Map<String, String> labelMap) {
        if (Objects.equals(oldVal, newVal)) {
            return;
        }
        ContractCompareVO.TermChangeItem item = new ContractCompareVO.TermChangeItem();
        item.setField(field);
        item.setLabel(label);
        item.setOldValue(oldVal);
        item.setNewValue(newVal);
        if (labelMap != null) {
            item.setOldLabel(labelMap.get(oldVal));
            item.setNewLabel(labelMap.get(newVal));
        } else {
            item.setOldLabel(oldVal);
            item.setNewLabel(newVal);
        }
        list.add(item);
    }

    /** 条款字段对比（数值类型，如年递增率） */
    private void addTermChangeNumIfDiff(List<ContractCompareVO.TermChangeItem> list,
                                        String field, String label,
                                        BigDecimal oldVal, BigDecimal newVal) {
        BigDecimal o = oldVal != null ? oldVal : BigDecimal.ZERO;
        BigDecimal n = newVal != null ? newVal : BigDecimal.ZERO;
        if (o.compareTo(n) == 0) {
            return;
        }
        ContractCompareVO.TermChangeItem item = new ContractCompareVO.TermChangeItem();
        item.setField(field);
        item.setLabel(label);
        item.setOldValue(oldVal != null ? oldVal.toPlainString() : null);
        item.setNewValue(newVal != null ? newVal.toPlainString() : null);
        item.setOldLabel(oldVal != null ? oldVal.toPlainString() + "%" : "-");
        item.setNewLabel(newVal != null ? newVal.toPlainString() + "%" : "-");
        list.add(item);
    }

    /** 条款字段对比（Integer 类型） */
    private void addTermChangeIntIfDiff(List<ContractCompareVO.TermChangeItem> list,
                                        String field, String label,
                                        Integer oldVal, Integer newVal) {
        int o = oldVal != null ? oldVal : 0;
        int n = newVal != null ? newVal : 0;
        if (o == n) {
            return;
        }
        ContractCompareVO.TermChangeItem item = new ContractCompareVO.TermChangeItem();
        item.setField(field);
        item.setLabel(label);
        item.setOldValue(oldVal != null ? String.valueOf(oldVal) : null);
        item.setNewValue(newVal != null ? String.valueOf(newVal) : null);
        item.setOldLabel(oldVal != null ? String.valueOf(oldVal) : "-");
        item.setNewLabel(newVal != null ? String.valueOf(newVal) : "-");
        list.add(item);
    }

    /** 其他字段对比（字符串类型） */
    private void addOtherChangeIfDiff(List<ContractCompareVO.OtherChangeItem> list,
                                      String field, String label,
                                      String oldVal, String newVal) {
        if (Objects.equals(oldVal, newVal)) {
            return;
        }
        // 两个都是空值也视为无变化
        boolean oldEmpty = oldVal == null || oldVal.trim().isEmpty();
        boolean newEmpty = newVal == null || newVal.trim().isEmpty();
        if (oldEmpty && newEmpty) {
            return;
        }
        ContractCompareVO.OtherChangeItem item = new ContractCompareVO.OtherChangeItem();
        item.setField(field);
        item.setLabel(label);
        item.setOldValue(oldVal);
        item.setNewValue(newVal);
        list.add(item);
    }

    /** 计费方式标签 */
    private String getFeeCalcTypeLabel(String calcType) {
        if (calcType == null) return "";
        switch (calcType) {
            case "SQM_MONTHLY": return "元/㎡/月";
            case "FIXED_MONTHLY": return "元/月";
            case "FIXED_YEARLY": return "元/年";
            case "FIXED_ONCE": return "一次性";
            case "DAILY": return "元/天";
            case "SQM_DAILY": return "元/㎡/天";
            case "SALES_PERCENT": return "销售额百分比";
            case "RENT_PERCENT": return "租金百分比";
            default: return calcType;
        }
    }

    /** 格式化合同期限为 "yyyy-MM-dd ~ yyyy-MM-dd" */
    private String formatPeriod(LocalDate start, LocalDate end) {
        if (start == null && end == null) {
            return "-";
        }
        String s = start != null ? start.toString() : "?";
        String e = end != null ? end.toString() : "?";
        return s + " ~ " + e;
    }

    @Override
    public String buildContractDiffJson(Long originalContractId, Long newContractId) {
        try {
            ContractDetailVO originalContract = merchantContractMapper.selectContractDetail(originalContractId);
            ContractDetailVO newContract = merchantContractMapper.selectContractDetail(newContractId);
            if (originalContract == null || newContract == null) {
                return null;
            }

            ContractCompareVO compareVO = new ContractCompareVO();
            buildContractDiff(compareVO, originalContract, newContract);

            // 只序列化 diff 部分
            Map<String, Object> diffMap = new HashMap<>();
            diffMap.put("feeChanges", compareVO.getFeeChanges());
            diffMap.put("termChanges", compareVO.getTermChanges());
            diffMap.put("otherChanges", compareVO.getOtherChanges());
            return objectMapper.writeValueAsString(diffMap);
        } catch (Exception e) {
            log.error("构建合同差异JSON失败, originalId={}, newId={}", originalContractId, newContractId, e);
            return null;
        }
    }

    private ContractCompareVO.ContractSummary buildSummary(ContractDetailVO vo) {
        ContractCompareVO.ContractSummary s = new ContractCompareVO.ContractSummary();
        s.setId(vo.getId());
        s.setContractNo(vo.getContractNo());
        s.setContractType(vo.getContractType());
        s.setVersion(vo.getVersion());
        s.setMerchantName(vo.getMerchantName());
        s.setAssetName(vo.getAssetName());
        s.setContractStart(vo.getContractStart());
        s.setContractEnd(vo.getContractEnd());
        s.setStandardRent(vo.getStandardRent());
        s.setCommissionRate(vo.getCommissionRate());
        s.setGuaranteedAmount(vo.getGuaranteedAmount());
        s.setManagementFee(vo.getManagementFee());
        s.setPromotionFund(vo.getPromotionFund());
        s.setAnnualIncreaseRate(vo.getAnnualIncreaseRate());
        s.setPaymentMethod(vo.getPaymentMethod());
        s.setSpecialTerms(vo.getSpecialTerms());
        return s;
    }

    /**
     * 定时归档已到期且有续签合同的原合同
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public int archiveExpiredParentContracts() {
        List<MerchantContract> expiredParents = baseMapper.selectExpiredParentsWithRenewal();
        int count = 0;
        if (expiredParents != null) {
            for (MerchantContract parent : expiredParents) {
                parent.setContractStatus("ARCHIVED");
                baseMapper.updateById(parent);
                count++;
                log.info("定时归档已到期原合同: contractId={}, contractNo={}, contractEnd={}",
                        parent.getId(), parent.getContractNo(), parent.getContractEnd());
            }
        }
        return count;
    }

    /**
     * 激活待生效的续签合同（原合同已到期），返回已激活的合同ID列表
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public List<Long> activatePendingEffectiveRenewals() {
        List<Long> activatedIds = new java.util.ArrayList<>();
        List<MerchantContract> pendingEffective = baseMapper.selectPendingEffectiveRenewals();
        if (pendingEffective != null) {
            for (MerchantContract renewal : pendingEffective) {
                renewal.setContractStatus("ACTIVE");
                baseMapper.updateById(renewal);
                activatedIds.add(renewal.getId());
                log.info("定时激活待生效续签合同: contractId={}, contractNo={}, contractStart={}",
                        renewal.getId(), renewal.getContractNo(), renewal.getContractStart());
            }
        }
        return activatedIds;
    }

    /**
     * 根据categoryId和salesDeptId自动填充派生字段
     * - categoryName: 从 base_business_type 取
     * - businessType / businessTypeName: 从 categoryId 的父节点取
     * - salesDeptName: 从 sys_dept 取
     */
    private void fillDerivedFields(MerchantContract contract) {
        if (contract == null) return;

        // 从分类反推业态
        if (contract.getCategoryId() != null) {
            try {
                BaseBusinessType category = baseBusinessTypeMapper.selectById(contract.getCategoryId());
                if (category != null) {
                    contract.setCategoryName(category.getTypeName());
                    // 查父节点获取业态
                    if (category.getParentId() != null && category.getParentId() > 0) {
                        BaseBusinessType parent = baseBusinessTypeMapper.selectById(category.getParentId());
                        if (parent != null) {
                            contract.setBusinessType(parent.getTypeCode());
                            contract.setBusinessTypeName(parent.getTypeName());
                        }
                    }
                }
            } catch (Exception e) {
                log.warn("填充业态/分类派生字段失败, categoryId={}", contract.getCategoryId(), e);
            }
        }

        // 从部门ID取部门名称
        if (contract.getSalesDeptId() != null) {
            try {
                com.mallmanagesystem.entity.SysDept dept = sysDeptMapper.selectById(contract.getSalesDeptId());
                if (dept != null) {
                    contract.setSalesDeptName(dept.getDeptName());
                }
            } catch (Exception e) {
                log.warn("填充销售部门名称失败, salesDeptId={}", contract.getSalesDeptId(), e);
            }
        }
    }

    @Override
    public List<AssetOptionVO> getAssetsByType(String assetType) {
        if (assetType == null || assetType.isEmpty()) {
            assetType = "SHOP";
        }
        List<AssetOptionVO> result = new ArrayList<>();
        switch (assetType) {
            case "SHOP":
                assetShopMapper.selectList(new LambdaQueryWrapper<AssetShop>()
                        .eq(AssetShop::getDeleted, 0)
                        .orderByAsc(AssetShop::getSortOrder))
                    .forEach(s -> {
                    AssetOptionVO vo = new AssetOptionVO();
                    vo.setId(s.getId());
                    vo.setCode(s.getShopCode());
                    vo.setName(s.getShopName());
                    vo.setArea(s.getArea());
                    vo.setAssetType("SHOP");
                    vo.setStatus(s.getStatus() != null ? s.getStatus() : "1");
                    vo.setSubType(s.getShopType());
                    vo.setSubTypeLabel(mapShopTypeLabel(s.getShopType()));
                    vo.setSpecInfo(s.getArea() != null ? s.getArea() + "㎡" : null);
                    vo.setRefPrice(s.getStandardRent());
                    vo.setPriceUnit("元/㎡/月");
                    result.add(vo);
                });
                break;
            case "OFFICE_SPACE":
                assetOfficeSpaceMapper.selectList(new LambdaQueryWrapper<AssetOfficeSpace>()
                        .eq(AssetOfficeSpace::getDeleted, 0)
                        .orderByAsc(AssetOfficeSpace::getSortOrder))
                    .forEach(o -> {
                    AssetOptionVO vo = new AssetOptionVO();
                    vo.setId(o.getId());
                    vo.setCode(o.getOfficeCode());
                    vo.setName(o.getOfficeName());
                    vo.setArea(o.getArea());
                    vo.setAssetType("OFFICE_SPACE");
                    vo.setStatus(o.getStatus() != null ? o.getStatus() : "1");
                    vo.setSubType(o.getOfficeType());
                    vo.setSubTypeLabel(mapOfficeTypeLabel(o.getOfficeType()));
                    vo.setSpecInfo(o.getArea() != null ? o.getArea() + "㎡" : null);
                    vo.setRefPrice(o.getStandardRent());
                    vo.setPriceUnit("元/㎡/月");
                    result.add(vo);
                });
                break;
            case "ADVERTISING":
                assetAdvertisingMapper.selectList(new LambdaQueryWrapper<AssetAdvertising>()
                        .eq(AssetAdvertising::getDeleted, 0)
                        .orderByAsc(AssetAdvertising::getSortOrder))
                    .forEach(a -> {
                    AssetOptionVO vo = new AssetOptionVO();
                    vo.setId(a.getId());
                    vo.setCode(a.getAdvertisingCode());
                    vo.setName(a.getAdvertisingName());
                    vo.setArea(a.getArea());
                    vo.setAssetType("ADVERTISING");
                    vo.setStatus(a.getStatus() != null ? a.getStatus() : "1");
                    vo.setSubType(a.getAdvertisingType());
                    vo.setSubTypeLabel(mapAdvertisingTypeLabel(a.getAdvertisingType()));
                    vo.setSpecInfo(buildAdvertisingSpec(a));
                    vo.setRefPrice(a.getMonthlyFee());
                    vo.setPriceUnit("元/月");
                    result.add(vo);
                });
                break;
            case "WAREHOUSE":
                assetWarehouseMapper.selectList(new LambdaQueryWrapper<AssetWarehouse>()
                        .eq(AssetWarehouse::getDeleted, 0)
                        .orderByAsc(AssetWarehouse::getSortOrder))
                    .forEach(w -> {
                    AssetOptionVO vo = new AssetOptionVO();
                    vo.setId(w.getId());
                    vo.setCode(w.getWarehouseCode());
                    vo.setName(w.getWarehouseName());
                    vo.setArea(w.getTotalArea());
                    vo.setAssetType("WAREHOUSE");
                    vo.setStatus(w.getStatus() != null ? w.getStatus() : "1");
                    vo.setSubType(w.getStorageType());
                    vo.setSubTypeLabel(mapStorageTypeLabel(w.getStorageType()));
                    vo.setSpecInfo(buildWarehouseSpec(w));
                    vo.setRefPrice(w.getMonthlyFeePerSqm());
                    vo.setPriceUnit("元/㎡/月");
                    result.add(vo);
                });
                break;
            case "PARKING":
                assetParkingMapper.selectList(new LambdaQueryWrapper<AssetParking>()
                        .eq(AssetParking::getDeleted, 0)
                        .orderByAsc(AssetParking::getSortOrder))
                    .forEach(p -> {
                    AssetOptionVO vo = new AssetOptionVO();
                    vo.setId(p.getId());
                    vo.setCode(p.getParkingCode());
                    vo.setName(p.getParkingName());
                    vo.setArea(p.getRentableArea());
                    vo.setAssetType("PARKING");
                    vo.setStatus(p.getStatus() != null ? p.getStatus() : "1");
                    vo.setSubType(p.getParkingType());
                    vo.setSubTypeLabel(mapParkingTypeLabel(p.getParkingType()));
                    vo.setSpecInfo(buildParkingSpec(p));
                    vo.setRefPrice(p.getMonthlyFee());
                    vo.setPriceUnit("元/个/月");
                    result.add(vo);
                });
                break;
            case "SHARED_SPACE":
                assetSharedSpaceMapper.selectList(new LambdaQueryWrapper<AssetSharedSpace>()
                        .eq(AssetSharedSpace::getDeleted, 0)
                        .orderByAsc(AssetSharedSpace::getSortOrder))
                    .forEach(s -> {
                    AssetOptionVO vo = new AssetOptionVO();
                    vo.setId(s.getId());
                    vo.setCode(s.getSpaceCode());
                    vo.setName(s.getSpaceName());
                    vo.setArea(s.getArea());
                    vo.setAssetType("SHARED_SPACE");
                    vo.setStatus(s.getStatus() != null ? s.getStatus() : "1");
                    vo.setSubType(s.getSpaceType());
                    vo.setSubTypeLabel(mapSharedSpaceTypeLabel(s.getSpaceType()));
                    vo.setSpecInfo(buildSharedSpaceSpec(s));
                    vo.setRefPrice(s.getDailyFee());
                    vo.setPriceUnit("元/天");
                    result.add(vo);
                });
                break;
            default:
                log.warn("不支持的资产类型: {}", assetType);
        }
        return result;
    }

    private String mapShopTypeLabel(String type) {
        if (type == null) return null;
        switch (type) {
            case "RETAIL": return "零售";
            case "FOOD": return "餐饮";
            case "ENTERTAINMENT": return "娱乐";
            case "SERVICE": return "服务";
            default: return type;
        }
    }

    private String mapOfficeTypeLabel(String type) {
        if (type == null) return null;
        switch (type) {
            case "STANDARD": return "标准间";
            case "OPEN_PLAN": return "开放式";
            case "SUITE": return "套间";
            default: return type;
        }
    }

    private String mapAdvertisingTypeLabel(String type) {
        if (type == null) return null;
        switch (type) {
            case "INDOOR": return "室内";
            case "OUTDOOR": return "室外";
            case "ELEVATOR": return "电梯";
            case "COMMON_AREA": return "公共区域";
            default: return type;
        }
    }

    private String mapStorageTypeLabel(String type) {
        if (type == null) return null;
        switch (type) {
            case "NORMAL": return "常温";
            case "REFRIGERATED": return "冷藏";
            case "FROZEN": return "冷冻";
            default: return type;
        }
    }

    private String mapParkingTypeLabel(String type) {
        if (type == null) return null;
        switch (type) {
            case "NORMAL": return "普通";
            case "DISABLED": return "无障碍";
            case "VIP": return "贵宾";
            case "ELECTRIC": return "充电桩";
            default: return type;
        }
    }

    private String mapSharedSpaceTypeLabel(String type) {
        if (type == null) return null;
        switch (type) {
            case "ACTIVITY": return "活动区";
            case "EXHIBITION": return "展示区";
            case "CORRIDOR": return "连廊";
            case "OTHER": return "其他";
            default: return type;
        }
    }

    private String buildAdvertisingSpec(AssetAdvertising a) {
        if (a.getWidth() != null && a.getHeight() != null) {
            return a.getWidth() + "m×" + a.getHeight() + "m";
        }
        return a.getArea() != null ? a.getArea() + "㎡" : null;
    }

    private String buildWarehouseSpec(AssetWarehouse w) {
        StringBuilder sb = new StringBuilder();
        if (w.getTotalArea() != null) sb.append(w.getTotalArea()).append("㎡");
        if (w.getHeight() != null) {
            if (sb.length() > 0) sb.append(" / ");
            sb.append("层高").append(w.getHeight()).append("m");
        }
        return sb.length() > 0 ? sb.toString() : null;
    }

    private String buildParkingSpec(AssetParking p) {
        StringBuilder sb = new StringBuilder();
        if (p.getFloorNumber() != null) sb.append(p.getFloorNumber());
        if (p.getSection() != null) {
            if (sb.length() > 0) sb.append("-");
            sb.append(p.getSection()).append("区");
        }
        return sb.length() > 0 ? sb.toString() : null;
    }

    private String buildSharedSpaceSpec(AssetSharedSpace s) {
        StringBuilder sb = new StringBuilder();
        if (s.getCapacity() != null) sb.append("容纳").append(s.getCapacity()).append("人");
        if (s.getArea() != null) {
            if (sb.length() > 0) sb.append(" / ");
            sb.append(s.getArea()).append("㎡");
        }
        return sb.length() > 0 ? sb.toString() : null;
    }
}
