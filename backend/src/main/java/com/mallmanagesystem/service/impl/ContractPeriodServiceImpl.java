package com.mallmanagesystem.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.mallmanagesystem.common.BusinessException;
import com.mallmanagesystem.entity.ContractFeeItem;
import com.mallmanagesystem.entity.ContractFreePeriod;
import com.mallmanagesystem.entity.ContractPeriod;
import com.mallmanagesystem.entity.ContractPeriodCommission;
import com.mallmanagesystem.mapper.ContractPeriodMapper;
import com.mallmanagesystem.service.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

/**
 * 合同分段Service实现类
 *
 * @author system
 * @version 1.0.0
 * @since 2026-02-16
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ContractPeriodServiceImpl extends ServiceImpl<ContractPeriodMapper, ContractPeriod> implements IContractPeriodService {

    private final IContractPeriodCommissionService commissionService;
    private final IContractFeeItemService feeItemService;
    private final IContractFreePeriodService freePeriodService;

    @Override
    public List<ContractPeriod> getPeriodsByContractId(Long contractId) {
        if (contractId == null) {
            return new ArrayList<>();
        }

        // 查询分段列表
        LambdaQueryWrapper<ContractPeriod> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(ContractPeriod::getContractId, contractId)
                .eq(ContractPeriod::getDeleted, 0)
                .orderByAsc(ContractPeriod::getPeriodIndex);
        List<ContractPeriod> periods = this.list(queryWrapper);

        // 填充子表数据
        for (ContractPeriod period : periods) {
            // 阶梯扣率
            period.setCommissionTiers(commissionService.getByPeriodId(period.getId()));
            // 费用项
            period.setFeeItems(feeItemService.getByPeriodId(period.getId()));
            // 免租段
            period.setFreePeriods(freePeriodService.getByPeriodId(period.getId()));
        }

        return periods;
    }

    @Override
    public ContractPeriod getPeriodById(Long id) {
        if (id == null) {
            throw BusinessException.badRequest("分段ID不能为空");
        }

        ContractPeriod period = this.getById(id);
        if (period == null || period.getDeleted() == 1) {
            throw BusinessException.notFound("分段不存在");
        }

        // 填充子表数据
        period.setCommissionTiers(commissionService.getByPeriodId(id));
        period.setFeeItems(feeItemService.getByPeriodId(id));
        period.setFreePeriods(freePeriodService.getByPeriodId(id));

        return period;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean batchSavePeriods(Long contractId, List<ContractPeriod> periods) {
        if (contractId == null) {
            throw BusinessException.badRequest("合同ID不能为空");
        }

        // 先删除旧的分段数据
        deleteByContractId(contractId);

        if (periods == null || periods.isEmpty()) {
            return true;
        }

        // 保存分段及子表数据
        for (int i = 0; i < periods.size(); i++) {
            ContractPeriod period = periods.get(i);
            period.setId(null); // 清除ID，确保新增
            period.setContractId(contractId);
            period.setPeriodIndex(i + 1);
            if (period.getStatus() == null) {
                period.setStatus(1);
            }
            if (period.getDeleted() == null) {
                period.setDeleted(0);
            }

            // 保存分段
            this.save(period);

            // 保存阶梯扣率
            if (period.getCommissionTiers() != null && !period.getCommissionTiers().isEmpty()) {
                commissionService.batchSave(period.getId(), period.getCommissionTiers());
            }

            // 保存费用项
            if (period.getFeeItems() != null && !period.getFeeItems().isEmpty()) {
                feeItemService.batchSave(contractId, period.getId(), period.getFeeItems());
            }

            // 保存免租段
            if (period.getFreePeriods() != null && !period.getFreePeriods().isEmpty()) {
                freePeriodService.batchSave(contractId, period.getId(), period.getFreePeriods());
            }
        }

        return true;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean createPeriod(ContractPeriod period) {
        if (period.getContractId() == null) {
            throw BusinessException.badRequest("合同ID不能为空");
        }

        // 设置序号
        if (period.getPeriodIndex() == null) {
            LambdaQueryWrapper<ContractPeriod> queryWrapper = new LambdaQueryWrapper<>();
            queryWrapper.eq(ContractPeriod::getContractId, period.getContractId())
                    .eq(ContractPeriod::getDeleted, 0);
            long count = this.count(queryWrapper);
            period.setPeriodIndex((int) count + 1);
        }

        if (period.getStatus() == null) {
            period.setStatus(1);
        }
        if (period.getDeleted() == null) {
            period.setDeleted(0);
        }

        boolean result = this.save(period);

        // 保存子表数据
        if (result) {
            if (period.getCommissionTiers() != null && !period.getCommissionTiers().isEmpty()) {
                commissionService.batchSave(period.getId(), period.getCommissionTiers());
            }
            if (period.getFeeItems() != null && !period.getFeeItems().isEmpty()) {
                feeItemService.batchSave(period.getContractId(), period.getId(), period.getFeeItems());
            }
            if (period.getFreePeriods() != null && !period.getFreePeriods().isEmpty()) {
                freePeriodService.batchSave(period.getContractId(), period.getId(), period.getFreePeriods());
            }
        }

        return result;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean updatePeriod(ContractPeriod period) {
        if (period.getId() == null) {
            throw BusinessException.badRequest("分段ID不能为空");
        }

        ContractPeriod existing = this.getById(period.getId());
        if (existing == null || existing.getDeleted() == 1) {
            throw BusinessException.notFound("分段不存在");
        }

        boolean result = this.updateById(period);

        // 更新子表数据
        if (result) {
            if (period.getCommissionTiers() != null) {
                commissionService.batchSave(period.getId(), period.getCommissionTiers());
            }
            if (period.getFeeItems() != null) {
                feeItemService.batchSave(period.getContractId(), period.getId(), period.getFeeItems());
            }
            if (period.getFreePeriods() != null) {
                freePeriodService.batchSave(period.getContractId(), period.getId(), period.getFreePeriods());
            }
        }

        return result;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deletePeriod(Long id) {
        if (id == null) {
            throw BusinessException.badRequest("分段ID不能为空");
        }

        // 删除子表数据
        commissionService.deleteByPeriodId(id);
        feeItemService.deleteByPeriodId(id);
        freePeriodService.deleteByPeriodId(id);

        // 删除分段
        return this.removeById(id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deleteByContractId(Long contractId) {
        if (contractId == null) {
            return false;
        }

        // 获取所有分段（包括已逻辑删除的，用于物理删除子表）
        LambdaQueryWrapper<ContractPeriod> allQuery = new LambdaQueryWrapper<>();
        allQuery.eq(ContractPeriod::getContractId, contractId);
        List<ContractPeriod> allPeriods = baseMapper.selectList(allQuery);

        // 删除子表数据（物理删除）
        feeItemService.physicalDeleteByContractId(contractId);
        freePeriodService.physicalDeleteByContractId(contractId);

        // 删除阶梯扣率
        for (ContractPeriod period : allPeriods) {
            commissionService.physicalDeleteByPeriodId(period.getId());
        }

        // 物理删除分段（绕过逻辑删除，解决唯一键冲突）
        int deleted = baseMapper.physicalDeleteByContractId(contractId);
        return deleted >= 0;
    }

    @Override
    public List<ContractPeriod> autoSplitByNaturalYear(Long contractId, LocalDate startDate, LocalDate endDate) {
        if (startDate == null || endDate == null) {
            throw BusinessException.badRequest("开始日期和结束日期不能为空");
        }

        List<ContractPeriod> periods = new ArrayList<>();
        int index = 1;

        LocalDate currentStart = startDate;
        while (currentStart.isBefore(endDate) || currentStart.isEqual(endDate)) {
            // 计算当前自然年的结束日期
            LocalDate yearEnd = LocalDate.of(currentStart.getYear(), 12, 31);
            LocalDate currentEnd = yearEnd.isBefore(endDate) ? yearEnd : endDate;

            ContractPeriod period = new ContractPeriod();
            period.setContractId(contractId);
            period.setPeriodIndex(index);
            period.setPeriodName("第" + index + "年度");
            period.setStartDate(currentStart);
            period.setEndDate(currentEnd);
            period.setIncreaseType("NONE");
            period.setStatus(1);
            period.setDeleted(0);

            periods.add(period);

            // 移动到下一年
            currentStart = yearEnd.plusDays(1);
            index++;
        }

        return periods;
    }

    @Override
    public List<ContractPeriod> autoSplitByContractYear(Long contractId, LocalDate startDate, LocalDate endDate) {
        if (startDate == null || endDate == null) {
            throw BusinessException.badRequest("开始日期和结束日期不能为空");
        }

        List<ContractPeriod> periods = new ArrayList<>();
        int index = 1;

        LocalDate currentStart = startDate;
        while (currentStart.isBefore(endDate) || currentStart.isEqual(endDate)) {
            // 计算当前合同年的结束日期（满一年）
            LocalDate yearEnd = currentStart.plusYears(1).minusDays(1);
            LocalDate currentEnd = yearEnd.isBefore(endDate) ? yearEnd : endDate;

            ContractPeriod period = new ContractPeriod();
            period.setContractId(contractId);
            period.setPeriodIndex(index);
            period.setPeriodName("第" + index + "年度");
            period.setStartDate(currentStart);
            period.setEndDate(currentEnd);
            period.setIncreaseType("NONE");
            period.setStatus(1);
            period.setDeleted(0);

            periods.add(period);

            // 移动到下一年
            currentStart = yearEnd.plusDays(1);
            index++;
        }

        return periods;
    }
}
