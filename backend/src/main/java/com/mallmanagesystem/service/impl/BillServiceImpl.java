package com.mallmanagesystem.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.mallmanagesystem.common.BusinessException;
import com.mallmanagesystem.dto.ManualFeeDTO;
import com.mallmanagesystem.dto.BatchFeeDTO;
import com.mallmanagesystem.dto.FeeImportDTO;
import com.mallmanagesystem.entity.*;
import com.mallmanagesystem.mapper.BillMapper;
import com.mallmanagesystem.mapper.BaseFeeItemCompanyMapper;
import com.mallmanagesystem.mapper.SysSignCompanyMapper;
import com.mallmanagesystem.mapper.MerchantBrandMapper;
import com.mallmanagesystem.service.*;
import com.mallmanagesystem.service.IMerchantContractService;
import com.mallmanagesystem.joint.service.IJointContractService;
import com.mallmanagesystem.joint.entity.JointContract;
import com.mallmanagesystem.util.DataScopeHelper;
import com.mallmanagesystem.voucher.core.model.VoucherDraftParams;
import com.mallmanagesystem.voucher.core.model.VoucherEventType;
import com.mallmanagesystem.voucher.core.service.VoucherDraftHelper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 合同月度费用分解Service实现类
 *
 * @author system
 * @version 1.0.0
 * @since 2026-02-16
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class BillServiceImpl extends ServiceImpl<BillMapper, Bill> implements IBillService {

    private final IContractPeriodService periodService;
    private final IContractFeeItemService feeItemService;
    private final IContractFreePeriodService freePeriodService;
    private final IMerchantContractService merchantContractService;
    private final MerchantBrandMapper merchantBrandMapper;
    private final BaseFeeItemCompanyMapper baseFeeItemCompanyMapper;
    private final SysSignCompanyMapper sysSignCompanyMapper;
    private final DataScopeHelper dataScopeHelper;
    private final IBasePaymentMethodService basePaymentMethodService;
    private final VoucherDraftHelper voucherDraftHelper;
    private final IJointContractService jointContractService;

    @Override
    public List<Bill> getByContractId(Long contractId) {
        LambdaQueryWrapper<Bill> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(Bill::getContractId, contractId)
                .eq(Bill::getDeleted, 0)
                .orderByAsc(Bill::getYearMonth)
                .orderByAsc(Bill::getPeriodNum);
        return this.list(queryWrapper);
    }

    @Override
    public List<Bill> getByContractIdAndMonth(Long contractId, String yearMonth) {
        LambdaQueryWrapper<Bill> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(Bill::getContractId, contractId)
                .eq(Bill::getYearMonth, yearMonth)
                .eq(Bill::getDeleted, 0)
                .orderByAsc(Bill::getFeeItemId);
        return this.list(queryWrapper);
    }

    @Override
    public List<Bill> getByContractIdAndPeriodNum(Long contractId, Integer periodNum) {
        LambdaQueryWrapper<Bill> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(Bill::getContractId, contractId)
                .eq(Bill::getPeriodNum, periodNum)
                .eq(Bill::getDeleted, 0)
                .orderByAsc(Bill::getYearMonth);
        return this.list(queryWrapper);
    }

    @Override
    public List<Bill> getByPeriodId(Long periodId) {
        LambdaQueryWrapper<Bill> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(Bill::getPeriodId, periodId)
                .eq(Bill::getDeleted, 0)
                .orderByAsc(Bill::getYearMonth);
        return this.list(queryWrapper);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean generateMonthlyFee(Long contractId) {
        return generateMonthlyFee(contractId, null);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean generateMonthlyFee(Long contractId, LocalDate startDate) {
        if (contractId == null) {
            throw BusinessException.badRequest("合同ID不能为空");
        }

        // 删除旧的分解数据：全量模式删全部，范围模式只删生效日及之后
        if (startDate == null) {
            deleteByContractId(contractId);
        } else {
            deleteBillsAfterDate(contractId, startDate);
        }

        // 获取合同信息，取得租赁面积
        MerchantContract contract = merchantContractService.getById(contractId);
        if (contract == null) {
            throw BusinessException.notFound("合同不存在");
        }
        BigDecimal leaseArea = contract.getLeaseArea() != null ? contract.getLeaseArea() : BigDecimal.ONE;
        if (leaseArea.compareTo(BigDecimal.ZERO) <= 0) {
            leaseArea = BigDecimal.ONE;
            log.warn("合同{}租赁面积为空或无效，使用默认值1", contractId);
        }

        // 获取分段配置
        List<ContractPeriod> periods = periodService.getPeriodsByContractId(contractId);
        if (periods == null || periods.isEmpty()) {
            log.warn("合同{}没有分段配置，无法生成月度费用", contractId);
            return true;
        }

        // 读取分解方式
        String splitType = contract.getSplitType() != null ? contract.getSplitType() : "NATURAL_YEAR";
        LocalDate contractStart = contract.getContractStart();

        // 预加载销售额缓存（消除N+1查询）
        Map<String, BigDecimal> salesCache = new HashMap<>();
        boolean needsSales = false;
        for (ContractPeriod p : periods) {
            if (p.getRentCalcType() != null && !"FIXED".equals(p.getRentCalcType())) {
                needsSales = true;
                break;
            }
        }
        if (needsSales) {
            salesCache = salesReportService.getApprovedSalesTotalMap(contractId);
        }

        List<Bill> monthlyFees = new ArrayList<>();
        int globalPeriodNum = 0;
        int crossPeriodMonthCount = 0; // 跨分段累计月份计数器，确保付款周期跨分段连续

        // 【P3重构】累计递增倍数，用于多段复利
        BigDecimal cumulativeIncreaseRate = BigDecimal.ONE;
        // 累计固定金额递增（FIXED方式的递增只影响后续分段）
        BigDecimal cumulativeFixedIncrease = BigDecimal.ZERO;

        for (int periodIndex = 0; periodIndex < periods.size(); periodIndex++) {
            ContractPeriod period = periods.get(periodIndex);

            // 获取该分段的费用项
            List<ContractFeeItem> feeItems = period.getFeeItems();
            if (feeItems == null || feeItems.isEmpty()) {
                feeItems = feeItemService.getByPeriodId(period.getId());
            }

            // 获取该分段的免租段
            List<ContractFreePeriod> freePeriods = period.getFreePeriods();
            if (freePeriods == null) {
                freePeriods = freePeriodService.getByPeriodId(period.getId());
            }

            // 计算付款周期（期数）
            String paymentCycle = period.getPaymentCycle();
            int cycleMonths = getCycleMonths(period);

            log.info("合同{}分段{}: 累计递增倍数(进入本段前)={}, 分解方式={}",
                    contractId, periodIndex + 1, cumulativeIncreaseRate, splitType);

            // 生成分段时间范围内的月度费用
            LocalDate currentDate = period.getStartDate();
            LocalDate endDate = period.getEndDate();

            // 出单日跟踪：非月付时，同一期内所有月份共享同一个出单日
            LocalDate cycleBillDate = null;
            LocalDate cycleDueDate = null;

            if ("CONTRACT_YEAR".equals(splitType) && contractStart != null) {
                // ========== 合同年模式 ==========
                int anchorDay = contractStart.getDayOfMonth();

                while (!currentDate.isAfter(endDate)) {
                    // 合同月起止
                    LocalDate monthStart = currentDate;
                    // 下一个锚点日
                    YearMonth nextYm = YearMonth.from(currentDate).plusMonths(1);
                    LocalDate nextAnchor = resolveAnchorDay(anchorDay, nextYm);
                    LocalDate monthEnd = nextAnchor.minusDays(1);
                    // 如果超出期段结束日，截断
                    if (monthEnd.isAfter(endDate)) {
                        monthEnd = endDate;
                    }

                    // 合同年模式：每月算整月，不折算
                    int daysInMonth = (int) ChronoUnit.DAYS.between(monthStart, monthEnd) + 1;
                    int actualDays = daysInMonth;

                    YearMonth yearMonth = YearMonth.from(monthStart);

                    // 计算期数 + 出单日（仅在付款周期首月重新计算）
                    if (cycleMonths > 0 && crossPeriodMonthCount % cycleMonths == 0) {
                        globalPeriodNum++;
                        cycleBillDate = calculateBillDate(period, yearMonth);
                        cycleDueDate = calculateDueDate(period, cycleBillDate);
                    }
                    crossPeriodMonthCount++;

                    // 检查是否在免租期内
                    ContractFreePeriod freePeriod = findFreePeriod(freePeriods, monthStart, monthStart);

                    // 生成费用（范围模式下跳过生效日前的月份，但期数与递增累积照常计算）
                    if (startDate == null || !monthStart.isBefore(startDate)) {
                        generateMonthFees(contractId, period, feeItems, freePeriods, freePeriod,
                                leaseArea, cumulativeIncreaseRate, cumulativeFixedIncrease, globalPeriodNum,
                                monthStart, monthEnd, yearMonth,
                                daysInMonth, actualDays, cycleBillDate, cycleDueDate,
                                salesCache, monthlyFees);
                    }

                    // 跳到下一个合同月
                    currentDate = monthEnd.plusDays(1);
                }
            } else {
                // ========== 自然年模式 ==========
                while (!currentDate.isAfter(endDate)) {
                    YearMonth yearMonth = YearMonth.from(currentDate);
                    LocalDate monthStart = yearMonth.atDay(1);
                    LocalDate monthEnd = yearMonth.atEndOfMonth();

                    // 计算当月实际计费天数
                    int daysInMonth = yearMonth.lengthOfMonth();
                    int actualDays = calculateActualDays(currentDate, endDate, monthStart, monthEnd);

                    // 计算月度起止日期
                    LocalDate actualMonthStart = currentDate.isAfter(monthStart) ? currentDate : monthStart;
                    LocalDate actualMonthEnd = endDate.isBefore(monthEnd) ? endDate : monthEnd;

                    // 计算期数 + 出单日（仅在付款周期首月重新计算）
                    if (cycleMonths > 0 && crossPeriodMonthCount % cycleMonths == 0) {
                        globalPeriodNum++;
                        cycleBillDate = calculateBillDate(period, yearMonth);
                        cycleDueDate = calculateDueDate(period, cycleBillDate);
                    }
                    crossPeriodMonthCount++;

                    // 检查是否在免租期内
                    ContractFreePeriod freePeriod = findFreePeriod(freePeriods, currentDate, currentDate);

                    // 生成费用（范围模式下跳过生效日前的月份，但期数与递增累积照常计算）
                    if (startDate == null || !actualMonthStart.isBefore(startDate)) {
                        generateMonthFees(contractId, period, feeItems, freePeriods, freePeriod,
                                leaseArea, cumulativeIncreaseRate, cumulativeFixedIncrease, globalPeriodNum,
                                actualMonthStart, actualMonthEnd, yearMonth,
                                daysInMonth, actualDays, cycleBillDate, cycleDueDate,
                                salesCache, monthlyFees);
                    }

                    // 移动到下个月
                    currentDate = currentDate.plusMonths(1).withDayOfMonth(1);
                }
            }

            // 【修复】递增累积移到月份循环之后：本分段的递增配置只影响后续分段
            BigDecimal periodIncreaseRate = calculatePeriodIncreaseRate(period);
            cumulativeIncreaseRate = cumulativeIncreaseRate.multiply(periodIncreaseRate);

            // FIXED 递增累积：本段设置的固定金额递增只影响后续分段
            if ("FIXED".equals(period.getIncreaseType()) && period.getIncreaseValue() != null
                    && period.getIncreaseValue().compareTo(BigDecimal.ZERO) > 0) {
                cumulativeFixedIncrease = cumulativeFixedIncrease.add(period.getIncreaseValue());
            }

            log.info("合同{}分段{}: 本段递增倍数={}, 累计递增倍数={}, 累计固定递增={}",
                    contractId, periodIndex + 1, periodIncreaseRate, cumulativeIncreaseRate, cumulativeFixedIncrease);
        }

        // 批量保存
        if (!monthlyFees.isEmpty()) {
            return this.saveBatch(monthlyFees);
        }

        return true;
    }

    /**
     * 计算固定租金金额（原 calculateRentAmount，仅处理 rentUnit 的固定计算）
     */
    private BigDecimal calculateFixedRent(ContractPeriod period, int daysInMonth, int actualDays, BigDecimal leaseArea) {
        BigDecimal rentStandard = period.getRentStandard();
        if (rentStandard == null || rentStandard.compareTo(BigDecimal.ZERO) <= 0) {
            return BigDecimal.ZERO;
        }

        String rentUnit = period.getRentUnit();
        if (rentUnit == null) {
            rentUnit = "SQM_MONTHLY";
        }

        BigDecimal area = leaseArea != null && leaseArea.compareTo(BigDecimal.ZERO) > 0 ? leaseArea : BigDecimal.ONE;
        BigDecimal amount;

        switch (rentUnit) {
            case "SQM_MONTHLY":
                // 每月每平米 * 面积，非整月按天折算
                amount = rentStandard.multiply(area);
                if (actualDays < daysInMonth) {
                    amount = amount.divide(BigDecimal.valueOf(daysInMonth), 4, RoundingMode.HALF_UP)
                            .multiply(BigDecimal.valueOf(actualDays));
                }
                break;
            case "SQM_DAILY":
                // 每天每平米 * 面积 * 实际天数
                amount = rentStandard.multiply(area).multiply(BigDecimal.valueOf(actualDays));
                break;
            case "YEARLY":
                // 年租金，按天折算
                amount = rentStandard.divide(BigDecimal.valueOf(365), 4, RoundingMode.HALF_UP)
                        .multiply(BigDecimal.valueOf(actualDays));
                break;
            case "MONTHLY":
            default:
                // 月固定，非整月按天折算
                amount = rentStandard;
                if (actualDays < daysInMonth) {
                    amount = rentStandard.divide(BigDecimal.valueOf(daysInMonth), 4, RoundingMode.HALF_UP)
                            .multiply(BigDecimal.valueOf(actualDays));
                }
                break;
        }

        return amount.setScale(2, RoundingMode.HALF_UP);
    }

    /**
     * 根据 rentCalcType 计算并设置租金金额（支持扣点租金）
     */
    private void calculateAndSetRentAmount(
            Bill rentFee, ContractPeriod period,
            Long contractId, int daysInMonth, int actualDays,
            BigDecimal leaseArea, String yearMonth,
            Map<String, BigDecimal> salesCache) {
        String rentCalcType = period.getRentCalcType();
        if (rentCalcType == null || "FIXED".equals(rentCalcType)) {
            BigDecimal fixedRent = calculateFixedRent(period, daysInMonth, actualDays, leaseArea);
            rentFee.setRentCalcType("FIXED");
            rentFee.setFixedRentAmount(fixedRent);
            rentFee.setOriginalAmount(fixedRent);
            rentFee.setCommissionSettled(1);
            return;
        }

        // 从预加载缓存中获取销售额（替代逐月查询，消除N+1）
        BigDecimal salesAmount = salesCache.get(yearMonth);
        boolean hasSales = salesAmount != null && salesAmount.compareTo(BigDecimal.ZERO) > 0;
        BigDecimal commission = hasSales ? calculateCommission(period, salesAmount) : BigDecimal.ZERO;

        rentFee.setRentCalcType(rentCalcType);
        rentFee.setSalesAmount(salesAmount);
        rentFee.setCommissionAmount(commission);
        rentFee.setCommissionSettled(hasSales ? 1 : 0);

        switch (rentCalcType) {
            case "COMMISSION":
                rentFee.setOriginalAmount(commission.setScale(2, RoundingMode.HALF_UP));
                break;
            case "FIXED_COMMISSION":
            case "FIXED_PLUS_COMMISSION": {
                BigDecimal fixedPart = calculateFixedRent(period, daysInMonth, actualDays, leaseArea);
                rentFee.setFixedRentAmount(fixedPart);
                rentFee.setOriginalAmount(fixedPart.add(commission).setScale(2, RoundingMode.HALF_UP));
                break;
            }
            case "GUARANTEED_HIGHER":
            case "FIXED_OR_COMMISSION": {
                BigDecimal guaranteedRent = calculateFixedRent(period, daysInMonth, actualDays, leaseArea);
                rentFee.setFixedRentAmount(guaranteedRent);
                rentFee.setGuaranteedAmount(guaranteedRent);
                BigDecimal higherAmount = hasSales
                        ? guaranteedRent.max(commission)
                        : guaranteedRent;
                rentFee.setOriginalAmount(higherAmount.setScale(2, RoundingMode.HALF_UP));
                break;
            }
            default: {
                BigDecimal fallback = calculateFixedRent(period, daysInMonth, actualDays, leaseArea);
                rentFee.setOriginalAmount(fallback);
                break;
            }
        }
    }

    /**
     * 计算扣点金额（FLAT 或 TIERED）
     */
    private BigDecimal calculateCommission(ContractPeriod period, BigDecimal salesAmount) {
        if ("TIERED".equals(period.getCommissionCalcType())) {
            return calculateTieredCommission(period, salesAmount);
        }
        BigDecimal rate = period.getCommissionRate();
        if (rate == null || rate.compareTo(BigDecimal.ZERO) <= 0) {
            return BigDecimal.ZERO;
        }
        return salesAmount.multiply(rate).divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
    }

    /**
     * 按阶梯扣率计算：每档 (min(tierEnd, totalSales) - tierStart) × tierRate / 100 求和
     */
    private BigDecimal calculateTieredCommission(ContractPeriod period, BigDecimal salesAmount) {
        List<ContractPeriodCommission> tiers = period.getCommissionTiers();
        if (tiers == null || tiers.isEmpty()) {
            tiers = commissionService.getByPeriodId(period.getId());
        }
        if (tiers == null || tiers.isEmpty()) {
            // 无阶梯配置，回退到 FLAT
            BigDecimal rate = period.getCommissionRate();
            if (rate == null || rate.compareTo(BigDecimal.ZERO) <= 0) {
                return BigDecimal.ZERO;
            }
            return salesAmount.multiply(rate).divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
        }

        BigDecimal totalCommission = BigDecimal.ZERO;
        for (ContractPeriodCommission tier : tiers) {
            BigDecimal tierStart = tier.getSalesStart() != null ? tier.getSalesStart() : BigDecimal.ZERO;
            BigDecimal tierEnd = tier.getSalesEnd();

            if (salesAmount.compareTo(tierStart) <= 0) {
                break;
            }

            BigDecimal effectiveEnd = (tierEnd == null || salesAmount.compareTo(tierEnd) < 0)
                    ? salesAmount : tierEnd;
            BigDecimal tierSales = effectiveEnd.subtract(tierStart);
            BigDecimal tierRate = tier.getCommissionRate();
            if (tierRate != null && tierRate.compareTo(BigDecimal.ZERO) > 0) {
                totalCommission = totalCommission.add(
                        tierSales.multiply(tierRate).divide(BigDecimal.valueOf(100), 4, RoundingMode.HALF_UP));
            }
        }
        return totalCommission.setScale(2, RoundingMode.HALF_UP);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deleteByContractId(Long contractId) {
        // 物理删除：分解表数据是可重新生成的临时数据，无需保留历史
        this.baseMapper.physicalDeleteByContractId(contractId);
        return true;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deleteBillsAfterDate(Long contractId, LocalDate startDate) {
        if (contractId == null || startDate == null) {
            return false;
        }
        this.baseMapper.physicalDeleteAfterDate(contractId, startDate);
        return true;
    }

    @Override
    public List<Map<String, Object>> getMonthlySummary(Long contractId) {
        List<Bill> fees = getByContractId(contractId);

        // 按年月分组汇总
        Map<String, BigDecimal> monthlyTotals = fees.stream()
                .collect(Collectors.groupingBy(
                        Bill::getYearMonth,
                        LinkedHashMap::new,
                        Collectors.reducing(BigDecimal.ZERO, f -> f.getActualAmount() != null ? f.getActualAmount() : BigDecimal.ZERO, BigDecimal::add)
                ));

        List<Map<String, Object>> result = new ArrayList<>();
        monthlyTotals.forEach((month, total) -> {
            Map<String, Object> item = new HashMap<>();
            item.put("yearMonth", month);
            item.put("totalAmount", total);
            result.add(item);
        });

        return result;
    }

    @Override
    public List<Map<String, Object>> getFeeItemSummary(Long contractId) {
        List<Bill> fees = getByContractId(contractId);

        // 按费用项分组汇总
        Map<String, BigDecimal> feeItemTotals = fees.stream()
                .collect(Collectors.groupingBy(
                        Bill::getFeeItemName,
                        LinkedHashMap::new,
                        Collectors.reducing(BigDecimal.ZERO, f -> f.getActualAmount() != null ? f.getActualAmount() : BigDecimal.ZERO, BigDecimal::add)
                ));

        List<Map<String, Object>> result = new ArrayList<>();
        feeItemTotals.forEach((name, total) -> {
            Map<String, Object> item = new HashMap<>();
            item.put("feeItemName", name);
            item.put("totalAmount", total);
            result.add(item);
        });

        return result;
    }

    // ========== 私有方法 ==========

    /**
     * 处理短月锚点日钳位（如锚点31在2月 → 28/29）
     */
    private LocalDate resolveAnchorDay(int anchorDay, YearMonth ym) {
        int day = Math.min(anchorDay, ym.lengthOfMonth());
        return ym.atDay(day);
    }

    /**
     * 生成单月费用（租金 + 其他费用项），两种分解模式共用
     *
     * 递增规则：分段的递增配置只影响后续分段，不影响本段。
     * - cumulativeIncreaseRate：来自前序分段 PERCENT 递增的累计倍率
     * - cumulativeFixedIncrease：来自前序分段 FIXED 递增的累计金额
     */
    private void generateMonthFees(
            Long contractId, ContractPeriod period,
            List<ContractFeeItem> feeItems, List<ContractFreePeriod> freePeriods,
            ContractFreePeriod freePeriod, BigDecimal leaseArea,
            BigDecimal cumulativeIncreaseRate, BigDecimal cumulativeFixedIncrease,
            int globalPeriodNum,
            LocalDate monthStart, LocalDate monthEnd, YearMonth yearMonth,
            int daysInMonth, int actualDays, LocalDate billDate, LocalDate dueDate,
            Map<String, BigDecimal> salesCache,
            List<Bill> monthlyFees
    ) {
        boolean hasPercentIncrease = cumulativeIncreaseRate.compareTo(BigDecimal.ONE) > 0;
        boolean hasFixedIncrease = cumulativeFixedIncrease.compareTo(BigDecimal.ZERO) > 0;
        boolean hasAnyIncrease = hasPercentIncrease || hasFixedIncrease;

        // 生成租金月度费用
        if (period.getRentStandard() != null && period.getRentStandard().compareTo(BigDecimal.ZERO) > 0) {
            Bill rentFee = new Bill();
            rentFee.setContractId(contractId);
            rentFee.setFeeSource("CONTRACT");
            rentFee.setFeeType("NORMAL");
            rentFee.setPeriodId(period.getId());
            rentFee.setYearMonth(yearMonth.toString());
            rentFee.setMonthStartDate(monthStart);
            rentFee.setMonthEndDate(monthEnd);
            rentFee.setPeriodNum(globalPeriodNum);
            rentFee.setBillDate(billDate);
            rentFee.setDueDate(dueDate);
            rentFee.setFeeItemId(-1L);
            rentFee.setFeeItemName("租金");
            rentFee.setCalcType(period.getRentUnit() != null ? period.getRentUnit() : "SQM_MONTHLY");
            rentFee.setDaysInMonth(daysInMonth);
            rentFee.setActualDays(actualDays);
            rentFee.setStatus("PENDING");
            rentFee.setPaidAmount(BigDecimal.ZERO);
            rentFee.setDeleted(0);

            // 计算租金金额（支持扣点租金）
            calculateAndSetRentAmount(rentFee, period, contractId, daysInMonth, actualDays, leaseArea, yearMonth.toString(), salesCache);

            // 检查租金是否免租
            boolean isRentFree = isFeeItemFree(freePeriod, 1L, monthStart);
            rentFee.setIsFree(isRentFree ? 1 : 0);

            BigDecimal rentAmount = rentFee.getOriginalAmount();
            if (isRentFree) {
                rentFee.setActualAmount(BigDecimal.ZERO);
            } else {
                BigDecimal actualRentAmount = rentAmount;

                // 1. 应用累计百分比递增（来自前序分段的 PERCENT 递增）
                if (hasPercentIncrease) {
                    actualRentAmount = rentAmount.multiply(cumulativeIncreaseRate);
                }

                // 2. 应用累计固定金额递增（来自前序分段的 FIXED 递增）
                if (hasFixedIncrease) {
                    actualRentAmount = actualRentAmount.add(cumulativeFixedIncrease);
                }

                // 3. 标记递增应用状态
                if (hasAnyIncrease) {
                    rentFee.setIsIncreaseApplied(1);
                    setIncreaseFields(rentFee, cumulativeIncreaseRate, cumulativeFixedIncrease,
                            hasPercentIncrease, hasFixedIncrease);
                    rentFee.setRemark(buildIncreaseRemark(cumulativeIncreaseRate, cumulativeFixedIncrease));
                }

                rentFee.setActualAmount(actualRentAmount.setScale(2, RoundingMode.HALF_UP));
            }

            rentFee.setDiscountRate(BigDecimal.valueOf(100));

            // 租金从同周期费用项中获取收费主体
            if (feeItems != null && !feeItems.isEmpty()) {
                rentFee.setSignCompanyId(feeItems.get(0).getSignCompanyId());
                rentFee.setSignCompanyName(feeItems.get(0).getSignCompanyName());
            }

            monthlyFees.add(rentFee);
        }

        // 为每个费用项生成月度费用
        if (feeItems != null && !feeItems.isEmpty()) {
            for (ContractFeeItem feeItem : feeItems) {
                // 检查费用项的生效日期范围是否与当前账单月份重叠
                if (feeItem.getStartDate() != null || feeItem.getEndDate() != null) {
                    LocalDate feeStart = feeItem.getStartDate();
                    LocalDate feeEnd = feeItem.getEndDate();
                    // 费用生效范围与当前月无交集则跳过
                    if (feeStart != null && feeStart.isAfter(monthEnd)) {
                        continue;
                    }
                    if (feeEnd != null && feeEnd.isBefore(monthStart)) {
                        continue;
                    }
                }

                Bill monthlyFee = new Bill();
                monthlyFee.setContractId(contractId);
                monthlyFee.setFeeSource("CONTRACT");
                monthlyFee.setFeeType("NORMAL");
                monthlyFee.setPeriodId(period.getId());
                monthlyFee.setYearMonth(yearMonth.toString());
                monthlyFee.setMonthStartDate(monthStart);
                monthlyFee.setMonthEndDate(monthEnd);
                monthlyFee.setPeriodNum(globalPeriodNum);
                monthlyFee.setBillDate(billDate);
                monthlyFee.setDueDate(dueDate);
                monthlyFee.setFeeItemId(feeItem.getFeeItemId());
                monthlyFee.setFeeItemName(feeItem.getFeeItemName());
                monthlyFee.setSignCompanyId(feeItem.getSignCompanyId());
                monthlyFee.setSignCompanyName(feeItem.getSignCompanyName());
                monthlyFee.setCalcType(feeItem.getCalcType());
                monthlyFee.setDaysInMonth(daysInMonth);
                monthlyFee.setActualDays(actualDays);
                monthlyFee.setStatus("PENDING");
                monthlyFee.setPaidAmount(BigDecimal.ZERO);
                monthlyFee.setDeleted(0);

                BigDecimal originalAmount = calculateAmount(feeItem, daysInMonth, actualDays, leaseArea);
                monthlyFee.setOriginalAmount(originalAmount);

                boolean isFree = isFeeItemFree(freePeriod, feeItem.getFeeItemId(), monthStart);
                monthlyFee.setIsFree(isFree ? 1 : 0);

                if (isFree) {
                    monthlyFee.setActualAmount(BigDecimal.ZERO);
                } else {
                    BigDecimal actualAmount = originalAmount;

                    // 费用项是否参与递增
                    if (feeItem.getIsIncreaseEnabled() != null && feeItem.getIsIncreaseEnabled() == 1 && hasAnyIncrease) {
                        // 1. 应用累计百分比递增
                        if (hasPercentIncrease) {
                            actualAmount = originalAmount.multiply(cumulativeIncreaseRate);
                        }

                        // 2. 应用累计固定金额递增
                        if (hasFixedIncrease) {
                            actualAmount = actualAmount.add(cumulativeFixedIncrease);
                        }

                        // 3. 标记递增应用状态
                        monthlyFee.setIsIncreaseApplied(1);
                        setIncreaseFields(monthlyFee, cumulativeIncreaseRate, cumulativeFixedIncrease,
                                hasPercentIncrease, hasFixedIncrease);
                        monthlyFee.setRemark(buildIncreaseRemark(cumulativeIncreaseRate, cumulativeFixedIncrease));
                    }

                    monthlyFee.setActualAmount(actualAmount.setScale(2, RoundingMode.HALF_UP));
                }

                monthlyFee.setDiscountRate(BigDecimal.valueOf(100));
                monthlyFees.add(monthlyFee);
            }
        }
    }

    /**
     * 构建递增描述备注
     */
    private String buildIncreaseRemark(BigDecimal cumulativeRate, BigDecimal cumulativeFixed) {
        StringBuilder sb = new StringBuilder();
        if (cumulativeRate.compareTo(BigDecimal.ONE) > 0) {
            BigDecimal pct = cumulativeRate.subtract(BigDecimal.ONE)
                    .multiply(BigDecimal.valueOf(100))
                    .setScale(2, RoundingMode.HALF_UP)
                    .stripTrailingZeros();
            sb.append("递增").append(pct.toPlainString()).append("%");
        }
        if (cumulativeFixed.compareTo(BigDecimal.ZERO) > 0) {
            if (sb.length() > 0) sb.append("+");
            sb.append("递增").append(cumulativeFixed.stripTrailingZeros().toPlainString()).append("元");
        }
        return sb.toString();
    }

    /**
     * 设置月度费用的递增比例和递增类型字段
     * 当同时有 PERCENT 和 FIXED 时，increaseType 设为 "PERCENT"（前端标签优先显示百分比）
     */
    private void setIncreaseFields(Bill fee,
                                   BigDecimal cumulativeRate, BigDecimal cumulativeFixed,
                                   boolean hasPercent, boolean hasFixed) {
        if (hasPercent) {
            // 百分比递增值 = (倍率 - 1) * 100
            BigDecimal pct = cumulativeRate.subtract(BigDecimal.ONE)
                    .multiply(BigDecimal.valueOf(100))
                    .setScale(2, RoundingMode.HALF_UP);
            fee.setIncreaseRate(pct);
            fee.setIncreaseType("PERCENT");
        } else if (hasFixed) {
            fee.setIncreaseRate(cumulativeFixed);
            fee.setIncreaseType("FIXED");
        }
    }

    /**
     * 获取付款周期的月数
     * 优先从分段关联的付款方式（base_payment_method.cycle_days）取值，
     * 若未关联则 fallback 到字符串映射
     */
    private int getCycleMonths(ContractPeriod period) {
        // 1. 优先通过 paymentMethodId 查 base_payment_method.cycle_days
        if (period.getPaymentMethodId() != null) {
            BasePaymentMethod method = basePaymentMethodService.getById(period.getPaymentMethodId());
            if (method != null && method.getCycleDays() != null && method.getCycleDays() > 0) {
                return method.getCycleDays();
            }
        }
        // 2. fallback：按 paymentCycle 字符串映射
        String paymentCycle = period.getPaymentCycle();
        if (paymentCycle == null) return 1;
        switch (paymentCycle) {
            case "MONTHLY": return 1;
            case "QUARTERLY": return 3;
            case "SEMI_ANNUAL":
            case "HALF_YEARLY": return 6;
            case "YEARLY": return 12;
            default: return 1;
        }
    }

    /**
     * 计算实际计费天数
     */
    private int calculateActualDays(LocalDate currentDate, LocalDate endDate, LocalDate monthStart, LocalDate monthEnd) {
        LocalDate actualStart = currentDate.isAfter(monthStart) ? currentDate : monthStart;
        LocalDate actualEnd = endDate.isBefore(monthEnd) ? endDate : monthEnd;
        return (int) ChronoUnit.DAYS.between(actualStart, actualEnd) + 1;
    }

    /**
     * 计算出单日
     */
    private LocalDate calculateBillDate(ContractPeriod period, YearMonth yearMonth) {
        Integer billDay = period.getBillGenerateDay();
        if (billDay == null || billDay <= 0) {
            billDay = 1;
        }

        // 确保日期有效
        int dayOfMonth = Math.min(billDay, yearMonth.lengthOfMonth());

        // 根据出单时机调整月份
        String billType = period.getBillGenerateType();
        if ("PREPAID".equals(billType)) {
            // 提前出单：上个月出当月账单
            return yearMonth.minusMonths(1).atDay(dayOfMonth);
        } else {
            // 当期出单
            return yearMonth.atDay(dayOfMonth);
        }
    }

    /**
     * 计算应付截止日
     */
    private LocalDate calculateDueDate(ContractPeriod period, LocalDate billDate) {
        Integer dueDays = period.getPaymentDueDays();
        if (dueDays == null || dueDays <= 0) {
            dueDays = 10;
        }
        return billDate.plusDays(dueDays);
    }

    /**
     * 查找免租段
     */
    private ContractFreePeriod findFreePeriod(List<ContractFreePeriod> freePeriods, LocalDate startDate, LocalDate endDate) {
        if (freePeriods == null || freePeriods.isEmpty()) {
            return null;
        }
        for (ContractFreePeriod fp : freePeriods) {
            if (!endDate.isBefore(fp.getStartDate()) && !startDate.isAfter(fp.getEndDate())) {
                return fp;
            }
        }
        return null;
    }

    /**
     * 检查费用项是否免租
     */
    private boolean isFeeItemFree(ContractFreePeriod freePeriod, Long feeItemId, LocalDate date) {
        if (freePeriod == null) {
            return false;
        }
        // 检查日期是否在免租期内
        if (date.isBefore(freePeriod.getStartDate()) || date.isAfter(freePeriod.getEndDate())) {
            return false;
        }
        // 检查费用项是否在豁免列表中
        String freeFeeItems = freePeriod.getFreeFeeItems();
        if (freeFeeItems == null || freeFeeItems.isEmpty()) {
            return false;
        }
        try {
            // 解析JSON数组
            String items = freeFeeItems.replace("[", "").replace("]", "").replace("\"", "");
            String[] ids = items.split(",");
            for (String id : ids) {
                if (Long.parseLong(id.trim()) == feeItemId) {
                    return true;
                }
            }
        } catch (Exception e) {
            log.warn("解析免租费用项失败: {}", freeFeeItems);
        }
        return false;
    }

    /**
     * 计算费用金额
     */
    private BigDecimal calculateAmount(ContractFeeItem feeItem, int daysInMonth, int actualDays, BigDecimal area) {
        BigDecimal calcValue = feeItem.getCalcValue();
        if (calcValue == null) {
            calcValue = BigDecimal.ZERO;
        }

        String calcType = feeItem.getCalcType();
        if (calcType == null) {
            calcType = "FIXED_MONTHLY";
        }

        BigDecimal amount;
        switch (calcType) {
            case "SQM_MONTHLY":
                // 每月每平米
                amount = calcValue.multiply(area);
                break;
            case "SQM_DAILY":
                // 每天每平米
                amount = calcValue.multiply(area).multiply(BigDecimal.valueOf(actualDays));
                break;
            case "FIXED_YEARLY":
                // 年固定，按天折算
                amount = calcValue.divide(BigDecimal.valueOf(365), 4, RoundingMode.HALF_UP)
                        .multiply(BigDecimal.valueOf(actualDays));
                break;
            case "DAILY":
                // 按天计费
                amount = calcValue.multiply(BigDecimal.valueOf(actualDays));
                break;
            case "FIXED_MONTHLY":
            default:
                // 月固定，非整月按天折算
                if (actualDays < daysInMonth) {
                    amount = calcValue.divide(BigDecimal.valueOf(daysInMonth), 4, RoundingMode.HALF_UP)
                            .multiply(BigDecimal.valueOf(actualDays));
                } else {
                    amount = calcValue;
                }
                break;
        }

        return amount.setScale(2, RoundingMode.HALF_UP);
    }

    /**
     * 【P3重构】计算分段递增倍数
     *
     * 递增规则：
     * 1. 递增是分段级别的系数，针对整个分段所有月份
     * 2. 后续分段基于前一分段的最终倍数复利累乘
     * 3. 递增方式：PERCENT(固定比例) / FIXED(固定金额)
     *
     * 例如：
     * - 分段A递增5%：本段所有月份倍数 = 1.05
     * - 分段B递增5%：本段所有月份倍数 = 1.05 × 1.05 = 1.1025（复利）
     *
     * @param period 分段配置
     * @return 本分段的递增倍数（仅针对本分段，不含前段累积）
     */
    private BigDecimal calculatePeriodIncreaseRate(ContractPeriod period) {
        // 检查是否启用递增
        String increaseType = period.getIncreaseType();
        if (increaseType == null || "NONE".equals(increaseType)) {
            return BigDecimal.ONE;
        }

        BigDecimal increaseValue = period.getIncreaseValue();
        if (increaseValue == null || increaseValue.compareTo(BigDecimal.ZERO) <= 0) {
            return BigDecimal.ONE;
        }

        // 使用 increaseType 作为计算方式的权威字段（前端 increaseType 即代表递增方式）
        if ("PERCENT".equals(increaseType)) {
            // 按比例递增：1 + rate
            BigDecimal rate = increaseValue.divide(BigDecimal.valueOf(100), 6, RoundingMode.HALF_UP);
            return BigDecimal.ONE.add(rate).setScale(6, RoundingMode.HALF_UP);
        } else {
            // FIXED 方式：固定金额递增不改变倍数，而是在金额上增加
            // 这里返回1.0，实际金额递增在调用方处理
            return BigDecimal.ONE;
        }
    }

    /**
     * 计算固定金额递增后的金额
     *
     * @param baseAmount 基础金额
     * @param period 分段配置
     * @return 递增后的金额
     */
    private BigDecimal calculateFixedIncreaseAmount(BigDecimal baseAmount, ContractPeriod period) {
        // 检查是否是固定金额递增（使用 increaseType 作为权威字段）
        if (!"FIXED".equals(period.getIncreaseType())) {
            return baseAmount;
        }

        BigDecimal increaseValue = period.getIncreaseValue();
        if (increaseValue == null || increaseValue.compareTo(BigDecimal.ZERO) <= 0) {
            return baseAmount;
        }

        // 固定金额递增：基础金额 + 递增金额
        return baseAmount.add(increaseValue);
    }

    // ========== 手动费用录入相关方法 ==========

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Bill addManualFee(ManualFeeDTO dto) {
        // 校验合同存在（根据合同类型查询不同表）
        String contractType = dto.getContractType() != null ? dto.getContractType() : "RENTAL";
        if ("JOINT".equals(contractType)) {
            JointContract jointContract = jointContractService.getById(dto.getContractId());
            if (jointContract == null) {
                throw BusinessException.notFound("联营合同不存在");
            }
        } else {
            MerchantContract contract = merchantContractService.getById(dto.getContractId());
            if (contract == null) {
                throw BusinessException.notFound("合同不存在");
            }
        }

        // 校验费用项目存在
        BaseFeeItem feeItem = baseFeeItemService.getById(dto.getFeeItemId());
        if (feeItem == null) {
            throw BusinessException.notFound("费用项目不存在");
        }

        // 创建费用记录
        Bill monthlyFee = new Bill();
        monthlyFee.setContractId(dto.getContractId());
        monthlyFee.setFeeSource("MANUAL");
        monthlyFee.setFeeType(dto.getFeeType() != null ? dto.getFeeType() : "NORMAL");
        monthlyFee.setYearMonth(dto.getYearMonth());
        monthlyFee.setBillDate(dto.getBillDate());
        monthlyFee.setDueDate(dto.getDueDate());
        monthlyFee.setFeeItemId(dto.getFeeItemId());
        monthlyFee.setFeeItemName(feeItem.getItemName());
        monthlyFee.setCalcType(feeItem.getCalcType());
        monthlyFee.setOriginalAmount(dto.getAmount());
        monthlyFee.setActualAmount(dto.getAmount());
        monthlyFee.setDiscountRate(BigDecimal.valueOf(100));
        monthlyFee.setIsFree(0);
        monthlyFee.setIsIncreaseApplied(0);
        // 手动录入费用默认为 DRAFT，需审核确认后才能进入账单
        // 如果立即生成账单则直接设为 PENDING（跳过审核）
        monthlyFee.setStatus(Boolean.TRUE.equals(dto.getGenerateBill()) ? "PENDING" : "DRAFT");
        monthlyFee.setPaidAmount(BigDecimal.ZERO);
        monthlyFee.setRemark(dto.getRemark());
        monthlyFee.setCreatedBy(getCurrentUsername());
        monthlyFee.setDeleted(0);

        // 从 base_fee_item_company 获取默认签约公司
        LambdaQueryWrapper<BaseFeeItemCompany> companyWrapper = new LambdaQueryWrapper<>();
        companyWrapper.eq(BaseFeeItemCompany::getFeeItemId, dto.getFeeItemId());
        BaseFeeItemCompany feeItemCompany = baseFeeItemCompanyMapper.selectOne(companyWrapper);
        if (feeItemCompany != null && feeItemCompany.getSignCompanyId() != null) {
            monthlyFee.setSignCompanyId(feeItemCompany.getSignCompanyId());
            SysSignCompany signCompany = sysSignCompanyMapper.selectById(feeItemCompany.getSignCompanyId());
            if (signCompany != null) {
                monthlyFee.setSignCompanyName(signCompany.getCompanyName());
            }
        }

        // 可退还标志：DTO 手动指定 > 费用项默认值 > 0
        if (dto.getIsRefundable() != null) {
            monthlyFee.setIsRefundable(dto.getIsRefundable());
        } else {
            monthlyFee.setIsRefundable(feeItem.getIsRefundable() != null ? feeItem.getIsRefundable() : 0);
        }
        monthlyFee.setRefundStatus("NONE");

        this.save(monthlyFee);

        // 如果需要立即生成账单
        if (Boolean.TRUE.equals(dto.getGenerateBill())) {
            generateBillForManualFee(monthlyFee);
        }

        return monthlyFee;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> batchAddFee(BatchFeeDTO dto) {
        int successCount = 0;
        int failCount = 0;
        BigDecimal totalAmount = BigDecimal.ZERO;
        List<String> errors = new ArrayList<>();

        for (Long contractId : dto.getContractIds()) {
            try {
                MerchantContract contract = merchantContractService.getById(contractId);
                if (contract == null) {
                    errors.add("合同ID " + contractId + " 不存在");
                    failCount++;
                    continue;
                }

                BaseFeeItem feeItem = baseFeeItemService.getById(dto.getFeeItemId());
                if (feeItem == null) {
                    errors.add("费用项目不存在");
                    failCount++;
                    continue;
                }

                // 根据金额模式计算金额
                BigDecimal amount = calculateBatchAmount(dto, contract);

                // 创建费用记录
                Bill monthlyFee = new Bill();
                monthlyFee.setContractId(contractId);
                monthlyFee.setFeeSource("MANUAL");
                monthlyFee.setFeeType(dto.getFeeType() != null ? dto.getFeeType() : "NORMAL");
                monthlyFee.setYearMonth(dto.getYearMonth());
                monthlyFee.setBillDate(dto.getBillDate());
                monthlyFee.setDueDate(dto.getDueDate());
                monthlyFee.setFeeItemId(dto.getFeeItemId());
                monthlyFee.setFeeItemName(feeItem.getItemName());
                monthlyFee.setCalcType(feeItem.getCalcType());
                monthlyFee.setOriginalAmount(amount);
                monthlyFee.setActualAmount(amount);
                monthlyFee.setDiscountRate(BigDecimal.valueOf(100));
                monthlyFee.setIsFree(0);
                monthlyFee.setIsIncreaseApplied(0);
                monthlyFee.setStatus(Boolean.TRUE.equals(dto.getGenerateBill()) ? "PENDING" : "DRAFT");
                monthlyFee.setPaidAmount(BigDecimal.ZERO);
                monthlyFee.setRemark(dto.getRemark());
                monthlyFee.setCreatedBy(getCurrentUsername());
                monthlyFee.setDeleted(0);

                // 可退还标志
                if (dto.getIsRefundable() != null) {
                    monthlyFee.setIsRefundable(dto.getIsRefundable());
                } else {
                    monthlyFee.setIsRefundable(feeItem.getIsRefundable() != null ? feeItem.getIsRefundable() : 0);
                }
                monthlyFee.setRefundStatus("NONE");

                this.save(monthlyFee);
                successCount++;
                totalAmount = totalAmount.add(amount);

                // 如果需要立即生成账单
                if (Boolean.TRUE.equals(dto.getGenerateBill())) {
                    generateBillForManualFee(monthlyFee);
                }
            } catch (Exception e) {
                log.error("批量录入费用失败, contractId={}", contractId, e);
                errors.add("合同ID " + contractId + ": " + e.getMessage());
                failCount++;
            }
        }

        Map<String, Object> result = new HashMap<>();
        result.put("successCount", successCount);
        result.put("failCount", failCount);
        result.put("totalAmount", totalAmount);
        result.put("errors", errors);
        return result;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deleteManualFee(Long feeId) {
        Bill fee = this.getById(feeId);
        if (fee == null) {
            throw BusinessException.notFound("费用记录不存在");
        }

        // 只能删除手动录入或导入的费用
        if (!"MANUAL".equals(fee.getFeeSource()) && !"IMPORTED".equals(fee.getFeeSource())) {
            throw BusinessException.badRequest("只能删除手动录入的费用");
        }

        // 只有草稿状态的费用才能删除
        if (!"DRAFT".equals(fee.getStatus())) {
            throw BusinessException.badRequest("只有草稿状态的费用才能删除");
        }

        // 检查是否已关联账单
        if (fee.getPaymentPlanId() != null) {
            throw BusinessException.badRequest("该费用已关联账单，无法删除");
        }

        return this.removeById(feeId);
    }

    /**
     * 计算批量录入金额
     */
    private BigDecimal calculateBatchAmount(BatchFeeDTO dto, MerchantContract contract) {
        String amountMode = dto.getAmountMode() != null ? dto.getAmountMode() : "FIXED";

        switch (amountMode) {
            case "RATIO":
                // 按比例：获取当前租金乘以比例
                BigDecimal baseAmount = getContractBaseAmount(contract, dto.getFeeItemId());
                return baseAmount.multiply(dto.getAmount().divide(BigDecimal.valueOf(100), 4, RoundingMode.HALF_UP));
            case "AREA":
                // 按面积：面积 * 单价
                BigDecimal area = contract.getLeaseArea() != null ? contract.getLeaseArea() : BigDecimal.ONE;
                return area.multiply(dto.getAmount());
            case "FIXED":
            default:
                return dto.getAmount();
        }
    }

    /**
     * 获取合同基础金额（用于比例计算）
     */
    private BigDecimal getContractBaseAmount(MerchantContract contract, Long feeItemId) {
        // 从合同的月度费用中获取同类型费用的金额作为基数
        LambdaQueryWrapper<Bill> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Bill::getContractId, contract.getId())
               .eq(Bill::getFeeItemId, feeItemId)
               .eq(Bill::getFeeSource, "CONTRACT")
               .eq(Bill::getDeleted, 0)
               .orderByDesc(Bill::getYearMonth)
               .last("LIMIT 1");

        Bill lastFee = this.getOne(wrapper);
        return lastFee != null && lastFee.getActualAmount() != null
               ? lastFee.getActualAmount()
               : BigDecimal.ZERO;
    }

    /**
     * 为手动费用生成账单
     */
    private void generateBillForManualFee(Bill fee) {
        // 调用账单生成服务
        // 这里先创建一个简单的账单，后续可以调用paymentPlanService的方法
        // 暂时不实现，留给任务 #8
        log.info("为手动费用生成账单, feeId={}", fee.getId());
    }

    /**
     * 获取当前用户名
     */
    private String getCurrentUsername() {
        // TODO: 从SecurityContext获取
        return "system";
    }

    // ========== Excel导入相关方法 ==========

    // 临时存储校验通过的数据
    private final Map<String, List<FeeImportDTO>> importCache = new java.util.concurrent.ConcurrentHashMap<>();

    @Override
    public byte[] downloadImportTemplate() {
        // 使用EasyExcel生成模板
        java.io.ByteArrayOutputStream outputStream = new java.io.ByteArrayOutputStream();

        // 创建表头
        List<List<String>> head = new ArrayList<>();
        head.add(java.util.Collections.singletonList("合同编号*"));
        head.add(java.util.Collections.singletonList("商户名称"));
        head.add(java.util.Collections.singletonList("费用项目*"));
        head.add(java.util.Collections.singletonList("费用类型*"));
        head.add(java.util.Collections.singletonList("计入月份*"));
        head.add(java.util.Collections.singletonList("出单日期*"));
        head.add(java.util.Collections.singletonList("应付截止日*"));
        head.add(java.util.Collections.singletonList("金额*"));
        head.add(java.util.Collections.singletonList("备注"));

        // 示例数据
        List<List<Object>> exampleData = new ArrayList<>();
        List<Object> row1 = new ArrayList<>();
        row1.add("HT-20260301-001");
        row1.add("星巴克");
        row1.add("租金");
        row1.add("正常");
        row1.add("2026-03");
        row1.add("2026-02-25");
        row1.add("2026-03-05");
        row1.add("10000.00");
        row1.add("");
        exampleData.add(row1);

        com.alibaba.excel.EasyExcel.write(outputStream)
                .head(head)
                .sheet("费用导入模板")
                .doWrite(exampleData);

        return outputStream.toByteArray();
    }

    @Override
    public com.mallmanagesystem.dto.FeeImportResultDTO validateImportData(org.springframework.web.multipart.MultipartFile file) {
        com.mallmanagesystem.dto.FeeImportResultDTO result = new com.mallmanagesystem.dto.FeeImportResultDTO();
        List<com.mallmanagesystem.dto.FeeImportDTO> validList = new ArrayList<>();
        List<com.mallmanagesystem.dto.FeeImportDTO> errorList = new ArrayList<>();

        try {
            List<com.mallmanagesystem.dto.FeeImportDTO> importData = com.alibaba.excel.EasyExcel.read(file.getInputStream())
                    .head(com.mallmanagesystem.dto.FeeImportDTO.class)
                    .sheet()
                    .doReadSync();

            int rowNum = 1;
            for (com.mallmanagesystem.dto.FeeImportDTO dto : importData) {
                rowNum++;
                dto.setRowNum(rowNum);

                // 校验必填字段
                StringBuilder errorMsg = new StringBuilder();

                if (dto.getContractNo() == null || dto.getContractNo().trim().isEmpty()) {
                    errorMsg.append("合同编号不能为空; ");
                }
                if (dto.getFeeItemName() == null || dto.getFeeItemName().trim().isEmpty()) {
                    errorMsg.append("费用项目不能为空; ");
                }
                if (dto.getFeeTypeText() == null || dto.getFeeTypeText().trim().isEmpty()) {
                    errorMsg.append("费用类型不能为空; ");
                }
                if (dto.getYearMonth() == null || dto.getYearMonth().trim().isEmpty()) {
                    errorMsg.append("计入月份不能为空; ");
                }
                if (dto.getBillDate() == null || dto.getBillDate().trim().isEmpty()) {
                    errorMsg.append("出单日期不能为空; ");
                }
                if (dto.getDueDate() == null || dto.getDueDate().trim().isEmpty()) {
                    errorMsg.append("应付截止日不能为空; ");
                }
                if (dto.getAmount() == null) {
                    errorMsg.append("金额不能为空; ");
                }

                if (errorMsg.length() > 0) {
                    dto.setValid(false);
                    dto.setError(errorMsg.toString());
                    errorList.add(dto);
                    continue;
                }

                // 查询合同
                LambdaQueryWrapper<MerchantContract> contractWrapper = new LambdaQueryWrapper<>();
                contractWrapper.eq(MerchantContract::getContractNo, dto.getContractNo().trim())
                              .eq(MerchantContract::getDeleted, 0);
                MerchantContract contract = merchantContractService.getOne(contractWrapper);

                if (contract == null) {
                    dto.setValid(false);
                    dto.setError("合同编号不存在");
                    errorList.add(dto);
                    continue;
                }
                dto.setContractId(contract.getId());

                // 查询费用项目
                LambdaQueryWrapper<BaseFeeItem> feeItemWrapper = new LambdaQueryWrapper<>();
                feeItemWrapper.eq(BaseFeeItem::getItemName, dto.getFeeItemName().trim())
                             .eq(BaseFeeItem::getStatus, 1)
                             .eq(BaseFeeItem::getDeleted, 0);
                BaseFeeItem feeItem = baseFeeItemService.getOne(feeItemWrapper);

                if (feeItem == null) {
                    dto.setValid(false);
                    dto.setError("费用项目不存在");
                    errorList.add(dto);
                    continue;
                }
                dto.setFeeItemId(feeItem.getId());

                // 转换费用类型
                String feeType = convertFeeType(dto.getFeeTypeText());
                dto.setFeeType(feeType);

                dto.setValid(true);
                validList.add(dto);
            }

            // 生成临时ID并缓存数据
            String importId = java.util.UUID.randomUUID().toString();
            importCache.put(importId, validList);

            result.setImportId(importId);
            result.setTotalRows(importData.size());
            result.setValidRows(validList.size());
            result.setInvalidRows(errorList.size());
            result.setErrors(errorList);

            // 只返回前10条预览
            if (validList.size() > 10) {
                result.setPreview(validList.subList(0, 10));
            } else {
                result.setPreview(validList);
            }

        } catch (Exception e) {
            log.error("校验导入数据失败", e);
            throw BusinessException.badRequest("文件解析失败: " + e.getMessage());
        }

        return result;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public com.mallmanagesystem.dto.FeeImportResultDTO confirmImportData(String importId, boolean generateBill) {
        com.mallmanagesystem.dto.FeeImportResultDTO result = new com.mallmanagesystem.dto.FeeImportResultDTO();

        List<com.mallmanagesystem.dto.FeeImportDTO> importList = importCache.get(importId);
        if (importList == null || importList.isEmpty()) {
            throw BusinessException.badRequest("导入数据已过期，请重新上传");
        }

        int successCount = 0;
        int failCount = 0;
        BigDecimal totalAmount = BigDecimal.ZERO;
        int generatedBills = 0;

        for (com.mallmanagesystem.dto.FeeImportDTO dto : importList) {
            try {
                // 解析日期（支持多种格式）
                LocalDate billDate = parseExcelDate(dto.getBillDate());
                LocalDate dueDate = parseExcelDate(dto.getDueDate());

                if (billDate == null) {
                    log.warn("导入费用失败, 出单日期格式错误, row={}, billDate={}", dto.getRowNum(), dto.getBillDate());
                    failCount++;
                    continue;
                }
                if (dueDate == null) {
                    log.warn("导入费用失败, 应付截止日格式错误, row={}, dueDate={}", dto.getRowNum(), dto.getDueDate());
                    failCount++;
                    continue;
                }

                // 获取合同和费用项目
                MerchantContract contract = merchantContractService.getById(dto.getContractId());
                if (contract == null) {
                    log.warn("导入费用失败, 合同不存在, contractId={}", dto.getContractId());
                    failCount++;
                    continue;
                }

                // feeItemId 为 null 说明校验阶段费用项目未匹配
                if (dto.getFeeItemId() == null) {
                    log.warn("导入费用失败, 费用项目ID为空, row={}, feeItemName={}", dto.getRowNum(), dto.getFeeItemName());
                    failCount++;
                    continue;
                }

                BaseFeeItem feeItem = baseFeeItemService.getById(dto.getFeeItemId());
                if (feeItem == null) {
                    log.warn("导入费用失败, 费用项目不存在, feeItemId={}", dto.getFeeItemId());
                    failCount++;
                    continue;
                }

                // 创建费用记录
                Bill fee = new Bill();
                fee.setContractId(dto.getContractId());
                fee.setFeeSource("MANUAL");
                fee.setFeeType(dto.getFeeType());
                fee.setYearMonth(dto.getYearMonth());
                fee.setBillDate(billDate);
                fee.setDueDate(dueDate);
                fee.setFeeItemId(dto.getFeeItemId());
                fee.setFeeItemName(feeItem.getItemName());
                fee.setCalcType(feeItem.getCalcType());
                fee.setOriginalAmount(dto.getAmount());
                fee.setActualAmount(dto.getAmount());
                fee.setDiscountRate(BigDecimal.valueOf(100));
                fee.setIsFree(0);
                fee.setIsIncreaseApplied(0);
                fee.setStatus(generateBill ? "PENDING" : "DRAFT");
                fee.setPaidAmount(BigDecimal.ZERO);
                fee.setRemark(dto.getRemark());
                fee.setCreatedBy(getCurrentUsername());
                fee.setDeleted(0);
                fee.setIsRefundable(feeItem.getIsRefundable() != null ? feeItem.getIsRefundable() : 0);
                fee.setRefundStatus("NONE");

                // 从 base_fee_item_company 获取默认签约公司
                LambdaQueryWrapper<BaseFeeItemCompany> companyWrapper2 = new LambdaQueryWrapper<>();
                companyWrapper2.eq(BaseFeeItemCompany::getFeeItemId, dto.getFeeItemId());
                BaseFeeItemCompany feeItemCompany2 = baseFeeItemCompanyMapper.selectOne(companyWrapper2);
                if (feeItemCompany2 != null && feeItemCompany2.getSignCompanyId() != null) {
                    fee.setSignCompanyId(feeItemCompany2.getSignCompanyId());
                    SysSignCompany signCompany2 = sysSignCompanyMapper.selectById(feeItemCompany2.getSignCompanyId());
                    if (signCompany2 != null) {
                        fee.setSignCompanyName(signCompany2.getCompanyName());
                    }
                }

                this.save(fee);
                successCount++;
                totalAmount = totalAmount.add(dto.getAmount() != null ? dto.getAmount() : BigDecimal.ZERO);

                // 如果需要生成账单
                if (generateBill) {
                    com.mallmanagesystem.dto.ManualPlanDTO planDTO = new com.mallmanagesystem.dto.ManualPlanDTO();
                    planDTO.setContractId(dto.getContractId());
                    planDTO.setMonthlyFeeIds(java.util.Collections.singletonList(fee.getId()));
                    try {
                        paymentPlanService.generateManualPlan(planDTO);
                        generatedBills++;
                    } catch (Exception e) {
                        log.warn("生成账单失败, feeId={}", fee.getId(), e);
                    }
                }

            } catch (Exception e) {
                log.error("导入费用失败, row={}", dto.getRowNum(), e);
                failCount++;
            }
        }

        // 清除缓存
        importCache.remove(importId);

        result.setSuccessCount(successCount);
        result.setFailCount(failCount);
        result.setTotalAmount(totalAmount);
        result.setGeneratedBills(generatedBills);

        return result;
    }

    /**
     * 转换费用类型文本为代码
     */
    private String convertFeeType(String text) {
        if (text == null) return "NORMAL";
        switch (text.trim()) {
            case "调整": return "ADJUST";
            case "减免": return "REDUCE";
            case "补录": return "SUPPLEMENT";
            default: return "NORMAL";
        }
    }

    /**
     * 解析 Excel 日期（支持多种格式）
     * 支持格式：yyyy-MM-dd、yyyy/MM/dd、Excel 数字格式（如 45678.0）
     */
    private LocalDate parseExcelDate(String dateStr) {
        if (dateStr == null || dateStr.trim().isEmpty()) {
            return null;
        }
        dateStr = dateStr.trim();

        // 尝试标准格式 yyyy-MM-dd
        try {
            return LocalDate.parse(dateStr);
        } catch (Exception ignored) {}

        // 尝试格式 yyyy/MM/dd
        try {
            java.time.format.DateTimeFormatter formatter = java.time.format.DateTimeFormatter.ofPattern("yyyy/MM/dd");
            return LocalDate.parse(dateStr, formatter);
        } catch (Exception ignored) {}

        // 尝试 Excel 数字格式（如 45678.0 或 45678）
        try {
            String numStr = dateStr;
            if (numStr.endsWith(".0")) {
                numStr = numStr.substring(0, numStr.length() - 2);
            }
            double excelDateNum = Double.parseDouble(numStr);
            // Excel 日期起点：1900-01-01 = 1（但 Excel 有一个闰年bug，1900-02-29 被视为存在）
            // 所以实际转换需要减去 2
            int days = (int) excelDateNum - 2;
            LocalDate baseDate = LocalDate.of(1900, 1, 1);
            return baseDate.plusDays(days);
        } catch (Exception ignored) {}

        log.warn("无法解析日期格式: {}", dateStr);
        return null;
    }

    // ========== 审核确认 / 退还 ==========

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int confirmFees(List<Long> feeIds) {
        if (feeIds == null || feeIds.isEmpty()) {
            throw BusinessException.badRequest("请选择费用记录");
        }

        int count = 0;
        for (Long feeId : feeIds) {
            Bill fee = this.getById(feeId);
            if (fee == null || fee.getDeleted() == 1) {
                throw BusinessException.notFound("费用记录不存在: " + feeId);
            }
            if (!"MANUAL".equals(fee.getFeeSource()) && !"IMPORTED".equals(fee.getFeeSource())) {
                throw BusinessException.badRequest("只能确认手动/导入费用: " + feeId);
            }
            if (!"DRAFT".equals(fee.getStatus())) {
                throw BusinessException.badRequest("只能确认草稿状态的费用: " + feeId);
            }
            if (fee.getPaymentPlanId() != null) {
                throw BusinessException.badRequest("费用已关联账单: " + feeId);
            }

            fee.setStatus("CONFIRMED");
            this.updateById(fee);

            // 推送凭证草稿
            VoucherEventType eventType = resolveVoucherEventType(fee);
            if (eventType != null) {
                voucherDraftHelper.pushDraft(eventType,
                        VoucherDraftParams.builder()
                                .bizId(fee.getId())
                                .bizNo(String.valueOf(fee.getId()))
                                .amount(fee.getGrossAmount())
                                .build());
            }

            count++;
        }
        return count;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean refundFee(Long feeId, BigDecimal refundAmount, String remark) {
        if (feeId == null) {
            throw BusinessException.badRequest("费用ID不能为空");
        }
        Bill fee = this.getById(feeId);
        if (fee == null || fee.getDeleted() == 1) {
            throw BusinessException.notFound("费用记录不存在");
        }
        if (fee.getIsRefundable() == null || fee.getIsRefundable() != 1) {
            throw BusinessException.badRequest("该费用不可退还");
        }
        if (!"PAID".equals(fee.getStatus())) {
            throw BusinessException.badRequest("只有已付款的费用才能退还");
        }
        if ("REFUNDED".equals(fee.getRefundStatus())) {
            throw BusinessException.badRequest("该费用已退还");
        }

        BigDecimal actualAmount = fee.getActualAmount() != null ? fee.getActualAmount() : BigDecimal.ZERO;
        if (refundAmount == null || refundAmount.compareTo(BigDecimal.ZERO) <= 0) {
            throw BusinessException.badRequest("退还金额必须大于0");
        }
        if (refundAmount.compareTo(actualAmount) > 0) {
            throw BusinessException.badRequest("退还金额不能超过实际金额");
        }

        fee.setRefundStatus("REFUNDED");
        fee.setRefundAmount(refundAmount);
        fee.setRefundTime(LocalDateTime.now());
        fee.setRefundRemark(remark);
        return this.updateById(fee);
    }

    // ========== 费用录入页面相关方法 ==========

    @Override
    public Page<Map<String, Object>> getManualFeePage(Page<Map<String, Object>> page,
                                                       String contractNo, String merchantName,
                                                       String yearMonth, String feeSource,
                                                       String status) {
        String dataScopeSql = dataScopeHelper.buildSqlSnippet("f.org_id", null, "f.create_by");
        return baseMapper.selectManualFeePage(page, contractNo, merchantName, yearMonth, feeSource, status, dataScopeSql);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int recalculateCommissionFees(Long contractId, String yearMonth) {
        if (contractId == null || yearMonth == null) {
            return 0;
        }

        // 查询所有租金费用：contractId + yearMonth + feeItemId=-1 + deleted=0
        // 包含 rent_calc_type 为扣点类型 或 IS NULL（旧数据，需通过period判断）
        LambdaQueryWrapper<Bill> w = new LambdaQueryWrapper<>();
        w.eq(Bill::getContractId, contractId)
         .eq(Bill::getYearMonth, yearMonth)
         .eq(Bill::getFeeItemId, -1L)
         .eq(Bill::getDeleted, 0)
         .and(ww -> ww
                 .in(Bill::getRentCalcType,
                         Arrays.asList("COMMISSION", "FIXED_COMMISSION", "FIXED_PLUS_COMMISSION",
                                 "GUARANTEED_HIGHER", "FIXED_OR_COMMISSION"))
                 .or()
                 .isNull(Bill::getRentCalcType)
         );
        List<Bill> fees = this.list(w);

        if (fees.isEmpty()) {
            return 0;
        }

        // 获取合同的租赁面积
        MerchantContract contract = merchantContractService.getById(contractId);
        BigDecimal leaseArea = BigDecimal.ONE;
        if (contract != null && contract.getLeaseArea() != null
                && contract.getLeaseArea().compareTo(BigDecimal.ZERO) > 0) {
            leaseArea = contract.getLeaseArea();
        }

        int updated = 0;
        Set<Long> affectedPlanIds = new HashSet<>();

        for (Bill fee : fees) {
            // 跳过已付费用
            if ("PAID".equals(fee.getStatus())) {
                continue;
            }

            // 加载分段配置
            ContractPeriod period = fee.getPeriodId() != null ? periodService.getById(fee.getPeriodId()) : null;
            if (period == null) {
                // period 可能被重新生成（合同重新保存），通过 yearMonth 匹配当前有效 period
                period = findPeriodByContractAndMonth(contractId, yearMonth);
                if (period == null) {
                    log.warn("无法找到匹配的period: contractId={}, yearMonth={}, feeId={}", contractId, yearMonth, fee.getId());
                    continue;
                }
                log.info("period已更新，使用新period: feeId={}, oldPeriodId={}, newPeriodId={}",
                        fee.getId(), fee.getPeriodId(), period.getId());
                fee.setPeriodId(period.getId());
            }

            // 对 rent_calc_type = NULL 的旧数据，从 period 获取实际类型
            // 如果 period 也是 FIXED 或 null，跳过（无需扣点计算）
            String feeRentCalcType = fee.getRentCalcType();
            if (feeRentCalcType == null) {
                String periodRentCalcType = period.getRentCalcType();
                if (periodRentCalcType == null || "FIXED".equals(periodRentCalcType)) {
                    continue; // period 也是纯固定租金，无需重算
                }
                log.info("旧数据补充rent_calc_type: feeId={}, periodType={}", fee.getId(), periodRentCalcType);
            }

            int daysInMonth = fee.getDaysInMonth() != null ? fee.getDaysInMonth() : 30;
            int actualDays = fee.getActualDays() != null ? fee.getActualDays() : daysInMonth;

            // 重算租金（使用单月缓存，与批量生成共享方法签名）
            Map<String, BigDecimal> singleMonthCache = new HashMap<>();
            BigDecimal cachedSales = salesReportService.getApprovedSalesTotal(contractId, yearMonth);
            if (cachedSales != null) {
                singleMonthCache.put(yearMonth, cachedSales);
            }
            calculateAndSetRentAmount(fee, period, contractId, daysInMonth, actualDays, leaseArea, yearMonth, singleMonthCache);

            // 重新应用递增
            BigDecimal originalAmount = fee.getOriginalAmount();
            if (fee.getIsIncreaseApplied() != null && fee.getIsIncreaseApplied() == 1) {
                if ("PERCENT".equals(fee.getIncreaseType()) && fee.getIncreaseRate() != null) {
                    BigDecimal multiplier = BigDecimal.ONE.add(
                            fee.getIncreaseRate().divide(BigDecimal.valueOf(100), 6, RoundingMode.HALF_UP));
                    fee.setActualAmount(originalAmount.multiply(multiplier).setScale(2, RoundingMode.HALF_UP));
                } else if ("FIXED".equals(fee.getIncreaseType()) && fee.getIncreaseRate() != null) {
                    fee.setActualAmount(originalAmount.add(fee.getIncreaseRate()).setScale(2, RoundingMode.HALF_UP));
                } else {
                    fee.setActualAmount(originalAmount);
                }
            } else {
                // 免租检查
                if (fee.getIsFree() != null && fee.getIsFree() == 1) {
                    fee.setActualAmount(BigDecimal.ZERO);
                } else {
                    fee.setActualAmount(originalAmount);
                }
            }

            this.updateById(fee);
            updated++;

            if (fee.getPaymentPlanId() != null) {
                affectedPlanIds.add(fee.getPaymentPlanId());
            }
        }

        // 重算受影响账单金额
        for (Long planId : affectedPlanIds) {
            recalculatePlanAmount(planId);
        }

        log.info("扣点费用重算完成: contractId={}, yearMonth={}, updated={}", contractId, yearMonth, updated);
        return updated;
    }

    /**
     * 根据合同ID和月份查找覆盖该月份的分段配置
     */
    private ContractPeriod findPeriodByContractAndMonth(Long contractId, String yearMonth) {
        List<ContractPeriod> periods = periodService.getPeriodsByContractId(contractId);
        if (periods == null || periods.isEmpty()) {
            return null;
        }
        // yearMonth 格式 "2026-04" → 该月第1天
        LocalDate monthDate;
        try {
            monthDate = YearMonth.parse(yearMonth).atDay(1);
        } catch (Exception e) {
            return null;
        }
        for (ContractPeriod p : periods) {
            if (p.getStartDate() != null && p.getEndDate() != null
                    && !monthDate.isBefore(p.getStartDate().withDayOfMonth(1))
                    && !monthDate.isAfter(p.getEndDate())) {
                return p;
            }
        }
        return null;
    }

    /**
     * 重算账单金额（根据关联费用求和）
     */
    private void recalculatePlanAmount(Long planId) {
        LambdaQueryWrapper<Bill> w = new LambdaQueryWrapper<>();
        w.eq(Bill::getPaymentPlanId, planId)
         .eq(Bill::getDeleted, 0)
         .ne(Bill::getIsFree, 1);
        List<Bill> linkedFees = this.list(w);

        BigDecimal total = BigDecimal.ZERO;
        for (Bill f : linkedFees) {
            if (f.getActualAmount() != null) {
                total = total.add(f.getActualAmount());
            }
        }

        LambdaUpdateWrapper<ContractPaymentPlan> uw = new LambdaUpdateWrapper<>();
        uw.eq(ContractPaymentPlan::getId, planId)
          .set(ContractPaymentPlan::getPlanAmount, total);
        paymentPlanService.update(uw);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void linkFeesToBill(List<Long> feeIds, Long billId) {
        if (feeIds == null || feeIds.isEmpty()) {
            throw BusinessException.badRequest("请选择费用记录");
        }

        ContractPaymentPlan bill = paymentPlanService.getById(billId);
        if (bill == null) {
            throw BusinessException.notFound("账单不存在");
        }
        if (bill.getBillNo() == null) {
            throw BusinessException.badRequest("只能关联正式账单");
        }
        if (!"PENDING".equals(bill.getStatus())) {
            throw BusinessException.badRequest("只能向待付状态的账单导入费用");
        }

        BigDecimal addedAmount = BigDecimal.ZERO;
        for (Long feeId : feeIds) {
            Bill fee = this.getById(feeId);
            if (fee == null) {
                throw BusinessException.notFound("费用记录不存在: " + feeId);
            }
            if (fee.getPaymentPlanId() != null) {
                throw BusinessException.badRequest("费用已关联账单: " + feeId);
            }
            // 手动/导入费用必须已审核确认才能关联账单
            if (("MANUAL".equals(fee.getFeeSource()) || "IMPORTED".equals(fee.getFeeSource()))
                    && !"CONFIRMED".equals(fee.getStatus())) {
                throw BusinessException.badRequest("费用尚未审核确认: " + feeId);
            }

            fee.setPaymentPlanId(billId);
            fee.setPeriodNum(bill.getPeriodNum());
            fee.setStatus("PENDING");
            this.updateById(fee);

            if (fee.getIsFree() == null || fee.getIsFree() == 0) {
                addedAmount = addedAmount.add(fee.getActualAmount() != null ? fee.getActualAmount() : BigDecimal.ZERO);
            }
        }

        // 重算账单 planAmount
        BigDecimal currentAmount = bill.getPlanAmount() != null ? bill.getPlanAmount() : BigDecimal.ZERO;
        BigDecimal newAmount = currentAmount.add(addedAmount);

        LambdaUpdateWrapper<ContractPaymentPlan> updateWrapper = new LambdaUpdateWrapper<>();
        updateWrapper.eq(ContractPaymentPlan::getId, billId)
                .set(ContractPaymentPlan::getPlanAmount, newAmount);
        paymentPlanService.update(updateWrapper);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ContractPaymentPlan generateBillFromFees(List<Long> feeIds) {
        if (feeIds == null || feeIds.isEmpty()) {
            throw BusinessException.badRequest("请选择费用记录");
        }

        // 校验所有费用
        List<Bill> fees = new ArrayList<>();
        Long contractId = null;
        for (Long feeId : feeIds) {
            Bill fee = this.getById(feeId);
            if (fee == null) {
                throw BusinessException.notFound("费用记录不存在: " + feeId);
            }
            if (fee.getPaymentPlanId() != null) {
                throw BusinessException.badRequest("费用已关联账单: " + feeId);
            }
            // 手动/导入费用必须已审核确认
            if (("MANUAL".equals(fee.getFeeSource()) || "IMPORTED".equals(fee.getFeeSource()))
                    && !"CONFIRMED".equals(fee.getStatus())) {
                throw BusinessException.badRequest("费用尚未审核确认: " + feeId);
            }
            if (contractId == null) {
                contractId = fee.getContractId();
            } else if (!contractId.equals(fee.getContractId())) {
                throw BusinessException.badRequest("选中的费用必须属于同一合同");
            }
            fees.add(fee);
        }

        // 获取合同信息（支持租赁合同和联营合同）
        String contractNo = null;
        String merchantName = null;
        String assetName = null;
        String brandName = null;

        MerchantContract contract = merchantContractService.getById(contractId);
        if (contract != null) {
            contractNo = contract.getContractNo();
            if (contract.getMerchantId() != null) {
                MerchantInfo merchant = merchantInfoService.getById(contract.getMerchantId());
                if (merchant != null) {
                    merchantName = merchant.getMerchantName();
                }
            }
            if (contract.getAssetId() != null) {
                AssetShop shop = assetShopService.getById(contract.getAssetId());
                if (shop != null) {
                    assetName = shop.getShopName();
                }
            }
            if (contract.getBrandId() != null) {
                MerchantBrand brand = merchantBrandMapper.selectById(contract.getBrandId());
                if (brand != null) {
                    brandName = brand.getBrandName();
                }
            }
        } else {
            JointContract jointContract = jointContractService.getById(contractId);
            if (jointContract == null) {
                throw BusinessException.notFound("合同不存在");
            }
            contractNo = jointContract.getContractNo();
            merchantName = jointContract.getMerchantName();
        }

        // 汇总金额
        BigDecimal planAmount = fees.stream()
                .filter(f -> f.getIsFree() == null || f.getIsFree() == 0)
                .map(f -> f.getActualAmount() != null ? f.getActualAmount() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        if (planAmount.compareTo(BigDecimal.ZERO) <= 0) {
            throw BusinessException.badRequest("费用金额合计为0，无法生成账单");
        }

        // 取第一条费用的日期信息
        Bill firstFee = fees.get(0);

        // 生成账单编号
        String billNo = generateBillNoForFees();

        // 创建账单
        ContractPaymentPlan plan = new ContractPaymentPlan();
        plan.setBillNo(billNo);
        plan.setFeeSource("MANUAL");
        plan.setContractId(contractId);
        plan.setContractNo(contractNo);
        plan.setMerchantName(merchantName);
        plan.setBrandName(brandName);
        plan.setAssetName(assetName);
        plan.setPeriodNum(firstFee.getPeriodNum());
        plan.setBillDate(firstFee.getBillDate() != null ? firstFee.getBillDate() : LocalDate.now());
        plan.setPlanDate(LocalDate.now());
        plan.setDueDate(firstFee.getDueDate() != null ? firstFee.getDueDate() : LocalDate.now().plusDays(30));
        // 从费用的 yearMonth 设置账单周期（格式：YYYY-MM → 当月第一天）
        if (firstFee.getYearMonth() != null && firstFee.getYearMonth().length() == 7) {
            try {
                int year = Integer.parseInt(firstFee.getYearMonth().substring(0, 4));
                int month = Integer.parseInt(firstFee.getYearMonth().substring(5, 7));
                LocalDate periodStart = LocalDate.of(year, month, 1);
                plan.setPeriodStart(periodStart);
                plan.setPeriodEnd(periodStart);
            } catch (NumberFormatException e) {
                // ignore
            }
        }
        plan.setPlanAmount(planAmount);
        plan.setPaidAmount(BigDecimal.ZERO);
        plan.setLateFeeAmount(BigDecimal.ZERO);
        plan.setStatus("PENDING");
        plan.setOverdueDays(0);
        plan.setDeleted(0);

        paymentPlanService.save(plan);

        // 关联费用并设为 PENDING
        for (Bill fee : fees) {
            fee.setPaymentPlanId(plan.getId());
            fee.setStatus("PENDING");
            this.updateById(fee);
        }

        return plan;
    }

    /**
     * 生成费用账单编号
     */
    private String generateBillNoForFees() {
        String prefix = "BILL-" + LocalDate.now().format(java.time.format.DateTimeFormatter.ofPattern("yyyyMM"));

        LambdaQueryWrapper<ContractPaymentPlan> wrapper = new LambdaQueryWrapper<>();
        wrapper.likeRight(ContractPaymentPlan::getBillNo, prefix)
               .orderByDesc(ContractPaymentPlan::getBillNo)
               .last("LIMIT 1");

        ContractPaymentPlan lastPlan = paymentPlanService.getOne(wrapper);

        int nextSeq = 1;
        if (lastPlan != null && lastPlan.getBillNo() != null) {
            String lastBillNo = lastPlan.getBillNo();
            String seqStr = lastBillNo.substring(lastBillNo.lastIndexOf("-") + 1);
            try {
                nextSeq = Integer.parseInt(seqStr) + 1;
            } catch (NumberFormatException e) {
                nextSeq = 1;
            }
        }

        return prefix + "-" + String.format("%04d", nextSeq);
    }

    @Override
    public byte[] exportMonthlyFees(Long contractId) {
        List<Bill> fees = getByContractId(contractId);
        if (fees == null || fees.isEmpty()) {
            throw BusinessException.badRequest("无月度费用数据可导出");
        }

        // 获取合同信息用于文件名
        MerchantContract contract = merchantContractService.getById(contractId);
        String contractNo = contract != null ? contract.getContractNo() : String.valueOf(contractId);

        java.io.ByteArrayOutputStream outputStream = new java.io.ByteArrayOutputStream();

        // 表头
        List<List<String>> head = new ArrayList<>();
        head.add(Collections.singletonList("年月"));
        head.add(Collections.singletonList("期数"));
        head.add(Collections.singletonList("费用项目"));
        head.add(Collections.singletonList("原始金额"));
        head.add(Collections.singletonList("实际金额"));
        head.add(Collections.singletonList("是否免租"));
        head.add(Collections.singletonList("是否递增"));
        head.add(Collections.singletonList("递增率"));
        head.add(Collections.singletonList("备注"));

        // 数据行
        List<List<Object>> dataList = new ArrayList<>();
        for (Bill fee : fees) {
            List<Object> row = new ArrayList<>();
            row.add(fee.getYearMonth());
            row.add(fee.getPeriodNum());
            row.add(fee.getFeeItemName());
            row.add(fee.getOriginalAmount());
            row.add(fee.getActualAmount());
            row.add(fee.getIsFree() != null && fee.getIsFree() == 1 ? "是" : "否");
            row.add(fee.getIsIncreaseApplied() != null && fee.getIsIncreaseApplied() == 1 ? "是" : "否");
            row.add(fee.getIncreaseRate());
            row.add(fee.getRemark());
            dataList.add(row);
        }

        com.alibaba.excel.EasyExcel.write(outputStream)
                .head(head)
                .sheet("月度费用分解_" + contractNo)
                .doWrite(dataList);

        return outputStream.toByteArray();
    }

    @Override
    public void updateFeeAmount(Long id, BigDecimal actualAmount) {
        Bill fee = this.getById(id);
        if (fee == null) {
            throw BusinessException.notFound("费用记录不存在");
        }
        fee.setActualAmount(actualAmount);
        this.updateById(fee);
    }

    @Lazy
    @Autowired
    private IContractPaymentPlanService paymentPlanService;

    @Autowired
    private IBaseFeeItemService baseFeeItemService;

    @Lazy
    @Autowired
    private ISalesReportService salesReportService;

    @Autowired
    private IContractPeriodCommissionService commissionService;

    @Autowired
    private IMerchantInfoService merchantInfoService;

    @Autowired
    private IAssetShopService assetShopService;

    @Autowired
    @Lazy
    private com.mallmanagesystem.joint.service.IBusinessSettlementService businessSettlementService;

    @Autowired
    private com.mallmanagesystem.joint.mapper.JointSettlementFeeMapper jointSettlementFeeMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> autoLinkFees(List<Long> feeIds) {
        List<Map<String, String>> failed = new ArrayList<>();
        int success = 0;

        List<Bill> fees = this.listByIds(feeIds);
        // 按 (contractId, yearMonth) 分组
        Map<String, List<Bill>> grouped = new LinkedHashMap<>();
        for (Bill fee : fees) {
            if (fee.getPaymentPlanId() != null) {
                failed.add(simpleMap(fee.getFeeItemName(), "已关联账单"));
                continue;
            }
            if (!"CONFIRMED".equals(fee.getStatus())) {
                failed.add(simpleMap(fee.getFeeItemName(), "尚未审核确认"));
                continue;
            }
            String key = fee.getContractId() + "_" + fee.getYearMonth();
            grouped.computeIfAbsent(key, k -> new ArrayList<>()).add(fee);
        }

        for (Map.Entry<String, List<Bill>> entry : grouped.entrySet()) {
            List<Bill> group = entry.getValue();
            Long contractId = group.get(0).getContractId();
            String yearMonth = group.get(0).getYearMonth();

            MerchantContract mc = merchantContractService.getById(contractId);
            if (mc != null) {
                // 租赁合同 → 匹配 contract_payment_plan
                List<ContractPaymentPlan> plans = paymentPlanService.list(
                    new LambdaQueryWrapper<ContractPaymentPlan>()
                        .eq(ContractPaymentPlan::getContractId, contractId)
                        .eq(ContractPaymentPlan::getStatus, "PENDING")
                        .isNotNull(ContractPaymentPlan::getBillNo)
                        .last("LIMIT 1"));
                if (plans.isEmpty()) {
                    for (Bill f : group) {
                        failed.add(simpleMap(f.getFeeItemName(), yearMonth + " 无可导入的待付账单，请先在收付计划生成账单"));
                    }
                } else {
                    ContractPaymentPlan plan = plans.get(0);
                    BigDecimal added = BigDecimal.ZERO;
                    for (Bill f : group) {
                        f.setPaymentPlanId(plan.getId());
                        f.setPeriodNum(plan.getPeriodNum());
                        f.setStatus("PENDING");
                        this.updateById(f);
                        if (f.getIsFree() == null || f.getIsFree() == 0) {
                            added = added.add(f.getActualAmount() != null ? f.getActualAmount() : BigDecimal.ZERO);
                        }
                        success++;
                    }
                    BigDecimal cur = plan.getPlanAmount() != null ? plan.getPlanAmount() : BigDecimal.ZERO;
                    paymentPlanService.update(new LambdaUpdateWrapper<ContractPaymentPlan>()
                        .eq(ContractPaymentPlan::getId, plan.getId())
                        .set(ContractPaymentPlan::getPlanAmount, cur.add(added)));
                }
            } else {
                // 联营合同 → 匹配 business_settlement
                List<com.mallmanagesystem.joint.entity.BusinessSettlement> settlements =
                    businessSettlementService.list(
                        new LambdaQueryWrapper<com.mallmanagesystem.joint.entity.BusinessSettlement>()
                            .eq(com.mallmanagesystem.joint.entity.BusinessSettlement::getContractId, contractId)
                            .last("LIMIT 1"));
                if (settlements.isEmpty()) {
                    for (Bill f : group) {
                        failed.add(simpleMap(f.getFeeItemName(), yearMonth + " 该联营合同无结算单，请先在联营结算模块生成结算单"));
                    }
                } else {
                    com.mallmanagesystem.joint.entity.BusinessSettlement settlement = settlements.get(0);
                    for (Bill f : group) {
                        com.mallmanagesystem.joint.entity.JointSettlementFee sf =
                            new com.mallmanagesystem.joint.entity.JointSettlementFee();
                        sf.setSettlementId(settlement.getId());
                        sf.setFeeItemId(f.getFeeItemId());
                        sf.setFeeItemName(f.getFeeItemName());
                        sf.setFeeAttribute("FEE");
                        sf.setCollectionMethod("CASH");
                        sf.setAmount(f.getActualAmount());
                        sf.setAffectsPayable(true);
                        jointSettlementFeeMapper.insert(sf);

                        f.setPaymentPlanId(settlement.getId());
                        f.setStatus("PENDING");
                        this.updateById(f);
                        success++;
                    }
                }
            }
        }

        Map<String, Object> result = new HashMap<>();
        result.put("success", success);
        result.put("failed", failed);
        return result;
    }

    private Map<String, String> simpleMap(String name, String reason) {
        Map<String, String> m = new LinkedHashMap<>();
        m.put("feeItemName", name);
        m.put("reason", reason);
        return m;
    }

    private VoucherEventType resolveVoucherEventType(Bill fee) {
        if ("RECEIVABLE".equals(fee.getDirection())) {
            if ("LEASE_FEE".equals(fee.getBillSource())) {
                return VoucherEventType.LEASE_RENT_BILL;
            }
            if ("UNIFIED_CASHIER".equals(fee.getBillSource())) {
                return VoucherEventType.LEASE_SALES_COLLECT;
            }
        }
        if ("PAYABLE".equals(fee.getDirection())) {
            return VoucherEventType.PAYMENT_IN;
        }
        return null;
    }
}
