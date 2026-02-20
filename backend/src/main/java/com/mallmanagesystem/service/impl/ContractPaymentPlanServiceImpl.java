package com.mallmanagesystem.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.mallmanagesystem.common.BusinessException;
import com.mallmanagesystem.entity.*;
import com.mallmanagesystem.dto.ManualPlanDTO;
import com.mallmanagesystem.dto.PaymentRegisterDTO;
import com.mallmanagesystem.mapper.ContractPaymentPlanMapper;
import com.mallmanagesystem.service.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 应收应付计划Service实现类
 *
 * @author system
 * @version 1.0.0
 * @since 2026-02-16
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ContractPaymentPlanServiceImpl extends ServiceImpl<ContractPaymentPlanMapper, ContractPaymentPlan> implements IContractPaymentPlanService {

    private final IContractPeriodService periodService;
    private final IContractMonthlyFeeService monthlyFeeService;
    private final IMerchantContractService merchantContractService;

    @Override
    public List<ContractPaymentPlan> getByContractId(Long contractId) {
        LambdaQueryWrapper<ContractPaymentPlan> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(ContractPaymentPlan::getContractId, contractId)
                .eq(ContractPaymentPlan::getDeleted, 0)
                .orderByAsc(ContractPaymentPlan::getPlanDate);
        return this.list(queryWrapper);
    }

    @Override
    public List<ContractPaymentPlan> getByStatus(String status) {
        LambdaQueryWrapper<ContractPaymentPlan> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(ContractPaymentPlan::getStatus, status)
                .eq(ContractPaymentPlan::getDeleted, 0)
                .orderByAsc(ContractPaymentPlan::getDueDate);
        return this.list(queryWrapper);
    }

    @Override
    public List<ContractPaymentPlan> getOverduePlans() {
        LocalDate today = LocalDate.now();
        LambdaQueryWrapper<ContractPaymentPlan> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(ContractPaymentPlan::getDeleted, 0)
                .in(ContractPaymentPlan::getStatus, "PENDING", "PARTIAL")
                .lt(ContractPaymentPlan::getDueDate, today);
        return this.list(queryWrapper);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean generatePaymentPlan(Long contractId) {
        if (contractId == null) {
            throw BusinessException.badRequest("合同ID不能为空");
        }

        // 删除旧计划
        deleteByContractId(contractId);

        // 获取分段配置
        List<ContractPeriod> periods = periodService.getPeriodsByContractId(contractId);
        if (periods == null || periods.isEmpty()) {
            log.warn("合同{}没有分段配置，无法生成收付计划", contractId);
            return true;
        }

        // 获取月度费用数据
        List<ContractMonthlyFee> monthlyFees = monthlyFeeService.getByContractId(contractId);
        if (monthlyFees == null || monthlyFees.isEmpty()) {
            log.warn("合同{}没有月度费用数据，请先生成月度费用分解", contractId);
            return true;
        }

        // 按期数分组汇总
        Map<Integer, List<ContractMonthlyFee>> feesByPeriod = monthlyFees.stream()
                .filter(f -> f.getIsFree() == 0 || f.getIsFree() == null)
                .collect(Collectors.groupingBy(
                        f -> f.getPeriodNum() != null ? f.getPeriodNum() : 1,
                        LinkedHashMap::new,
                        Collectors.toList()
                ));

        List<ContractPaymentPlan> plans = new ArrayList<>();

        for (Map.Entry<Integer, List<ContractMonthlyFee>> entry : feesByPeriod.entrySet()) {
            int periodNum = entry.getKey();
            List<ContractMonthlyFee> fees = entry.getValue();

            if (fees.isEmpty()) {
                continue;
            }

            // 计算计划金额
            BigDecimal planAmount = fees.stream()
                    .map(f -> f.getActualAmount() != null ? f.getActualAmount() : BigDecimal.ZERO)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);

            // 获取出单日和截止日
            LocalDate billDate = fees.get(0).getBillDate();
            LocalDate dueDate = fees.get(0).getDueDate();

            // 计算费用周期
            LocalDate periodStart = fees.stream()
                    .map(f -> {
                        String ym = f.getYearMonth();
                        return LocalDate.of(Integer.parseInt(ym.substring(0, 4)), Integer.parseInt(ym.substring(5, 7)), 1);
                    })
                    .min(LocalDate::compareTo)
                    .orElse(null);

            LocalDate periodEnd = fees.stream()
                    .map(f -> {
                        String ym = f.getYearMonth();
                        int year = Integer.parseInt(ym.substring(0, 4));
                        int month = Integer.parseInt(ym.substring(5, 7));
                        return LocalDate.of(year, month, 1).plusMonths(1).minusDays(1);
                    })
                    .max(LocalDate::compareTo)
                    .orElse(null);

            ContractPaymentPlan plan = new ContractPaymentPlan();
            plan.setContractId(contractId);
            plan.setPeriodNum(periodNum);
            plan.setBillDate(billDate);
            plan.setPlanDate(billDate != null ? billDate : LocalDate.now());
            plan.setDueDate(dueDate);
            plan.setPeriodStart(periodStart);
            plan.setPeriodEnd(periodEnd);
            plan.setPlanAmount(planAmount);
            plan.setPaidAmount(BigDecimal.ZERO);
            plan.setLateFeeAmount(BigDecimal.ZERO);
            plan.setStatus("PENDING");
            plan.setOverdueDays(0);
            plan.setDeleted(0);

            plans.add(plan);
        }

        // 批量保存
        if (!plans.isEmpty()) {
            return this.saveBatch(plans);
        }

        return true;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean registerPayment(Long id, BigDecimal paidAmount, BigDecimal lateFeeAmount) {
        if (id == null) {
            throw BusinessException.badRequest("计划ID不能为空");
        }

        ContractPaymentPlan plan = this.getById(id);
        if (plan == null || plan.getDeleted() == 1) {
            throw BusinessException.notFound("计划不存在");
        }

        // 更新已付金额
        BigDecimal currentPaid = plan.getPaidAmount() != null ? plan.getPaidAmount() : BigDecimal.ZERO;
        BigDecimal newPaidAmount = currentPaid.add(paidAmount != null ? paidAmount : BigDecimal.ZERO);

        // 更新滞纳金
        BigDecimal newLateFee = lateFeeAmount != null ? lateFeeAmount : BigDecimal.ZERO;

        // 判断状态
        String newStatus;
        BigDecimal planAmount = plan.getPlanAmount() != null ? plan.getPlanAmount() : BigDecimal.ZERO;
        if (newPaidAmount.compareTo(planAmount) >= 0) {
            newStatus = "PAID";
        } else if (newPaidAmount.compareTo(BigDecimal.ZERO) > 0) {
            newStatus = "PARTIAL";
        } else {
            newStatus = plan.getStatus();
        }

        // 更新计划
        LambdaUpdateWrapper<ContractPaymentPlan> updateWrapper = new LambdaUpdateWrapper<>();
        updateWrapper.eq(ContractPaymentPlan::getId, id)
                .set(ContractPaymentPlan::getPaidAmount, newPaidAmount)
                .set(ContractPaymentPlan::getLateFeeAmount, newLateFee)
                .set(ContractPaymentPlan::getStatus, newStatus)
                .set(ContractPaymentPlan::getPaidTime, LocalDateTime.now())
                .set(ContractPaymentPlan::getOverdueDays, 0);

        return this.update(updateWrapper);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deleteByContractId(Long contractId) {
        LambdaQueryWrapper<ContractPaymentPlan> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(ContractPaymentPlan::getContractId, contractId);
        return this.remove(queryWrapper);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int updateOverdueStatus() {
        LocalDate today = LocalDate.now();
        List<ContractPaymentPlan> overduePlans = getOverduePlans();

        int count = 0;
        for (ContractPaymentPlan plan : overduePlans) {
            // 计算逾期天数
            int overdueDays = (int) ChronoUnit.DAYS.between(plan.getDueDate(), today);

            // 计算滞纳金
            BigDecimal lateFee = calculateLateFee(plan);

            // 更新状态
            LambdaUpdateWrapper<ContractPaymentPlan> updateWrapper = new LambdaUpdateWrapper<>();
            updateWrapper.eq(ContractPaymentPlan::getId, plan.getId())
                    .set(ContractPaymentPlan::getStatus, "OVERDUE")
                    .set(ContractPaymentPlan::getOverdueDays, overdueDays)
                    .set(ContractPaymentPlan::getLateFeeAmount, lateFee);

            if (this.update(updateWrapper)) {
                count++;
            }
        }

        return count;
    }

    @Override
    public BigDecimal calculateLateFee(ContractPaymentPlan plan) {
        if (plan == null || plan.getDueDate() == null) {
            return BigDecimal.ZERO;
        }

        LocalDate today = LocalDate.now();
        if (!today.isAfter(plan.getDueDate())) {
            return BigDecimal.ZERO;
        }

        int rawOverdueDays = (int) ChronoUnit.DAYS.between(plan.getDueDate(), today);
        if (rawOverdueDays <= 0) {
            return BigDecimal.ZERO;
        }

        // 【P3修复】从分段配置读取滞纳金规则
        int graceDays = 3;           // 默认宽限3天
        String feeType = "PERCENT_DAILY";  // 默认按日比例
        BigDecimal feeValue = BigDecimal.valueOf(0.0005); // 默认0.05%/天
        BigDecimal feeCap = null;    // 默认无上限

        // 查找对应的分段配置
        ContractPeriod period = findPeriodForPlan(plan);
        if (period != null && period.getLateFeeEnabled() != null && period.getLateFeeEnabled() == 1) {
            graceDays = period.getGraceDays() != null ? period.getGraceDays() : 3;
            feeType = period.getLateFeeType() != null ? period.getLateFeeType() : "PERCENT_DAILY";
            feeValue = period.getLateFeeValue() != null ? period.getLateFeeValue() : BigDecimal.valueOf(0.0005);
            feeCap = period.getLateFeeCap();
        }

        // 应用宽限期
        int overdueDays = Math.max(0, rawOverdueDays - graceDays);
        if (overdueDays <= 0) {
            return BigDecimal.ZERO;
        }

        BigDecimal planAmount = plan.getPlanAmount() != null ? plan.getPlanAmount() : BigDecimal.ZERO;
        BigDecimal lateFee;

        // 根据滞纳金类型计算
        switch (feeType) {
            case "FIXED":
                // 固定金额
                lateFee = feeValue;
                break;
            case "PERCENT_ONCE":
                // 一次性比例
                lateFee = planAmount.multiply(feeValue);
                break;
            case "PERCENT_DAILY":
            default:
                // 每日比例（默认）
                lateFee = planAmount.multiply(feeValue).multiply(BigDecimal.valueOf(overdueDays));
                break;
        }

        // 应用上限
        if (feeCap != null && lateFee.compareTo(feeCap) > 0) {
            lateFee = feeCap;
        }

        return lateFee.setScale(2, RoundingMode.HALF_UP);
    }

    /**
     * 【P3修复】根据计划查找对应的分段配置
     */
    private ContractPeriod findPeriodForPlan(ContractPaymentPlan plan) {
        if (plan == null || plan.getContractId() == null || plan.getPeriodStart() == null) {
            return null;
        }

        // 获取合同的所有分段
        List<ContractPeriod> periods = periodService.getPeriodsByContractId(plan.getContractId());
        if (periods == null || periods.isEmpty()) {
            return null;
        }

        // 找到包含费用周期开始日期的分段
        for (ContractPeriod period : periods) {
            if (period.getStartDate() != null && period.getEndDate() != null) {
                if (!plan.getPeriodStart().isBefore(period.getStartDate()) &&
                    !plan.getPeriodStart().isAfter(period.getEndDate())) {
                    return period;
                }
            }
        }

        return null;
    }

    @Override
    public Map<String, Object> getPlanSummary(Long contractId) {
        List<ContractPaymentPlan> plans = getByContractId(contractId);

        Map<String, Object> summary = new HashMap<>();

        // 总计划金额
        BigDecimal totalPlanAmount = plans.stream()
                .map(p -> p.getPlanAmount() != null ? p.getPlanAmount() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        // 总已付金额
        BigDecimal totalPaidAmount = plans.stream()
                .map(p -> p.getPaidAmount() != null ? p.getPaidAmount() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        // 总滞纳金
        BigDecimal totalLateFee = plans.stream()
                .map(p -> p.getLateFeeAmount() != null ? p.getLateFeeAmount() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        // 各状态数量
        Map<String, Long> statusCount = plans.stream()
                .collect(Collectors.groupingBy(
                        p -> p.getStatus() != null ? p.getStatus() : "PENDING",
                        Collectors.counting()
                ));

        // 逾期计划数
        long overdueCount = plans.stream()
                .filter(p -> "OVERDUE".equals(p.getStatus()))
                .count();

        summary.put("totalPlanAmount", totalPlanAmount);
        summary.put("totalPaidAmount", totalPaidAmount);
        summary.put("totalLateFee", totalLateFee);
        summary.put("remainingAmount", totalPlanAmount.subtract(totalPaidAmount));
        summary.put("statusCount", statusCount);
        summary.put("overdueCount", overdueCount);
        summary.put("totalPlans", plans.size());

        return summary;
    }

    // ========== 新增方法 ==========

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean generateFirstPeriodPlan(Long contractId) {
        if (contractId == null) {
            return false;
        }

        // 获取月度费用数据
        List<ContractMonthlyFee> monthlyFees = monthlyFeeService.getByContractId(contractId);
        if (monthlyFees == null || monthlyFees.isEmpty()) {
            log.warn("合同无月度费用数据，无法生成首期账单, contractId={}", contractId);
            return false;
        }

        // 获取合同信息
        MerchantContract contract = merchantContractService.getById(contractId);
        if (contract == null) {
            log.warn("合同不存在, contractId={}", contractId);
            return false;
        }

        // 过滤免租费用，只取 periodNum=1 的数据
        List<ContractMonthlyFee> firstPeriodFees = monthlyFees.stream()
                .filter(f -> f.getPeriodNum() != null && f.getPeriodNum() == 1 && (f.getIsFree() == null || f.getIsFree() == 0))
                .collect(Collectors.toList());

        if (firstPeriodFees.isEmpty()) {
            log.info("首期全部免租，无需生成账单, contractId={}", contractId);
            return true;
        }

        // 汇总首期费用
        BigDecimal planAmount = firstPeriodFees.stream()
                .map(f -> f.getActualAmount() != null ? f.getActualAmount() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        if (planAmount.compareTo(BigDecimal.ZERO) <= 0) {
            log.info("首期费用为0，无需生成账单, contractId={}", contractId);
            return true;
        }

        // 取首期的出单日和截止日
        ContractMonthlyFee firstFee = firstPeriodFees.get(0);

        // 生成账单编号
        String billNo = generateBillNo();

        // 创建首期应付计划
        ContractPaymentPlan plan = new ContractPaymentPlan();
        plan.setBillNo(billNo);
        plan.setFeeSource("CONTRACT");
        plan.setContractId(contractId);
        plan.setContractNo(contract.getContractNo());
        plan.setMerchantName(contract.getMerchantName());
        plan.setAssetName(contract.getAssetName());
        plan.setPeriodNum(1);
        plan.setBillDate(firstFee.getBillDate());
        plan.setPlanDate(LocalDate.now());
        plan.setDueDate(firstFee.getDueDate());
        plan.setPeriodStart(firstFee.getYearMonth() != null ? parseYearMonth(firstFee.getYearMonth()) : null);
        plan.setPeriodEnd(plan.getPeriodStart());
        plan.setPlanAmount(planAmount);
        plan.setPaidAmount(BigDecimal.ZERO);
        plan.setLateFeeAmount(BigDecimal.ZERO);
        plan.setStatus("PENDING");
        plan.setOverdueDays(0);
        plan.setDeleted(0);

        boolean saved = this.save(plan);

        // 更新月度费用的关联
        if (saved) {
            for (ContractMonthlyFee fee : firstPeriodFees) {
                fee.setPaymentPlanId(plan.getId());
                monthlyFeeService.updateById(fee);
            }
        }

        return saved;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ContractPaymentPlan generateManualPlan(ManualPlanDTO dto) {
        if (dto.getContractId() == null) {
            throw BusinessException.badRequest("合同ID不能为空");
        }

        // 获取合同信息
        MerchantContract contract = merchantContractService.getById(dto.getContractId());
        if (contract == null) {
            throw BusinessException.notFound("合同不存在");
        }

        List<ContractMonthlyFee> feesToBill = new ArrayList<>();

        if (dto.getMonthlyFeeIds() != null && !dto.getMonthlyFeeIds().isEmpty()) {
            // 按费用ID列表获取
            for (Long feeId : dto.getMonthlyFeeIds()) {
                ContractMonthlyFee fee = monthlyFeeService.getById(feeId);
                if (fee == null) {
                    throw BusinessException.notFound("费用记录不存在: " + feeId);
                }
                if (!dto.getContractId().equals(fee.getContractId())) {
                    throw BusinessException.badRequest("费用不属于该合同: " + feeId);
                }
                if (fee.getPaymentPlanId() != null) {
                    throw BusinessException.badRequest("费用已关联账单: " + feeId);
                }
                feesToBill.add(fee);
            }
        } else if (dto.getPeriodNum() != null) {
            // 按期数获取
            List<ContractMonthlyFee> allFees = monthlyFeeService.getByContractId(dto.getContractId());
            feesToBill = allFees.stream()
                    .filter(f -> dto.getPeriodNum().equals(f.getPeriodNum()) && f.getPaymentPlanId() == null)
                    .collect(Collectors.toList());
        } else if (dto.getYearMonth() != null) {
            // 按月份获取
            List<ContractMonthlyFee> allFees = monthlyFeeService.getByContractIdAndMonth(dto.getContractId(), dto.getYearMonth());
            feesToBill = allFees.stream()
                    .filter(f -> f.getPaymentPlanId() == null)
                    .collect(Collectors.toList());
        } else {
            throw BusinessException.badRequest("请指定费用ID列表、期数或月份");
        }

        if (feesToBill.isEmpty()) {
            throw BusinessException.badRequest("没有可生成账单的费用");
        }

        // 汇总费用金额
        BigDecimal planAmount = feesToBill.stream()
                .map(f -> f.getActualAmount() != null ? f.getActualAmount() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        if (planAmount.compareTo(BigDecimal.ZERO) <= 0) {
            throw BusinessException.badRequest("费用金额为0，无需生成账单");
        }

        // 取第一个费用的日期信息
        ContractMonthlyFee firstFee = feesToBill.get(0);

        // 生成账单编号
        String billNo = generateBillNo();

        // 创建账单
        ContractPaymentPlan plan = new ContractPaymentPlan();
        plan.setBillNo(billNo);
        plan.setFeeSource("MANUAL");
        plan.setContractId(dto.getContractId());
        plan.setContractNo(contract.getContractNo());
        plan.setMerchantName(contract.getMerchantName());
        plan.setAssetName(contract.getAssetName());
        plan.setPeriodNum(firstFee.getPeriodNum());
        plan.setBillDate(firstFee.getBillDate());
        plan.setPlanDate(LocalDate.now());
        plan.setDueDate(firstFee.getDueDate());
        plan.setPeriodStart(firstFee.getYearMonth() != null ? parseYearMonth(firstFee.getYearMonth()) : null);
        plan.setPeriodEnd(plan.getPeriodStart());
        plan.setPlanAmount(planAmount);
        plan.setPaidAmount(BigDecimal.ZERO);
        plan.setLateFeeAmount(BigDecimal.ZERO);
        plan.setStatus("PENDING");
        plan.setOverdueDays(0);
        plan.setDeleted(0);

        boolean saved = this.save(plan);

        // 更新月度费用的关联
        if (saved) {
            for (ContractMonthlyFee fee : feesToBill) {
                fee.setPaymentPlanId(plan.getId());
                monthlyFeeService.updateById(fee);
            }
        }

        return plan;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean registerPayment(PaymentRegisterDTO dto) {
        return registerPayment(dto.getPlanId(), dto.getPaidAmount(), dto.getLateFeeAmount());
    }

    @Override
    public Page<ContractPaymentPlan> getGlobalPlanPage(Page<ContractPaymentPlan> page, String status, String contractNo, String merchantName, String dueDateStart, String dueDateEnd) {
        LambdaQueryWrapper<ContractPaymentPlan> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(ContractPaymentPlan::getDeleted, 0);

        if (status != null && !status.isEmpty()) {
            wrapper.eq(ContractPaymentPlan::getStatus, status);
        }
        if (contractNo != null && !contractNo.isEmpty()) {
            wrapper.like(ContractPaymentPlan::getContractNo, contractNo);
        }
        if (merchantName != null && !merchantName.isEmpty()) {
            wrapper.like(ContractPaymentPlan::getMerchantName, merchantName);
        }
        if (dueDateStart != null && !dueDateStart.isEmpty()) {
            wrapper.ge(ContractPaymentPlan::getDueDate, LocalDate.parse(dueDateStart));
        }
        if (dueDateEnd != null && !dueDateEnd.isEmpty()) {
            wrapper.le(ContractPaymentPlan::getDueDate, LocalDate.parse(dueDateEnd));
        }

        wrapper.orderByDesc(ContractPaymentPlan::getCreateTime);

        return this.page(page, wrapper);
    }

    @Override
    public Map<String, Object> getGlobalOverdueSummary() {
        List<ContractPaymentPlan> overduePlans = getOverduePlans();

        BigDecimal totalOverdueAmount = overduePlans.stream()
                .map(p -> p.getPlanAmount() != null ? p.getPlanAmount().subtract(p.getPaidAmount() != null ? p.getPaidAmount() : BigDecimal.ZERO) : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal totalLateFee = overduePlans.stream()
                .map(p -> p.getLateFeeAmount() != null ? p.getLateFeeAmount() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        Map<String, Object> summary = new HashMap<>();
        summary.put("totalOverdueAmount", totalOverdueAmount);
        summary.put("overdueCount", overduePlans.size());
        summary.put("totalLateFee", totalLateFee);

        return summary;
    }

    /**
     * 生成账单编号: BILL-YYYYMM-NNNN
     */
    private String generateBillNo() {
        String prefix = "BILL-" + LocalDate.now().format(java.time.format.DateTimeFormatter.ofPattern("yyyyMM"));

        // 查询当月最大序号
        LambdaQueryWrapper<ContractPaymentPlan> wrapper = new LambdaQueryWrapper<>();
        wrapper.likeRight(ContractPaymentPlan::getBillNo, prefix)
               .orderByDesc(ContractPaymentPlan::getBillNo)
               .last("LIMIT 1");

        ContractPaymentPlan lastPlan = this.getOne(wrapper);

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

    /**
     * 解析年月字符串为日期
     */
    private LocalDate parseYearMonth(String yearMonth) {
        if (yearMonth == null || yearMonth.length() != 7) {
            return null;
        }
        try {
            int year = Integer.parseInt(yearMonth.substring(0, 4));
            int month = Integer.parseInt(yearMonth.substring(5, 7));
            return LocalDate.of(year, month, 1);
        } catch (Exception e) {
            return null;
        }
    }
}
