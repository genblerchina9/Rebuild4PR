package com.mallmanagesystem.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.mallmanagesystem.entity.ContractMonthlyFee;
import com.mallmanagesystem.entity.MerchantRenovation;
import com.mallmanagesystem.entity.RenovationFee;
import com.mallmanagesystem.mapper.ContractMonthlyFeeMapper;
import com.mallmanagesystem.mapper.MerchantRenovationMapper;
import com.mallmanagesystem.mapper.RenovationFeeMapper;
import com.mallmanagesystem.service.IRenovationFeeService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * 装修费用记录服务实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RenovationFeeServiceImpl extends ServiceImpl<RenovationFeeMapper, RenovationFee>
        implements IRenovationFeeService {

    private final RenovationFeeMapper renovationFeeMapper;
    private final ContractMonthlyFeeMapper contractMonthlyFeeMapper;
    private final MerchantRenovationMapper merchantRenovationMapper;

    /** 已收款的状态，不可被清理 */
    private static final List<String> PAID_STATUSES = Arrays.asList("PAID", "PARTIAL");

    @Override
    public List<RenovationFee> getByRenovationId(Long renovationId) {
        return renovationFeeMapper.selectByRenovationId(renovationId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void saveOrUpdateFees(Long renovationId, List<RenovationFee> fees) {
        // 逻辑删除旧记录
        LambdaQueryWrapper<RenovationFee> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(RenovationFee::getRenovationId, renovationId)
                .eq(RenovationFee::getDeleted, 0);
        List<RenovationFee> existing = this.list(wrapper);
        for (RenovationFee old : existing) {
            old.setDeleted(1);
            this.updateById(old);
        }

        // 新增传入的费用记录
        if (fees != null && !fees.isEmpty()) {
            for (int i = 0; i < fees.size(); i++) {
                RenovationFee fee = fees.get(i);
                fee.setId(null); // 强制新建
                fee.setRenovationId(renovationId);
                fee.setSortOrder(i);
                fee.setDeleted(0);
            }
            this.saveBatch(fees);
        }

        // 同步到月度费用录入
        syncToMonthlyFee(renovationId, fees);

        log.info("更新装修费用记录成功, renovationId={}, count={}", renovationId, fees != null ? fees.size() : 0);
    }

    /**
     * 将装修费用同步到 contract_monthly_fee（DRAFT状态）
     * 安全机制：已收款（PAID/PARTIAL）的月度费用不会被清理
     */
    private void syncToMonthlyFee(Long renovationId, List<RenovationFee> fees) {
        // 1. 查询关联的开业筹备记录，获取 contractId
        MerchantRenovation renovation = merchantRenovationMapper.selectById(renovationId);
        if (renovation == null || renovation.getContractId() == null) {
            log.warn("装修记录不存在或无关联合同, renovationId={}, 跳过费用同步", renovationId);
            return;
        }
        Long contractId = renovation.getContractId();

        // 2. 软删除旧的 RENOVATION 来源的月度费用（跳过已收款的）
        LambdaQueryWrapper<ContractMonthlyFee> cmfWrapper = new LambdaQueryWrapper<>();
        cmfWrapper.eq(ContractMonthlyFee::getRenovationId, renovationId)
                .eq(ContractMonthlyFee::getFeeSource, "RENOVATION")
                .eq(ContractMonthlyFee::getDeleted, 0)
                .notIn(ContractMonthlyFee::getStatus, PAID_STATUSES);
        List<ContractMonthlyFee> oldCmfList = contractMonthlyFeeMapper.selectList(cmfWrapper);
        for (ContractMonthlyFee oldCmf : oldCmfList) {
            oldCmf.setDeleted(1);
            contractMonthlyFeeMapper.updateById(oldCmf);
        }
        if (!oldCmfList.isEmpty()) {
            log.info("清理旧RENOVATION月度费用 {} 条 (跳过已收款), renovationId={}", oldCmfList.size(), renovationId);
        }

        // 3. 为每条装修费用创建 DRAFT 状态的月度费用
        if (fees == null || fees.isEmpty()) {
            return;
        }
        String currentYearMonth = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM"));
        List<ContractMonthlyFee> newCmfList = new ArrayList<>();
        for (RenovationFee fee : fees) {
            ContractMonthlyFee cmf = new ContractMonthlyFee();
            cmf.setContractId(contractId);
            cmf.setRenovationId(renovationId);
            cmf.setFeeSource("RENOVATION");
            cmf.setFeeType("NORMAL");
            cmf.setFeeItemId(fee.getFeeItemId());
            cmf.setFeeItemName(fee.getFeeName());
            cmf.setOriginalAmount(fee.getAmount());
            cmf.setActualAmount(fee.getAmount());
            cmf.setIsRefundable(fee.getIsRefundable());
            cmf.setYearMonth(currentYearMonth);
            cmf.setStatus("DRAFT");
            cmf.setRemark(fee.getRemark());
            cmf.setDeleted(0);
            newCmfList.add(cmf);
        }

        for (ContractMonthlyFee cmf : newCmfList) {
            contractMonthlyFeeMapper.insert(cmf);
        }
        log.info("同步装修费用到月度费用 {} 条, renovationId={}, contractId={}", newCmfList.size(), renovationId, contractId);
    }
}
