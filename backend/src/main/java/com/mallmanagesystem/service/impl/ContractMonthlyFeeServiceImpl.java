package com.mallmanagesystem.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.mallmanagesystem.common.BusinessException;
import com.mallmanagesystem.dto.ManualFeeDTO;
import com.mallmanagesystem.dto.BatchFeeDTO;
import com.mallmanagesystem.dto.FeeImportDTO;
import com.mallmanagesystem.entity.*;
import com.mallmanagesystem.mapper.ContractMonthlyFeeMapper;
import com.mallmanagesystem.service.*;
import com.mallmanagesystem.service.IMerchantContractService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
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
public class ContractMonthlyFeeServiceImpl extends ServiceImpl<ContractMonthlyFeeMapper, ContractMonthlyFee> implements IContractMonthlyFeeService {

    private final IContractPeriodService periodService;
    private final IContractFeeItemService feeItemService;
    private final IContractFreePeriodService freePeriodService;
    private final IMerchantContractService merchantContractService;

    @Override
    public List<ContractMonthlyFee> getByContractId(Long contractId) {
        LambdaQueryWrapper<ContractMonthlyFee> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(ContractMonthlyFee::getContractId, contractId)
                .eq(ContractMonthlyFee::getDeleted, 0)
                .orderByAsc(ContractMonthlyFee::getYearMonth)
                .orderByAsc(ContractMonthlyFee::getPeriodNum);
        return this.list(queryWrapper);
    }

    @Override
    public List<ContractMonthlyFee> getByContractIdAndMonth(Long contractId, String yearMonth) {
        LambdaQueryWrapper<ContractMonthlyFee> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(ContractMonthlyFee::getContractId, contractId)
                .eq(ContractMonthlyFee::getYearMonth, yearMonth)
                .eq(ContractMonthlyFee::getDeleted, 0)
                .orderByAsc(ContractMonthlyFee::getFeeItemId);
        return this.list(queryWrapper);
    }

