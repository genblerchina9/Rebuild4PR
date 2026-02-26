package com.mallmanagesystem.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.mallmanagesystem.entity.ContractFreePeriod;
import com.mallmanagesystem.mapper.ContractFreePeriodMapper;
import com.mallmanagesystem.service.IContractFreePeriodService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;

/**
 * 合同分段免租段Service实现类
 *
 * @author system
 * @version 1.0.0
 * @since 2026-02-16
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ContractFreePeriodServiceImpl extends ServiceImpl<ContractFreePeriodMapper, ContractFreePeriod> implements IContractFreePeriodService {

    @Override
    public List<ContractFreePeriod> getByContractId(Long contractId) {
        LambdaQueryWrapper<ContractFreePeriod> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(ContractFreePeriod::getContractId, contractId)
                .eq(ContractFreePeriod::getDeleted, 0)
                .orderByAsc(ContractFreePeriod::getSortOrder);
        return this.list(queryWrapper);
    }

    @Override
    public List<ContractFreePeriod> getByPeriodId(Long periodId) {
        LambdaQueryWrapper<ContractFreePeriod> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(ContractFreePeriod::getPeriodId, periodId)
                .eq(ContractFreePeriod::getDeleted, 0)
                .orderByAsc(ContractFreePeriod::getSortOrder);
        return this.list(queryWrapper);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean batchSave(Long contractId, Long periodId, List<ContractFreePeriod> freePeriods) {
        if (contractId == null) {
            return false;
        }

        // 先物理删除旧的免租段配置（避免逻辑删除导致的潜在问题）
        if (periodId != null) {
            physicalDeleteByPeriodId(periodId);
        }

        if (freePeriods == null || freePeriods.isEmpty()) {
            return true;
        }

        // 设置合同ID和分段ID并保存
        for (int i = 0; i < freePeriods.size(); i++) {
            ContractFreePeriod freePeriod = freePeriods.get(i);
            freePeriod.setId(null); // 清除ID，确保新增
            freePeriod.setContractId(contractId);
            freePeriod.setPeriodId(periodId);
            freePeriod.setSortOrder(i);
            // 计算免租天数
            if (freePeriod.getStartDate() != null && freePeriod.getEndDate() != null) {
                freePeriod.setFreeDays(calculateFreeDays(freePeriod.getStartDate(), freePeriod.getEndDate()));
            }
            if (freePeriod.getStatus() == null) {
                freePeriod.setStatus(1);
            }
            if (freePeriod.getDeleted() == null) {
                freePeriod.setDeleted(0);
            }
        }

        return this.saveBatch(freePeriods);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deleteByContractId(Long contractId) {
        LambdaQueryWrapper<ContractFreePeriod> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(ContractFreePeriod::getContractId, contractId);
        return this.remove(queryWrapper);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deleteByPeriodId(Long periodId) {
        LambdaQueryWrapper<ContractFreePeriod> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(ContractFreePeriod::getPeriodId, periodId);
        return this.remove(queryWrapper);
    }

    @Override
    public int calculateFreeDays(LocalDate startDate, LocalDate endDate) {
        if (startDate == null || endDate == null) {
            return 0;
        }
        if (endDate.isBefore(startDate)) {
            return 0;
        }
        return (int) ChronoUnit.DAYS.between(startDate, endDate) + 1;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean physicalDeleteByContractId(Long contractId) {
        if (contractId == null) {
            return false;
        }
        int deleted = baseMapper.physicalDeleteByContractId(contractId);
        return deleted >= 0;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean physicalDeleteByPeriodId(Long periodId) {
        if (periodId == null) {
            return false;
        }
        int deleted = baseMapper.physicalDeleteByPeriodId(periodId);
        return deleted >= 0;
    }
}
