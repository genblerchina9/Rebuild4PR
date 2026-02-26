package com.mallmanagesystem.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.mallmanagesystem.entity.ContractFeeItem;
import com.mallmanagesystem.mapper.ContractFeeItemMapper;
import com.mallmanagesystem.service.IContractFeeItemService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 合同分段费用项Service实现类
 *
 * @author system
 * @version 1.0.0
 * @since 2026-02-16
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ContractFeeItemServiceImpl extends ServiceImpl<ContractFeeItemMapper, ContractFeeItem> implements IContractFeeItemService {

    @Override
    public List<ContractFeeItem> getByContractId(Long contractId) {
        LambdaQueryWrapper<ContractFeeItem> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(ContractFeeItem::getContractId, contractId)
                .eq(ContractFeeItem::getDeleted, 0)
                .orderByAsc(ContractFeeItem::getSortOrder);
        return this.list(queryWrapper);
    }

    @Override
    public List<ContractFeeItem> getByPeriodId(Long periodId) {
        LambdaQueryWrapper<ContractFeeItem> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(ContractFeeItem::getPeriodId, periodId)
                .eq(ContractFeeItem::getDeleted, 0)
                .orderByAsc(ContractFeeItem::getSortOrder);
        return this.list(queryWrapper);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean batchSave(Long contractId, Long periodId, List<ContractFeeItem> feeItems) {
        if (contractId == null) {
            return false;
        }

        // 先物理删除旧的费用项配置（避免逻辑删除导致的潜在问题）
        if (periodId != null) {
            physicalDeleteByPeriodId(periodId);
        }

        if (feeItems == null || feeItems.isEmpty()) {
            return true;
        }

        // 设置合同ID和分段ID并保存
        for (int i = 0; i < feeItems.size(); i++) {
            ContractFeeItem feeItem = feeItems.get(i);
            feeItem.setId(null); // 清除ID，确保新增
            feeItem.setContractId(contractId);
            feeItem.setPeriodId(periodId);
            feeItem.setSortOrder(i);
            if (feeItem.getStatus() == null) {
                feeItem.setStatus(1);
            }
            if (feeItem.getDeleted() == null) {
                feeItem.setDeleted(0);
            }
        }

        return this.saveBatch(feeItems);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deleteByContractId(Long contractId) {
        LambdaQueryWrapper<ContractFeeItem> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(ContractFeeItem::getContractId, contractId);
        return this.remove(queryWrapper);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deleteByPeriodId(Long periodId) {
        LambdaQueryWrapper<ContractFeeItem> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(ContractFeeItem::getPeriodId, periodId);
        return this.remove(queryWrapper);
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
