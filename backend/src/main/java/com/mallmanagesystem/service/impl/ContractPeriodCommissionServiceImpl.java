package com.mallmanagesystem.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.mallmanagesystem.entity.ContractPeriodCommission;
import com.mallmanagesystem.mapper.ContractPeriodCommissionMapper;
import com.mallmanagesystem.service.IContractPeriodCommissionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 合同分段阶梯扣率Service实现类
 *
 * @author system
 * @version 1.0.0
 * @since 2026-02-16
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ContractPeriodCommissionServiceImpl extends ServiceImpl<ContractPeriodCommissionMapper, ContractPeriodCommission> implements IContractPeriodCommissionService {

    @Override
    public List<ContractPeriodCommission> getByPeriodId(Long periodId) {
        LambdaQueryWrapper<ContractPeriodCommission> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(ContractPeriodCommission::getPeriodId, periodId)
                .orderByAsc(ContractPeriodCommission::getTierIndex);
        return this.list(queryWrapper);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean batchSave(Long periodId, List<ContractPeriodCommission> tiers) {
        if (periodId == null) {
            return false;
        }

        // 先物理删除旧的扣率配置（避免唯一键冲突：uk_period_tier）
        physicalDeleteByPeriodId(periodId);

        if (tiers == null || tiers.isEmpty()) {
            return true;
        }

        // 设置分段ID并保存
        for (int i = 0; i < tiers.size(); i++) {
            ContractPeriodCommission tier = tiers.get(i);
            tier.setId(null); // 清除ID，确保新增
            tier.setPeriodId(periodId);
            tier.setTierIndex(i + 1);
            tier.setSortOrder(i);
        }

        return this.saveBatch(tiers);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deleteByPeriodId(Long periodId) {
        LambdaQueryWrapper<ContractPeriodCommission> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(ContractPeriodCommission::getPeriodId, periodId);
        return this.remove(queryWrapper);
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