    @Override
    public List<ContractMonthlyFee> getByPeriodId(Long periodId) {
        LambdaQueryWrapper<ContractMonthlyFee> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(ContractMonthlyFee::getPeriodId, periodId)
                .eq(ContractMonthlyFee::getDeleted, 0)
                .orderByAsc(ContractMonthlyFee::getYearMonth);
        return this.list(queryWrapper);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean generateMonthlyFee(Long contractId) {
        if (contractId == null) {
            throw BusinessException.badRequest("合同ID不能为空");
        }

        // 删除旧的分解数据
        deleteByContractId(contractId);

        // 【P1修复】获取合同信息，取得租赁面积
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

        List<ContractMonthlyFee> monthlyFees = new ArrayList<>();
        int globalPeriodNum = 0;

        for (ContractPeriod period : periods) {
            // 获取该分段的费用项
            List<ContractFeeItem> feeItems = period.getFeeItems();
            if (feeItems == null || feeItems.isEmpty()) {
                feeItems = feeItemService.getByPeriodId(period.getId());
            }

            if (feeItems == null || feeItems.isEmpty()) {
                continue;
            }

            // 获取该分段的免租段
            List<ContractFreePeriod> freePeriods = period.getFreePeriods();
            if (freePeriods == null) {
                freePeriods = freePeriodService.getByPeriodId(period.getId());
            }

            // 计算付款周期（期数）
            String paymentCycle = period.getPaymentCycle();
            int cycleMonths = getCycleMonths(paymentCycle);

            // 生成分段时间范围内的月度费用
            LocalDate currentDate = period.getStartDate();
            LocalDate endDate = period.getEndDate();
            int periodMonthCount = 0;

            while (!currentDate.isAfter(endDate)) {
                YearMonth yearMonth = YearMonth.from(currentDate);
                LocalDate monthStart = yearMonth.atDay(1);
                LocalDate monthEnd = yearMonth.atEndOfMonth();

                // 计算当月实际计费天数
                int daysInMonth = yearMonth.lengthOfMonth();
                int actualDays = calculateActualDays(currentDate, endDate, monthStart, monthEnd);

                // 计算期数
                if (cycleMonths > 0 && periodMonthCount % cycleMonths == 0) {
                    globalPeriodNum++;
                }
                periodMonthCount++;

                // 计算出单日
                LocalDate billDate = calculateBillDate(period, yearMonth);

                // 计算应付截止日
                LocalDate dueDate = calculateDueDate(period, billDate);

                // 检查是否在免租期内
                ContractFreePeriod freePeriod = findFreePeriod(freePeriods, currentDate, currentDate);

                // 【P2修复】计算累计递增倍数（按年度累计）
                // 例如：年递增5%，第1年=1.0, 第2年=1.05, 第3年=1.1025
                BigDecimal compoundRate = calculateCompoundIncrease(period, currentDate);

                // 为每个费用项生成月度费用
                for (ContractFeeItem feeItem : feeItems) {
                    ContractMonthlyFee monthlyFee = new ContractMonthlyFee();
                    monthlyFee.setContractId(contractId);
                    monthlyFee.setFeeSource("CONTRACT"); // 设置费用来源
                    monthlyFee.setFeeType("NORMAL");     // 设置费用类型
                    monthlyFee.setPeriodId(period.getId());
                    monthlyFee.setYearMonth(yearMonth.toString());
                    monthlyFee.setPeriodNum(globalPeriodNum);
                    monthlyFee.setBillDate(billDate);
                    monthlyFee.setDueDate(dueDate);
                    monthlyFee.setFeeItemId(feeItem.getFeeItemId());
                    monthlyFee.setFeeItemName(feeItem.getFeeItemName());
                    monthlyFee.setCalcType(feeItem.getCalcType());
                    monthlyFee.setDaysInMonth(daysInMonth);
                    monthlyFee.setActualDays(actualDays);
                    monthlyFee.setStatus("PENDING");
                    monthlyFee.setPaidAmount(BigDecimal.ZERO);
                    monthlyFee.setDeleted(0);

                    // 【P1修复】计算金额时传入实际租赁面积
                    BigDecimal originalAmount = calculateAmount(feeItem, daysInMonth, actualDays, leaseArea);
                    monthlyFee.setOriginalAmount(originalAmount);

                    // 检查是否免租
                    boolean isFree = isFeeItemFree(freePeriod, feeItem.getFeeItemId(), currentDate);
                    monthlyFee.setIsFree(isFree ? 1 : 0);

                    if (isFree) {
                        monthlyFee.setActualAmount(BigDecimal.ZERO);
                    } else {
                        // 【P2修复】应用累计递增
                        BigDecimal actualAmount = originalAmount;
                        if (feeItem.getIsIncreaseEnabled() != null && feeItem.getIsIncreaseEnabled() == 1 && compoundRate.compareTo(BigDecimal.ONE) > 0) {
                            actualAmount = originalAmount.multiply(compoundRate);
                            monthlyFee.setIsIncreaseApplied(1);
                            monthlyFee.setIncreaseRate(period.getIncreaseValue());
                        }
                        monthlyFee.setActualAmount(actualAmount);
                    }

                    monthlyFee.setDiscountRate(BigDecimal.valueOf(100));
                    monthlyFees.add(monthlyFee);
                }

                // 移动到下个月
                currentDate = currentDate.plusMonths(1).withDayOfMonth(1);
            }
        }

        // 批量保存
        if (!monthlyFees.isEmpty()) {
            return this.saveBatch(monthlyFees);
        }

        return true;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deleteByContractId(Long contractId) {
        LambdaQueryWrapper<ContractMonthlyFee> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(ContractMonthlyFee::getContractId, contractId);
        return this.remove(queryWrapper);
    }

    @Override
    public List<Map<String, Object>> getMonthlySummary(Long contractId) {
        List<ContractMonthlyFee> fees = getByContractId(contractId);

        // 按年月分组汇总
        Map<String, BigDecimal> monthlyTotals = fees.stream()
                .collect(Collectors.groupingBy(
                        ContractMonthlyFee::getYearMonth,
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
        List<ContractMonthlyFee> fees = getByContractId(contractId);

        // 按费用项分组汇总
        Map<String, BigDecimal> feeItemTotals = fees.stream()
                .collect(Collectors.groupingBy(
                        ContractMonthlyFee::getFeeItemName,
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
     * 获取付款周期的月数
     */
    private int getCycleMonths(String paymentCycle) {
        if (paymentCycle == null) return 1;
        switch (paymentCycle) {
            case "MONTHLY": return 1;
            case "QUARTERLY": return 3;
            case "SEMI_ANNUAL": return 6;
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
     * 【P2修复】计算累计递增倍数
     * 例如：年递增5%，第1年=1.0, 第2年=1.05, 第3年=1.1025
     *
     * @param period      分段配置
     * @param currentDate 当前日期
     * @return 累计递增倍数
     */
    private BigDecimal calculateCompoundIncrease(ContractPeriod period, LocalDate currentDate) {
        // 检查是否启用递增
        if (!"PERCENT".equals(period.getIncreaseType()) || period.getIncreaseValue() == null) {
            return BigDecimal.ONE;
        }

        BigDecimal rate = period.getIncreaseValue().divide(BigDecimal.valueOf(100), 6, RoundingMode.HALF_UP);

        // 计算距分段起始的年数
        int yearsFromStart = (int) ChronoUnit.YEARS.between(period.getStartDate(), currentDate);

        if (yearsFromStart <= 0) {
            return BigDecimal.ONE;
        }

        // 计算累计递增倍数：(1 + rate) ^ years
        BigDecimal compound = BigDecimal.ONE;
        for (int y = 0; y < yearsFromStart; y++) {
            compound = compound.multiply(BigDecimal.ONE.add(rate));
        }

        return compound.setScale(6, RoundingMode.HALF_UP);
    }

    // ========== 手动费用录入相关方法 ==========

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ContractMonthlyFee addManualFee(ManualFeeDTO dto) {
        // 校验合同存在
        MerchantContract contract = merchantContractService.getById(dto.getContractId());
        if (contract == null) {
            throw BusinessException.notFound("合同不存在");
        }

        // 校验费用项目存在
        BaseFeeItem feeItem = baseFeeItemService.getById(dto.getFeeItemId());
        if (feeItem == null) {
            throw BusinessException.notFound("费用项目不存在");
        }

        // 创建费用记录
        ContractMonthlyFee monthlyFee = new ContractMonthlyFee();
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
        monthlyFee.setStatus("PENDING");
        monthlyFee.setPaidAmount(BigDecimal.ZERO);
        monthlyFee.setRemark(dto.getRemark());
        monthlyFee.setCreatedBy(getCurrentUsername());
        monthlyFee.setDeleted(0);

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
                ContractMonthlyFee monthlyFee = new ContractMonthlyFee();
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
                monthlyFee.setStatus("PENDING");
                monthlyFee.setPaidAmount(BigDecimal.ZERO);
                monthlyFee.setRemark(dto.getRemark());
                monthlyFee.setCreatedBy(getCurrentUsername());
                monthlyFee.setDeleted(0);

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
        ContractMonthlyFee fee = this.getById(feeId);
        if (fee == null) {
            throw BusinessException.notFound("费用记录不存在");
        }

        // 只能删除手动录入的费用
        if (!"MANUAL".equals(fee.getFeeSource())) {
            throw BusinessException.badRequest("只能删除手动录入的费用");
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
        LambdaQueryWrapper<ContractMonthlyFee> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(ContractMonthlyFee::getContractId, contract.getId())
               .eq(ContractMonthlyFee::getFeeItemId, feeItemId)
               .eq(ContractMonthlyFee::getFeeSource, "CONTRACT")
               .eq(ContractMonthlyFee::getDeleted, 0)
               .orderByDesc(ContractMonthlyFee::getYearMonth)
               .last("LIMIT 1");

        ContractMonthlyFee lastFee = this.getOne(wrapper);
        return lastFee != null && lastFee.getActualAmount() != null
               ? lastFee.getActualAmount()
               : BigDecimal.ZERO;
    }

    /**
     * 为手动费用生成账单
     */
    private void generateBillForManualFee(ContractMonthlyFee fee) {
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
                // 解析日期
                LocalDate billDate = LocalDate.parse(dto.getBillDate());
                LocalDate dueDate = LocalDate.parse(dto.getDueDate());

                // 获取合同和费用项目
                MerchantContract contract = merchantContractService.getById(dto.getContractId());
                BaseFeeItem feeItem = baseFeeItemService.getById(dto.getFeeItemId());

                // 创建费用记录
                ContractMonthlyFee fee = new ContractMonthlyFee();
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
                fee.setStatus("PENDING");
                fee.setPaidAmount(BigDecimal.ZERO);
                fee.setRemark(dto.getRemark());
                fee.setCreatedBy(getCurrentUsername());
                fee.setDeleted(0);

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

    @Autowired
    private IContractPaymentPlanService paymentPlanService;

    @Autowired
    private IBaseFeeItemService baseFeeItemService;
}
