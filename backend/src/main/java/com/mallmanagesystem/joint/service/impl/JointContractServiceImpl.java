package com.mallmanagesystem.joint.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.joint.dto.*;
import com.mallmanagesystem.joint.entity.*;
import com.mallmanagesystem.joint.mapper.*;
import com.mallmanagesystem.joint.service.IJointContractService;
import com.mallmanagesystem.mapper.AssetShopMapper;
import com.mallmanagesystem.mapper.AssetSharedSpaceMapper;
import com.mallmanagesystem.mapper.MerchantBrandMapper;
import com.mallmanagesystem.mapper.BaseBusinessTypeMapper;
import com.mallmanagesystem.mapper.SysDeptMapper;
import com.mallmanagesystem.mapper.SysOrganizationMapper;
import com.mallmanagesystem.service.ICodeRuleService;
import com.mallmanagesystem.entity.BaseBusinessType;
import com.mallmanagesystem.entity.SysDept;
import com.mallmanagesystem.mapper.BaseBusinessTypeMapper;
import com.mallmanagesystem.mapper.SysDeptMapper;
import com.mallmanagesystem.util.DataScopeHelper;
import com.mallmanagesystem.entity.AssetShop;
import com.mallmanagesystem.entity.MerchantBrand;
import com.mallmanagesystem.entity.BaseBusinessType;
import com.mallmanagesystem.entity.SysDept;
import com.mallmanagesystem.entity.SysOrganization;
import com.mallmanagesystem.workflow.service.IWorkflowService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.HashMap;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 联营合同服务实现类
 *
 * @author system
 * @since 2026-03-28
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class JointContractServiceImpl extends ServiceImpl<JointContractMapper, JointContract> implements IJointContractService {

    private final JointContractShopMapper contractShopMapper;
    private final JointContractSharedSpaceMapper contractSharedSpaceMapper;
    private final JointGuaranteePeriodMapper guaranteePeriodMapper;
    private final JointGuaranteeMonthlyMapper guaranteeMonthlyMapper;
    private final JointCommissionRateMapper commissionRateMapper;
    private final JointPaymentFeeMapper paymentFeeMapper;
    private final JointContractDepositMapper depositMapper;
    private final JointContractFeeItemMapper feeItemMapper;
    private final AssetShopMapper assetShopMapper;
    private final MerchantBrandMapper brandMapper;
    private final BaseBusinessTypeMapper baseBusinessTypeMapper;
    private final SysDeptMapper sysDeptMapper;
    private final ICodeRuleService codeRuleService;
    private final AssetSharedSpaceMapper assetSharedSpaceMapper;
    private final DataScopeHelper dataScopeHelper;
    private final SysOrganizationMapper organizationMapper;

    @Lazy
    @Autowired(required = false)
    private IWorkflowService workflowService;

    private static final ObjectMapper JSON_MAPPER = new ObjectMapper();

    // ========== 合同基础操作 ==========
    @Override
    public PageResult<JointContractListVO> getContractPage(JointContractQueryDTO query) {
        LambdaQueryWrapper<JointContract> wrapper = new LambdaQueryWrapper<>();
        // 查询条件
        if (query.getContractNo() != null && !query.getContractNo().isEmpty()) {
            wrapper.and(w -> w.like(JointContract::getContractNo, query.getContractNo())
                    .or()
                    .like(JointContract::getManualNo, query.getContractNo()));
        }
        if (query.getMerchantId() != null) {
            wrapper.eq(JointContract::getMerchantId, query.getMerchantId());
        }
        if (query.getStatus() != null && !query.getStatus().isEmpty()) {
            wrapper.eq(JointContract::getStatus, query.getStatus());
        }
        if (query.getContractType() != null && !query.getContractType().isEmpty()) {
            wrapper.eq(JointContract::getContractType, query.getContractType());
        }
        if (query.getStartDateBegin() != null) {
            wrapper.ge(JointContract::getStartDate, query.getStartDateBegin());
        }
        if (query.getEndDateEnd() != null) {
            wrapper.le(JointContract::getEndDate, query.getEndDateEnd());
        }
        // 排序
        wrapper.orderByDesc(JointContract::getCreateTime);
        // 数据权限过滤
        dataScopeHelper.applyTo(wrapper);
        // 分页查询
        Page<JointContract> page = this.page(
                new Page<>(query.getPageNum(), query.getPageSize()),
                wrapper
        );
        // 转换为VO
        List<JointContractListVO> voList = page.getRecords().stream()
                .map(this::convertToListVO)
                .collect(Collectors.toList());
        return new PageResult<>(voList, page.getTotal(), page.getSize(), page.getCurrent());
    }

    @Override
    public JointContractDetailVO getContractDetail(Long id) {
        JointContract contract = this.getById(id);
        if (contract == null) {
            return null;
        }
        JointContractDetailVO vo = new JointContractDetailVO();
        BeanUtils.copyProperties(contract, vo);
        // 解析JSON列表字段
        vo.setBrandIds(parseJsonToList(contract.getBrandIds(), Long.class));
        vo.setSignCompanyIds(parseJsonToList(contract.getSignCompanyIds(), Long.class));
        // 解析提前结算日
        vo.setAdvanceSettlementDayList(
                com.mallmanagesystem.joint.util.SettlementDateUtil.parseAdvanceDays(contract.getAdvanceSettlementDays()));
        log.info("获取联营合同详情 {}: advanceSettlementDays={}, advanceSettlementDayList={}",
                id, contract.getAdvanceSettlementDays(), vo.getAdvanceSettlementDayList());
        // 查询关联数据（铺位或共享空间）
        vo.setAssetType(contract.getAssetType() != null ? contract.getAssetType() : "SHOP");
        if ("SHARED_SPACE".equals(contract.getAssetType())) {
            List<JointContractSharedSpace> spaceList = contractSharedSpaceMapper.selectList(
                    new LambdaQueryWrapper<JointContractSharedSpace>()
                            .eq(JointContractSharedSpace::getContractId, id)
                            .orderByAsc(JointContractSharedSpace::getCreateTime));
            vo.setSharedSpaceIds(spaceList.stream().map(JointContractSharedSpace::getSharedSpaceId).collect(Collectors.toList()));
            vo.setSharedSpaceNames(spaceList.stream().map(JointContractSharedSpace::getSpaceName).collect(Collectors.toList()));
            if (!spaceList.isEmpty()) {
                vo.setTotalArea(spaceList.stream().map(JointContractSharedSpace::getArea)
                        .filter(Objects::nonNull)
                        .reduce(BigDecimal.ZERO, BigDecimal::add));
            }
        } else {
            List<JointContractShop> shopList = contractShopMapper.selectList(
                    new LambdaQueryWrapper<JointContractShop>()
                            .eq(JointContractShop::getContractId, id)
                            .orderByAsc(JointContractShop::getCreateTime));
            vo.setShopIds(shopList.stream().map(JointContractShop::getShopId).collect(Collectors.toList()));
            vo.setShopNames(shopList.stream().map(JointContractShop::getShopName).collect(Collectors.toList()));
            if (!shopList.isEmpty()) {
                vo.setTotalArea(shopList.stream().map(JointContractShop::getArea)
                        .filter(Objects::nonNull)
                        .reduce(BigDecimal.ZERO, BigDecimal::add));
            }
        }
        vo.setGuaranteePeriods(getGuaranteePeriodsDTOs(id));
        vo.setCommissionRates(getCommissionRatesDTOs(id));
        vo.setPaymentFees(getPaymentFeeDTOs(id));
        vo.setDeposits(getDepositDTOs(id));
        vo.setFeeItems(getFeeItemDTOs(id));
        return vo;
    }

    @Override
    @Transactional(rollbackFor = RuntimeException.class)
    public Long createContract(JointContractDetailVO dto) {
        // 保存合同主表
        JointContract contract = new JointContract();
        BeanUtils.copyProperties(dto, contract);
        // 手动处理列表字段（BeanUtils不会复制List→String）
        contract.setBrandIds(listToJson(dto.getBrandIds()));
        contract.setSignCompanyIds(listToJson(dto.getSignCompanyIds()));
        contract.setAdvanceSettlementDays(dto.getAdvanceSettlementDays());
        contract.setContractNo(generateContractNo(contract.getAssetType()));
        contract.setStatus("DRAFT");
        contract.setCreateTime(LocalDateTime.now());
        // 自动填充派生字段
        fillDerivedFields(contract);
        this.save(contract);
        // 保存铺位关联或共享空间关联
        if ("SHARED_SPACE".equals(contract.getAssetType())) {
            saveContractSharedSpaces(contract.getId(), dto.getSharedSpaceIds());
        } else {
            saveContractShops(contract.getId(), dto.getShopIds());
        }
        // 保存保底区段
        if (dto.getGuaranteePeriods() != null && !dto.getGuaranteePeriods().isEmpty()) {
            saveGuaranteePeriods(contract.getId(), dto.getGuaranteePeriods());
        }
        // 保存扣率设置
        if (dto.getCommissionRates() != null && !dto.getCommissionRates().isEmpty()) {
            saveCommissionRates(contract.getId(), dto.getCommissionRates());
        }
        // 保存支付手续费
        if (dto.getPaymentFees() != null && !dto.getPaymentFees().isEmpty()) {
            savePaymentFees(contract.getId(), dto.getPaymentFees());
        }
        // 保存保证金
        if (dto.getDeposits() != null && !dto.getDeposits().isEmpty()) {
            saveDeposits(contract.getId(), dto.getDeposits());
        }
        // 保存费用项目
        if (dto.getFeeItems() != null && !dto.getFeeItems().isEmpty()) {
            saveFeeItems(contract.getId(), dto.getFeeItems());
        }
        return contract.getId();
    }

    @Override
    @Transactional(rollbackFor = RuntimeException.class)
    public void updateContract(JointContractDetailVO dto) {
        JointContract existing = this.getById(dto.getId());
        if (existing == null) {
            throw new RuntimeException("合同不存在");
        }
        if (!"DRAFT".equals(existing.getStatus())) {
            throw new RuntimeException("只有草稿状态的合同可以修改");
        }
        BeanUtils.copyProperties(dto, existing);
        // 手动处理列表字段
        existing.setBrandIds(listToJson(dto.getBrandIds()));
        existing.setSignCompanyIds(listToJson(dto.getSignCompanyIds()));
        existing.setAdvanceSettlementDays(dto.getAdvanceSettlementDays());
        existing.setUpdateTime(LocalDateTime.now());
        // 自动填充派生字段
        fillDerivedFields(existing);
        log.info("更新联营合同 {}: advanceSettlementDays={}", dto.getId(), dto.getAdvanceSettlementDays());
        this.updateById(existing);
        // 更新关联数据（铺位或共享空间）
        if ("SHARED_SPACE".equals(existing.getAssetType())) {
            saveContractSharedSpaces(dto.getId(), dto.getSharedSpaceIds());
        } else {
            saveContractShops(dto.getId(), dto.getShopIds());
        }
        saveGuaranteePeriods(dto.getId(), dto.getGuaranteePeriods());
        saveCommissionRates(dto.getId(), dto.getCommissionRates());
        savePaymentFees(dto.getId(), dto.getPaymentFees());
        saveDeposits(dto.getId(), dto.getDeposits());
        saveFeeItems(dto.getId(), dto.getFeeItems());
    }

    @Override
    @Transactional(rollbackFor = RuntimeException.class)
    public void deleteContract(Long id) {
        JointContract contract = this.getById(id);
        if (contract == null) {
            throw new RuntimeException("合同不存在");
        }
        if (!"DRAFT".equals(contract.getStatus())) {
            throw new RuntimeException("只有草稿状态的合同可以删除");
        }
        this.removeById(id);
        // 删除关联数据
        contractShopMapper.delete(new LambdaQueryWrapper<JointContractShop>()
                .eq(JointContractShop::getContractId, id));
        guaranteePeriodMapper.delete(new LambdaQueryWrapper<JointGuaranteePeriod>()
                .eq(JointGuaranteePeriod::getContractId, id));
        guaranteeMonthlyMapper.delete(new LambdaQueryWrapper<JointGuaranteeMonthly>()
                .eq(JointGuaranteeMonthly::getContractId, id));
        commissionRateMapper.delete(new LambdaQueryWrapper<JointCommissionRate>()
                .eq(JointCommissionRate::getContractId, id));
        paymentFeeMapper.delete(new LambdaQueryWrapper<JointPaymentFee>()
                .eq(JointPaymentFee::getContractId, id));
        depositMapper.delete(new LambdaQueryWrapper<JointContractDeposit>()
                .eq(JointContractDeposit::getContractId, id));
        feeItemMapper.delete(new LambdaQueryWrapper<JointContractFeeItem>()
                .eq(JointContractFeeItem::getContractId, id));
    }

    @Override
    public void submitForApproval(Long id) {
        JointContract contract = this.getById(id);
        if (contract == null) {
            throw new RuntimeException("合同不存在");
        }
        if (!"DRAFT".equals(contract.getStatus())) {
            throw new RuntimeException("只有草稿状态的合同可以提交审批");
        }

        if (workflowService != null) {
            Map<String, Object> variables = new HashMap<String, Object>();
            variables.put("contractNo", contract.getContractNo());

            // 根据合同类型动态确定业务类型，支持子类型独立审批流程
            String businessType = "JOINT_CONTRACT_NEW";
            String bizTitle = "联营合同新签审批-";
            if ("RENEW".equals(contract.getContractType())) {
                businessType = "JOINT_CONTRACT_RENEW";
                bizTitle = "联营合同续签审批-";
            } else if ("CHANGE".equals(contract.getContractType())) {
                businessType = "JOINT_CONTRACT_CHANGE";
                bizTitle = "联营合同变更审批-";
            }

            try {
                Long instanceId = workflowService.startProcess(
                        null, businessType, id,
                        bizTitle + contract.getContractNo(), variables, contract.getMerchantId());
                log.info("联营合同审批流程已启动, contractId={}, contractNo={}, businessType={}, processInstanceId={}",
                        id, contract.getContractNo(), businessType, instanceId);
            } catch (Exception e) {
                log.warn("工作流启动失败，降级为直接状态变更, contractId={}, error={}", id, e.getMessage());
                contract.setStatus("PENDING");
                contract.setUpdateTime(LocalDateTime.now());
                this.updateById(contract);
            }
        } else {
            log.info("工作流服务不可用，使用降级模式");
            contract.setStatus("PENDING");
            contract.setUpdateTime(LocalDateTime.now());
            this.updateById(contract);
        }
        log.info("联营合同审批已提交, contractId={}, contractNo={}", id, contract.getContractNo());
    }

    @Override
    public void withdrawApproval(Long id) {
        JointContract contract = this.getById(id);
        if (contract == null) {
            throw new RuntimeException("合同不存在");
        }
        if (!"PENDING".equals(contract.getStatus())) {
            throw new RuntimeException("只有审批中的合同可以撤回");
        }

        if (workflowService != null && contract.getWorkflowInstanceId() != null) {
            try {
                workflowService.withdrawProcess(Long.valueOf(contract.getWorkflowInstanceId()), "申请人撤回");
                log.info("联营合同审批已撤回, contractId={}", id);
                return;
            } catch (Exception e) {
                log.warn("工作流撤回失败，降级为直接状态变更, contractId={}, error={}", id, e.getMessage());
            }
        }

        contract.setStatus("DRAFT");
        contract.setWorkflowInstanceId(null);
        contract.setUpdateTime(LocalDateTime.now());
        this.updateById(contract);
    }

    @Override
    public List<Long> getContractShops(Long contractId) {
        List<JointContractShop> list = contractShopMapper.selectList(
            new LambdaQueryWrapper<JointContractShop>()
                .eq(JointContractShop::getContractId, contractId)
                .orderByAsc(JointContractShop::getCreateTime)
        );
        return list.stream()
                .map(JointContractShop::getShopId)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(rollbackFor = RuntimeException.class)
    public void saveContractShops(Long contractId, List<Long> shopIds) {
        // 删除原有关联
        contractShopMapper.delete(new LambdaQueryWrapper<JointContractShop>()
                .eq(JointContractShop::getContractId, contractId));
        // 新增关联
        if (shopIds != null && !shopIds.isEmpty()) {
            // 批量查询铺位信息
            List<AssetShop> assetShops = assetShopMapper.selectBatchIds(shopIds);
            Map<Long, AssetShop> shopMap = new HashMap<>();
            if (assetShops != null) {
                for (AssetShop as : assetShops) {
                    shopMap.put(as.getId(), as);
                }
            }
            for (Long shopId : shopIds) {
                JointContractShop shop = new JointContractShop();
                shop.setContractId(contractId);
                shop.setShopId(shopId);
                shop.setCreateTime(LocalDateTime.now());
                // 填充铺位冗余信息
                AssetShop assetShop = shopMap.get(shopId);
                if (assetShop != null) {
                    shop.setShopCode(assetShop.getShopCode());
                    shop.setShopName(assetShop.getShopName());
                    shop.setFloorId(assetShop.getFloorId());
                    shop.setBuildingId(assetShop.getBuildingId());
                    shop.setArea(assetShop.getArea());
                }
                contractShopMapper.insert(shop);
            }
        }
    }

    /**
     * 保存联营合同共享空间关联
     */
    private void saveContractSharedSpaces(Long contractId, List<Long> sharedSpaceIds) {
        // 删除原有关联
        contractSharedSpaceMapper.delete(new LambdaQueryWrapper<JointContractSharedSpace>()
                .eq(JointContractSharedSpace::getContractId, contractId));
        // 新增关联
        if (sharedSpaceIds != null && !sharedSpaceIds.isEmpty()) {
            List<com.mallmanagesystem.entity.AssetSharedSpace> spaces = assetSharedSpaceMapper.selectBatchIds(sharedSpaceIds);
            Map<Long, com.mallmanagesystem.entity.AssetSharedSpace> spaceMap = new HashMap<>();
            if (spaces != null) {
                for (com.mallmanagesystem.entity.AssetSharedSpace s : spaces) {
                    spaceMap.put(s.getId(), s);
                }
            }
            for (Long spaceId : sharedSpaceIds) {
                JointContractSharedSpace rel = new JointContractSharedSpace();
                rel.setContractId(contractId);
                rel.setSharedSpaceId(spaceId);
                rel.setCreateTime(LocalDateTime.now());
                com.mallmanagesystem.entity.AssetSharedSpace space = spaceMap.get(spaceId);
                if (space != null) {
                    rel.setSpaceCode(space.getSpaceCode());
                    rel.setSpaceName(space.getSpaceName());
                    rel.setArea(space.getArea());
                }
                contractSharedSpaceMapper.insert(rel);
            }
        }
    }

    // ========== 保底区段操作 ==========

    @Override
    public List<JointGuaranteePeriod> getGuaranteePeriods(Long contractId) {
        return guaranteePeriodMapper.selectList(
            new LambdaQueryWrapper<JointGuaranteePeriod>()
                .eq(JointGuaranteePeriod::getContractId, contractId)
                .orderByAsc(JointGuaranteePeriod::getPeriodIndex)
        );
    }

    @Override
    @Transactional(rollbackFor = RuntimeException.class)
    public void saveGuaranteePeriods(Long contractId, List<JointGuaranteePeriodDTO> periods) {
        // 删除原有数据
        guaranteePeriodMapper.delete(new LambdaQueryWrapper<JointGuaranteePeriod>()
                .eq(JointGuaranteePeriod::getContractId, contractId));
        // 新增数据
        if (periods != null && !periods.isEmpty()) {
            int index = 1;
            for (JointGuaranteePeriodDTO dto : periods) {
                JointGuaranteePeriod entity = new JointGuaranteePeriod();
                BeanUtils.copyProperties(dto, entity);
                entity.setContractId(contractId);
                entity.setPeriodIndex(index++);
                entity.setCreateTime(LocalDateTime.now());
                // 序列化 tiers → tiersJson
                if (dto.getTiers() != null && !dto.getTiers().isEmpty()) {
                    try {
                        entity.setTiersJson(JSON_MAPPER.writeValueAsString(dto.getTiers()));
                    } catch (JsonProcessingException e) {
                        log.warn("序列化tiers失败: {}", e.getMessage());
                    }
                }
                guaranteePeriodMapper.insert(entity);
            }
        }
    }

    @Override
    @Transactional(rollbackFor = RuntimeException.class)
    public void generateMonthlyBreakdown(Long contractId) {
        JointContract contract = this.getById(contractId);
        if (contract == null) {
            throw new RuntimeException("合同不存在");
        }
        // 获取保底区段
        List<JointGuaranteePeriod> periods = getGuaranteePeriods(contractId);
        if (periods == null || periods.isEmpty()) {
            return;
        }
        // 删除原有月度分解
        guaranteeMonthlyMapper.delete(new LambdaQueryWrapper<JointGuaranteeMonthly>()
                .eq(JointGuaranteeMonthly::getContractId, contractId));
        // 生成新的月度分解
        for (JointGuaranteePeriod period : periods) {
            LocalDate current = period.getStartDate();
            LocalDate end = period.getEndDate();
            while (!current.isAfter(end)) {
                JointGuaranteeMonthly monthly = new JointGuaranteeMonthly();
                monthly.setContractId(contractId);
                monthly.setPeriodId(period.getId());
                monthly.setPeriodIndex(period.getPeriodIndex());
                monthly.setYearMonth(current.format(DateTimeFormatter.ofPattern("yyyyMM")));
                monthly.setMonthIndex(current.getMonthValue());
                // 从区段复制保底数据
                monthly.setGuaranteedSales(period.getMonthlyGuaranteeSales());
                monthly.setGuaranteedGrossProfit(period.getPresetMonthlyGrossProfit());
                monthly.setRate(period.getGuaranteeRate());
                monthly.setTiersJson(period.getTiersJson());
                guaranteeMonthlyMapper.insert(monthly);
                current = current.plusMonths(1);
            }
        }
    }

    @Override
    public List<JointGuaranteeMonthly> getMonthlyBreakdown(Long contractId) {
        try {
            return guaranteeMonthlyMapper.selectList(
                new LambdaQueryWrapper<JointGuaranteeMonthly>()
                    .eq(JointGuaranteeMonthly::getContractId, contractId)
                    .orderByAsc(JointGuaranteeMonthly::getYearMonth)
            );
        } catch (Exception e) {
            log.warn("查询月度分解数据失败, contractId={}: {}", contractId, e.getMessage());
            return Collections.emptyList();
        }
    }

    // ========== 扣率设置操作 ==========

    @Override
    public List<JointCommissionRate> getCommissionRates(Long contractId) {
        return commissionRateMapper.selectList(
            new LambdaQueryWrapper<JointCommissionRate>()
                .eq(JointCommissionRate::getContractId, contractId)
                .orderByAsc(JointCommissionRate::getRateGroup)
                .orderByAsc(JointCommissionRate::getTierIndex)
        );
    }

    @Override
    @Transactional(rollbackFor = RuntimeException.class)
    public void saveCommissionRates(Long contractId, List<JointCommissionRateDTO> rates) {
        // 删除原有数据
        commissionRateMapper.delete(new LambdaQueryWrapper<JointCommissionRate>()
                .eq(JointCommissionRate::getContractId, contractId));
        // 新增数据
        if (rates != null && !rates.isEmpty()) {
            int rateGroup = 1;
            String currentRateName = null;
            for (JointCommissionRateDTO dto : rates) {
                JointCommissionRate entity = new JointCommissionRate();
                BeanUtils.copyProperties(dto, entity);
                entity.setContractId(contractId);
                // 按名称分组
                if (currentRateName == null || !currentRateName.equals(dto.getRateName())) {
                    currentRateName = dto.getRateName();
                    rateGroup++;
                }
                entity.setRateGroup(rateGroup);
                entity.setCreateTime(LocalDateTime.now());
                commissionRateMapper.insert(entity);
            }
        }
    }

    // ========== 费用管理操作 ==========

    @Override
    public List<JointPaymentFee> getPaymentFees(Long contractId) {
        return paymentFeeMapper.selectList(
            new LambdaQueryWrapper<JointPaymentFee>()
                .eq(JointPaymentFee::getContractId, contractId)
        );
    }

    @Override
    @Transactional(rollbackFor = RuntimeException.class)
    public void savePaymentFees(Long contractId, List<JointPaymentFeeDTO> fees) {
        // 删除原有数据
        paymentFeeMapper.delete(new LambdaQueryWrapper<JointPaymentFee>()
                .eq(JointPaymentFee::getContractId, contractId));
        // 新增数据
        if (fees != null && !fees.isEmpty()) {
            for (JointPaymentFeeDTO dto : fees) {
                JointPaymentFee entity = new JointPaymentFee();
                BeanUtils.copyProperties(dto, entity);
                entity.setContractId(contractId);
                entity.setCreateTime(LocalDateTime.now());
                paymentFeeMapper.insert(entity);
            }
        }
    }

    // ========== 工具方法 ==========

    /**
     * 获取合同铺位ID列表（内部方法）
     */
    private List<Long> getContractShopIds(Long contractId) {
        return getContractShops(contractId);
    }

    /**
     * 获取保底区段DTO列表
     */
    private List<JointGuaranteePeriodDTO> getGuaranteePeriodsDTOs(Long contractId) {
        List<JointGuaranteePeriod> periods = getGuaranteePeriods(contractId);
        List<JointGuaranteePeriodDTO> dtos = new ArrayList<>();
        for (JointGuaranteePeriod period : periods) {
            JointGuaranteePeriodDTO dto = new JointGuaranteePeriodDTO();
            BeanUtils.copyProperties(period, dto);
            // 反序列化 tiersJson → tiers 列表
            if (period.getTiersJson() != null && !period.getTiersJson().isEmpty()) {
                try {
                    dto.setTiers(JSON_MAPPER.readValue(period.getTiersJson(),
                            JSON_MAPPER.getTypeFactory().constructCollectionType(
                                    ArrayList.class, JointGuaranteePeriodDTO.TierItem.class)));
                } catch (JsonProcessingException e) {
                    log.warn("反序列化tiersJson失败: {}", e.getMessage());
                    dto.setTiers(new ArrayList<JointGuaranteePeriodDTO.TierItem>());
                }
            } else {
                dto.setTiers(new ArrayList<JointGuaranteePeriodDTO.TierItem>());
            }
            dtos.add(dto);
        }
        return dtos;
    }

    /**
     * 获取扣率DTO列表
     */
    private List<JointCommissionRateDTO> getCommissionRatesDTOs(Long contractId) {
        List<JointCommissionRate> rates = getCommissionRates(contractId);
        List<JointCommissionRateDTO> dtos = new ArrayList<>();
        for (JointCommissionRate rate : rates) {
            JointCommissionRateDTO dto = new JointCommissionRateDTO();
            BeanUtils.copyProperties(rate, dto);
            dtos.add(dto);
        }
        return dtos;
    }

    /**
     * 获取费用DTO列表
     */
    private List<JointPaymentFeeDTO> getPaymentFeeDTOs(Long contractId) {
        List<JointPaymentFee> fees = getPaymentFees(contractId);
        List<JointPaymentFeeDTO> dtos = new ArrayList<>();
        for (JointPaymentFee fee : fees) {
            JointPaymentFeeDTO dto = new JointPaymentFeeDTO();
            BeanUtils.copyProperties(fee, dto);
            dtos.add(dto);
        }
        return dtos;
    }

    private static final Map<String, String> JOINT_RULE_MAP = new HashMap<String, String>();
    static {
        JOINT_RULE_MAP.put("SHOP", "JOINT_CONTRACT_SHOP");
        JOINT_RULE_MAP.put("SHARED_SPACE", "JOINT_CONTRACT_SHARED_SPACE");
    }

    /**
     * 根据资产类型生成联营合同编号
     */
    private String generateContractNo(String assetType) {
        String ruleCode = JOINT_RULE_MAP.get(assetType);
        if (ruleCode == null) {
            ruleCode = "JOINT_CONTRACT_SHOP";
        }
        try {
            return codeRuleService.generateNextCode(ruleCode);
        } catch (Exception e) {
            log.warn("联营合同编码规则生成失败，降级为旧规则, assetType={}", assetType, e);
            return generateContractNoFallback();
        }
    }

    /**
     * 旧版合同编号生成（降级方案）
     */
    private String generateContractNoFallback() {
        String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        String random = String.format("%04d", new Random().nextInt(10000));
        return "JT" + timestamp + random;
    }

    /**
     * 转换为列表VO
     */
    private JointContractListVO convertToListVO(JointContract contract) {
        JointContractListVO vo = new JointContractListVO();
        BeanUtils.copyProperties(contract, vo);
        // 解析门店名称
        if (contract.getOrgId() != null) {
            SysOrganization org = organizationMapper.selectById(contract.getOrgId());
            if (org != null) {
                vo.setOrgName(org.getOrgName());
            }
        }
        // 解析品牌名称
        if (vo.getMainBrand() == null || vo.getMainBrand().isEmpty()) {
            vo.setMainBrand(resolveFirstBrandName(contract.getBrandIds()));
        }
        // 手动转换 createTime（LocalDateTime -> String）
        if (contract.getCreateTime() != null) {
            vo.setCreateTime(contract.getCreateTime().format(
                    java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
        }
        // 查询铺位关联（包含 shopId, shopCode, shopName）
        List<JointContractShop> shops = contractShopMapper.selectList(
                new LambdaQueryWrapper<JointContractShop>()
                        .eq(JointContractShop::getContractId, contract.getId())
                        .orderByAsc(JointContractShop::getCreateTime));
        if (shops != null && !shops.isEmpty()) {
            // shopCodes 显示铺位ID
            vo.setShopCodes(shops.stream()
                    .map(s -> String.valueOf(s.getShopId()))
                    .collect(Collectors.joining(",")));
            // shopNames 显示铺位名称
            String names = shops.stream()
                    .map(JointContractShop::getShopName)
                    .filter(name -> name != null && !name.isEmpty())
                    .collect(Collectors.joining(", "));
            vo.setShopNames(names.isEmpty() ? null : names);
        }
        return vo;
    }

    // ========== 续签/变更/终止 ==========

    @Override
    public Long renewContract(Long sourceId, JointContractDetailVO dto) {
        JointContract source = this.getById(sourceId);
        if (source == null) {
            throw new RuntimeException("源合同不存在");
        }
        if (!"EFFECTIVE".equals(source.getStatus()) && !"EXPIRED".equals(source.getStatus())) {
            throw new RuntimeException("只有生效中或已过期的合同可以续签");
        }
        dto.setContractType("RENEW");
        dto.setSourceContractId(sourceId);
        return createContract(dto);
    }

    @Override
    public Long changeContract(Long sourceId, JointContractDetailVO dto) {
        JointContract source = this.getById(sourceId);
        if (source == null) {
            throw new RuntimeException("源合同不存在");
        }
        if (!"EFFECTIVE".equals(source.getStatus())) {
            throw new RuntimeException("只有生效中的合同可以变更");
        }
        // 终止原合同
        source.setStatus("TERMINATED");
        source.setUpdateTime(LocalDateTime.now());
        this.updateById(source);
        // 创建新合同
        dto.setContractType("CHANGE");
        dto.setSourceContractId(sourceId);
        return createContract(dto);
    }

    @Override
    @Transactional(rollbackFor = RuntimeException.class)
    public void terminateContract(Long id, String reason) {
        JointContract contract = this.getById(id);
        if (contract == null) {
            throw new RuntimeException("合同不存在");
        }
        if (!"EFFECTIVE".equals(contract.getStatus())) {
            throw new RuntimeException("只有生效中的合同可以终止");
        }
        contract.setStatus("TERMINATED");
        contract.setRemark(reason);
        contract.setUpdateTime(LocalDateTime.now());
        this.updateById(contract);
    }

    // ========== JSON辅助方法 ==========

    /**
     * 从brandIds JSON中解析第一个品牌名称
     */
    private String resolveFirstBrandName(String brandIdsJson) {
        if (brandIdsJson == null || brandIdsJson.isEmpty()) return null;
        try {
            List<Long> ids = JSON_MAPPER.readValue(brandIdsJson,
                    JSON_MAPPER.getTypeFactory().constructCollectionType(ArrayList.class, Long.class));
            if (!ids.isEmpty()) {
                com.mallmanagesystem.entity.MerchantBrand brand = brandMapper.selectById(ids.get(0));
                return brand != null ? brand.getBrandName() : null;
            }
        } catch (Exception e) {
            log.warn("解析brandIds失败: {}", e.getMessage());
        }
        return null;
    }

    /**
     * List转JSON字符串
     */
    private String listToJson(List<?> list) {
        if (list == null || list.isEmpty()) {
            return null;
        }
        try {
            return JSON_MAPPER.writeValueAsString(list);
        } catch (JsonProcessingException e) {
            log.warn("JSON序列化失败: {}", e.getMessage());
            return null;
        }
    }

    /**
     * JSON字符串转List
     */
    private <T> List<T> parseJsonToList(String json, Class<T> clazz) {
        if (json == null || json.isEmpty()) {
            return new ArrayList<>();
        }
        try {
            return JSON_MAPPER.readValue(json, JSON_MAPPER.getTypeFactory()
                    .constructCollectionType(ArrayList.class, clazz));
        } catch (JsonProcessingException e) {
            log.warn("JSON反序列化失败: {}", e.getMessage());
            return new ArrayList<>();
        }
    }

    // ========== 保证金操作 ==========

    /**
     * 保存保证金
     */
    @Transactional(rollbackFor = RuntimeException.class)
    public void saveDeposits(Long contractId, List<JointContractDepositDTO> deposits) {
        if (deposits == null) return;
        depositMapper.delete(new LambdaQueryWrapper<JointContractDeposit>()
                .eq(JointContractDeposit::getContractId, contractId));
        for (JointContractDepositDTO dto : deposits) {
            JointContractDeposit entity = new JointContractDeposit();
            BeanUtils.copyProperties(dto, entity);
            entity.setContractId(contractId);
            entity.setCreateTime(LocalDateTime.now());
            depositMapper.insert(entity);
        }
    }

    /**
     * 获取保证金DTO列表
     */
    private List<JointContractDepositDTO> getDepositDTOs(Long contractId) {
        List<JointContractDeposit> list = depositMapper.selectList(
                new LambdaQueryWrapper<JointContractDeposit>()
                        .eq(JointContractDeposit::getContractId, contractId));
        List<JointContractDepositDTO> dtos = new ArrayList<>();
        for (JointContractDeposit entity : list) {
            JointContractDepositDTO dto = new JointContractDepositDTO();
            BeanUtils.copyProperties(entity, dto);
            dtos.add(dto);
        }
        return dtos;
    }

    // ========== 费用项目操作 ==========

    /**
     * 保存费用项目
     */
    @Transactional(rollbackFor = RuntimeException.class)
    public void saveFeeItems(Long contractId, List<JointContractFeeItemDTO> feeItems) {
        if (feeItems == null) return;
        feeItemMapper.delete(new LambdaQueryWrapper<JointContractFeeItem>()
                .eq(JointContractFeeItem::getContractId, contractId));
        for (JointContractFeeItemDTO dto : feeItems) {
            JointContractFeeItem entity = new JointContractFeeItem();
            BeanUtils.copyProperties(dto, entity);
            entity.setContractId(contractId);
            entity.setCreateTime(LocalDateTime.now());
            feeItemMapper.insert(entity);
        }
    }

    /**
     * 获取费用项目DTO列表
     */
    private List<JointContractFeeItemDTO> getFeeItemDTOs(Long contractId) {
        List<JointContractFeeItem> list = feeItemMapper.selectList(
                new LambdaQueryWrapper<JointContractFeeItem>()
                        .eq(JointContractFeeItem::getContractId, contractId));
        List<JointContractFeeItemDTO> dtos = new ArrayList<>();
        for (JointContractFeeItem entity : list) {
            JointContractFeeItemDTO dto = new JointContractFeeItemDTO();
            BeanUtils.copyProperties(entity, dto);
            dtos.add(dto);
        }
        return dtos;
    }

    /**
     * 根据categoryId和salesDeptId自动填充派生字段
     */
    private void fillDerivedFields(JointContract contract) {
        if (contract == null) return;

        // 从分类反推业态
        if (contract.getCategoryId() != null) {
            try {
                BaseBusinessType category = baseBusinessTypeMapper.selectById(contract.getCategoryId());
                if (category != null) {
                    contract.setCategoryName(category.getTypeName());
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
                SysDept dept = sysDeptMapper.selectById(contract.getSalesDeptId());
                if (dept != null) {
                    contract.setSalesDeptName(dept.getDeptName());
                }
            } catch (Exception e) {
                log.warn("填充销售部门名称失败, salesDeptId={}", contract.getSalesDeptId(), e);
            }
        }
    }
}
