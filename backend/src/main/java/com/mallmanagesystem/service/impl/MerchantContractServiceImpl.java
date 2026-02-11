package com.mallmanagesystem.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.mallmanagesystem.common.BusinessException;
import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.entity.MerchantContract;
import com.mallmanagesystem.entity.MerchantIntention;
import com.mallmanagesystem.mapper.MerchantContractMapper;
import com.mallmanagesystem.mapper.MerchantIntentionMapper;
import com.mallmanagesystem.service.IMerchantContractService;
import com.mallmanagesystem.vo.ContractDetailVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.List;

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

    @Override
    public PageResult<ContractDetailVO> getContractPage(Integer page, Integer size, String keyword,
                                                         String contractStatus, Long merchantId) {
        try {
            long offset = (long) (page - 1) * size;
            List<ContractDetailVO> records = merchantContractMapper.selectContractPage(
                    keyword, contractStatus, merchantId, offset, size);
            long total = merchantContractMapper.selectContractCount(keyword, contractStatus, merchantId);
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
                contract.setContractNo(generateContractNo());
            }

            // 防止编号冲突
            if (merchantContractMapper.checkContractNoExists(contract.getContractNo(), null) > 0) {
                contract.setContractNo(generateContractNo());
            }

            // 设置默认值
            if (contract.getStatus() == null) {
                contract.setStatus(1);
            }
            if (!StringUtils.hasText(contract.getContractStatus())) {
                contract.setContractStatus("DRAFT");
            }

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
            // 逻辑删除（使用removeById，MyBatis-Plus会自动处理逻辑删除字段）
            return this.removeById(id);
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

            // 2. 字段映射：意向 → 合同
            MerchantContract contract = new MerchantContract();
            contract.setContractNo(generateContractNo());
            contract.setMerchantId(intention.getMerchantId());
            contract.setAssetId(intention.getAssetId());
            contract.setBrandId(intention.getBrandId());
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

            // 4. 更新意向状态为已转合同
            intention.setIntentionStatus("CONVERTED");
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

    /**
     * 生成合同编号 HT-yyyyMMdd-序号
     */
    private String generateContractNo() {
        String dateStr = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        String prefix = "HT-" + dateStr + "-";

        // 查询当日最大序号
        LambdaQueryWrapper<MerchantContract> wrapper = new LambdaQueryWrapper<>();
        wrapper.likeRight(MerchantContract::getContractNo, prefix)
                .eq(MerchantContract::getDeleted, 0)
                .orderByDesc(MerchantContract::getContractNo)
                .last("LIMIT 1");

        MerchantContract latest = this.getOne(wrapper, false);
        int seq = 1;
        if (latest != null && latest.getContractNo() != null) {
            try {
                String seqStr = latest.getContractNo().substring(prefix.length());
                seq = Integer.parseInt(seqStr) + 1;
            } catch (Exception ignored) {
            }
        }

        return prefix + String.format("%04d", seq);
    }

    /**
     * 校验状态流转是否合法
     * DRAFT → PENDING → ACTIVE → EXPIRED/TERMINATED
     */
    private void validateStatusTransition(String currentStatus, String targetStatus) {
        List<String> validTransitions;
        switch (currentStatus) {
            case "DRAFT":
                validTransitions = Arrays.asList("PENDING", "ACTIVE");
                break;
            case "PENDING":
                validTransitions = Arrays.asList("ACTIVE", "DRAFT");
                break;
            case "ACTIVE":
                validTransitions = Arrays.asList("EXPIRED", "TERMINATED");
                break;
            default:
                throw BusinessException.badRequest("当前状态不允许变更: " + currentStatus);
        }

        if (!validTransitions.contains(targetStatus)) {
            throw BusinessException.badRequest(
                    String.format("状态不允许从 %s 变更为 %s", currentStatus, targetStatus));
        }
    }
}
