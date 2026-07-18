package com.mallmanagesystem.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.mallmanagesystem.common.BusinessException;
import com.mallmanagesystem.entity.*;
import com.mallmanagesystem.dto.BatchPaymentRegisterDTO;
import com.mallmanagesystem.dto.BillAdjustDTO;
import com.mallmanagesystem.dto.ManualPlanDTO;
import com.mallmanagesystem.dto.PaymentRegisterDTO;
import com.mallmanagesystem.mapper.BillMapper;
import com.mallmanagesystem.mapper.ContractPaymentPlanMapper;
import com.mallmanagesystem.mapper.MerchantBrandMapper;
import com.mallmanagesystem.mapper.MerchantInfoMapper;
import com.mallmanagesystem.notification.NotificationHelper;
import com.mallmanagesystem.service.*;
import com.mallmanagesystem.util.DataScopeHelper;
import com.mallmanagesystem.util.SecurityUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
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
    private final IBillService monthlyFeeService;
    private final IMerchantContractService merchantContractService;
    private final NotificationHelper notificationHelper;
    private final IPaymentVoucherService voucherService;
    private final IMerchantPrepaymentService prepaymentService;
    private final DataScopeHelper dataScopeHelper;

    @Autowired
    private BillMapper billMapper;

    @Autowired
    private MerchantBrandMapper merchantBrandMapper;

    @Autowired
    private MerchantInfoMapper merchantInfoMapper;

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
        dataScopeHelper.applyTo(queryWrapper);
        return this.list(queryWrapper);
    }

    @Override
    public List<ContractPaymentPlan> getOverduePlans() {
        LocalDate today = LocalDate.now();
        LambdaQueryWrapper<ContractPaymentPlan> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(ContractPaymentPlan::getDeleted, 0)
                .isNotNull(ContractPaymentPlan::getBillNo)
                .in(ContractPaymentPlan::getStatus, "PENDING", "PARTIAL")
                .lt(ContractPaymentPlan::getDueDate, today);
        dataScopeHelper.applyTo(queryWrapper);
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
        List<Bill> monthlyFees = monthlyFeeService.getByContractId(contractId);
        if (monthlyFees == null || monthlyFees.isEmpty()) {
            log.warn("合同{}没有月度费用数据，请先生成月度费用分解", contractId);
            return true;
        }

        // 获取合同详情（含 JOIN 字段 assetName 等）
        com.mallmanagesystem.vo.ContractDetailVO contractDetail = merchantContractService.getContractDetail(contractId);
        String assetName = contractDetail != null ? contractDetail.getAssetName() : null;
        String contractNo = contractDetail != null ? contractDetail.getContractNo() : null;
        String merchantName = contractDetail != null ? getMerchantNameById(contractDetail.getMerchantId()) : null;
        String brandName = contractDetail != null ? getBrandNameById(contractDetail.getMainBrandId()) : null;

        // 按期数+收费主体分组汇总（同一期数下不同收费主体分别出账单）
        Map<String, List<Bill>> feesByPeriodAndCompany = monthlyFees.stream()
                .filter(f -> f.getIsFree() == 0 || f.getIsFree() == null)
                .collect(Collectors.groupingBy(
                        f -> {
                            int pn = f.getPeriodNum() != null ? f.getPeriodNum() : 1;
                            Long scId = f.getSignCompanyId();
                            return pn + "_" + (scId != null ? scId : 0);
                        },
                        LinkedHashMap::new,
                        Collectors.toList()
                ));

        List<ContractPaymentPlan> plans = new ArrayList<>();

        for (Map.Entry<String, List<Bill>> entry : feesByPeriodAndCompany.entrySet()) {
            List<Bill> fees = entry.getValue();

            if (fees.isEmpty()) {
                continue;
            }

            // 从分组 key 解析期数和收费主体
            String[] keyParts = entry.getKey().split("_");
            int periodNum = Integer.parseInt(keyParts[0]);
            Long signCompanyId = fees.get(0).getSignCompanyId();
            String signCompanyName = fees.get(0).getSignCompanyName();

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
            plan.setContractNo(contractNo);
            plan.setMerchantName(merchantName);
            plan.setBrandName(brandName);
            plan.setAssetName(assetName);
            plan.setPeriodNum(periodNum);
            plan.setSignCompanyId(signCompanyId);
            plan.setSignCompanyName(signCompanyName);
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

        // 状态校验：只有已确认或部分付款状态才能登记收款
        if (!"CONFIRMED".equals(plan.getStatus()) && !"PARTIAL".equals(plan.getStatus())) {
            throw BusinessException.badRequest("账单未确认，无法登记收款。请先完成审批流程。");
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

        boolean updated = this.update(updateWrapper);

        // 同步关联费用的状态
        if (updated && ("PAID".equals(newStatus) || "PARTIAL".equals(newStatus))) {
            List<Bill> linkedFees = billMapper.selectList(
                    new LambdaQueryWrapper<Bill>()
                            .eq(Bill::getPaymentPlanId, id)
                            .eq(Bill::getDeleted, 0));
            for (Bill fee : linkedFees) {
                fee.setStatus(newStatus);
                if ("PAID".equals(newStatus)) {
                    fee.setPaidAmount(fee.getActualAmount());
                    fee.setPaidTime(LocalDateTime.now());
                }
                billMapper.updateById(fee);
            }
        }

        if (updated && "PAID".equals(newStatus)) {
            String bizNo = plan.getBillNo() != null ? plan.getBillNo() : plan.getContractNo();
            notificationHelper.notify("BILL_CONFIRMED", id, bizNo);
        }

        return updated;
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
                // 同步关联费用为 OVERDUE（已付清的除外）
                List<Bill> linkedFees = billMapper.selectList(
                        new LambdaQueryWrapper<Bill>()
                                .eq(Bill::getPaymentPlanId, plan.getId())
                                .eq(Bill::getDeleted, 0)
                                .ne(Bill::getStatus, "PAID"));
                for (Bill fee : linkedFees) {
                    fee.setStatus("OVERDUE");
                    billMapper.updateById(fee);
                }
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

        // 从分段配置读取滞纳金规则
        ContractPeriod period = findPeriodForPlan(plan);
        // 未找到分段配置或未开启滞纳金 → 不计算
        if (period == null || period.getLateFeeEnabled() == null || period.getLateFeeEnabled() != 1) {
            return BigDecimal.ZERO;
        }

        int graceDays = period.getGraceDays() != null ? period.getGraceDays() : 3;
        String feeType = period.getLateFeeType() != null ? period.getLateFeeType() : "PERCENT_DAILY";
        BigDecimal feeValue = period.getLateFeeValue() != null ? period.getLateFeeValue() : BigDecimal.valueOf(0.0005);
        BigDecimal feeCap = period.getLateFeeCap();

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
        List<Bill> monthlyFees = monthlyFeeService.getByContractId(contractId);
        if (monthlyFees == null || monthlyFees.isEmpty()) {
            log.warn("合同无月度费用数据，无法生成首期账单, contractId={}", contractId);
            return false;
        }

        // 获取合同详情（含 JOIN 字段 assetName、merchantName 等）
        com.mallmanagesystem.vo.ContractDetailVO contractDetail = merchantContractService.getContractDetail(contractId);
        if (contractDetail == null) {
            log.warn("合同不存在, contractId={}", contractId);
            return false;
        }

        // 过滤免租费用，只取 periodNum=1 的数据
        List<Bill> firstPeriodFees = monthlyFees.stream()
                .filter(f -> f.getPeriodNum() != null && f.getPeriodNum() == 1 && (f.getIsFree() == null || f.getIsFree() == 0))
                .collect(Collectors.toList());

        if (firstPeriodFees.isEmpty()) {
            log.info("首期全部免租，无需生成账单, contractId={}", contractId);
            return true;
        }

        // 按收费主体分组（同一期数下不同收费主体分别出账单）
        Map<String, List<Bill>> feesByCompany = firstPeriodFees.stream()
                .collect(Collectors.groupingBy(
                        f -> f.getSignCompanyId() != null ? f.getSignCompanyId().toString() : "0",
                        LinkedHashMap::new,
                        Collectors.toList()
                ));

        // 查找已存在的第1期预计划
        LambdaQueryWrapper<ContractPaymentPlan> existingWrapper = new LambdaQueryWrapper<>();
        existingWrapper.eq(ContractPaymentPlan::getContractId, contractId)
                .eq(ContractPaymentPlan::getPeriodNum, 1)
                .eq(ContractPaymentPlan::getDeleted, 0);
        List<ContractPaymentPlan> existingPlans = this.list(existingWrapper);

        String merchantName = getMerchantNameById(contractDetail.getMerchantId());
        String brandName = getBrandNameById(contractDetail.getMainBrandId());

        for (Map.Entry<String, List<Bill>> entry : feesByCompany.entrySet()) {
            List<Bill> companyFees = entry.getValue();
            if (companyFees.isEmpty()) {
                continue;
            }

            Long signCompanyId = companyFees.get(0).getSignCompanyId();
            String signCompanyName = companyFees.get(0).getSignCompanyName();

            // 计算该公司的费用总额
            BigDecimal planAmount = companyFees.stream()
                    .map(f -> f.getActualAmount() != null ? f.getActualAmount() : BigDecimal.ZERO)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);

            if (planAmount.compareTo(BigDecimal.ZERO) <= 0) {
                continue;
            }

            String billNo = generateBillNo();

            // 查找匹配的预计划（按 signCompanyId 匹配）
            ContractPaymentPlan matchedExisting = null;
            for (ContractPaymentPlan ep : existingPlans) {
                if (signCompanyId != null && signCompanyId.equals(ep.getSignCompanyId())) {
                    matchedExisting = ep;
                    break;
                } else if (signCompanyId == null && ep.getSignCompanyId() == null) {
                    matchedExisting = ep;
                    break;
                }
            }

            ContractPaymentPlan plan;
            if (matchedExisting != null) {
                // 升级预计划为正式账单
                plan = matchedExisting;
                LambdaUpdateWrapper<ContractPaymentPlan> upgradeWrapper = new LambdaUpdateWrapper<>();
                upgradeWrapper.eq(ContractPaymentPlan::getId, matchedExisting.getId())
                        .set(ContractPaymentPlan::getBillNo, billNo)
                        .set(ContractPaymentPlan::getFeeSource, "CONTRACT")
                        .set(ContractPaymentPlan::getContractNo, contractDetail.getContractNo())
                        .set(ContractPaymentPlan::getMerchantName, merchantName)
                        .set(ContractPaymentPlan::getAssetName, contractDetail.getAssetName())
                        .set(ContractPaymentPlan::getPlanDate, LocalDate.now())
                        .set(ContractPaymentPlan::getPlanAmount, planAmount);
                this.update(upgradeWrapper);
                log.info("首期预计划已升级为正式账单, contractId={}, signCompanyId={}, planId={}, billNo={}",
                        contractId, signCompanyId, matchedExisting.getId(), billNo);
            } else {
                // 新建正式账单
                Bill firstFee = companyFees.get(0);
                plan = new ContractPaymentPlan();
                plan.setBillNo(billNo);
                plan.setFeeSource("CONTRACT");
                plan.setContractId(contractId);
                plan.setContractNo(contractDetail.getContractNo());
                plan.setMerchantName(merchantName);
                plan.setBrandName(brandName);
                plan.setAssetName(contractDetail.getAssetName());
                plan.setPeriodNum(1);
                plan.setSignCompanyId(signCompanyId);
                plan.setSignCompanyName(signCompanyName);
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
                this.save(plan);
                log.info("首期正式账单已新建, contractId={}, signCompanyId={}, planId={}, billNo={}",
                        contractId, signCompanyId, plan.getId(), billNo);
            }

            // 更新该组月度费用的关联
            for (Bill fee : companyFees) {
                fee.setPaymentPlanId(plan.getId());
                monthlyFeeService.updateById(fee);
            }
        }

        return true;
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

        List<Bill> feesToBill = new ArrayList<>();

        if (dto.getMonthlyFeeIds() != null && !dto.getMonthlyFeeIds().isEmpty()) {
            // 按费用ID列表获取
            for (Long feeId : dto.getMonthlyFeeIds()) {
                Bill fee = monthlyFeeService.getById(feeId);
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
            // 按期数获取（排除 DRAFT 状态的手动费用）
            List<Bill> allFees = monthlyFeeService.getByContractId(dto.getContractId());
            feesToBill = allFees.stream()
                    .filter(f -> dto.getPeriodNum().equals(f.getPeriodNum()) && f.getPaymentPlanId() == null
                            && !"DRAFT".equals(f.getStatus()))
                    .collect(Collectors.toList());
        } else if (dto.getYearMonth() != null) {
            // 按月份获取（排除 DRAFT 状态的手动费用）
            List<Bill> allFees = monthlyFeeService.getByContractIdAndMonth(dto.getContractId(), dto.getYearMonth());
            feesToBill = allFees.stream()
                    .filter(f -> f.getPaymentPlanId() == null && !"DRAFT".equals(f.getStatus()))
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
        Bill firstFee = feesToBill.get(0);

        // 生成账单编号
        String billNo = generateBillNo();

        // 创建账单
        ContractPaymentPlan plan = new ContractPaymentPlan();
        plan.setBillNo(billNo);
        plan.setFeeSource("MANUAL");
        plan.setContractId(dto.getContractId());
        plan.setContractNo(contract.getContractNo());
        plan.setMerchantName(getMerchantNameById(contract.getMerchantId()));
        plan.setBrandName(getBrandNameById(contract.getBrandId()));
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

        // 更新月度费用的关联并同步状态
        if (saved) {
            for (Bill fee : feesToBill) {
                fee.setPaymentPlanId(plan.getId());
                fee.setStatus("PENDING");
                monthlyFeeService.updateById(fee);
            }
        }

        return plan;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean registerPayment(PaymentRegisterDTO dto) {
        // 1. 执行收款登记
        boolean result = registerPayment(dto.getPlanId(), dto.getPaidAmount(), dto.getLateFeeAmount());

        // 2. 如果关联了凭证ID，自动标记凭证为已处理
        if (result && dto.getVoucherId() != null) {
            try {
                String processRemark = dto.getProcessRemark();
                if (processRemark == null || processRemark.trim().isEmpty()) {
                    processRemark = "基于凭证登记收款";
                }
                voucherService.markAsProcessed(dto.getVoucherId(), processRemark);
                log.info("凭证已自动标记为已处理, voucherId: {}", dto.getVoucherId());
            } catch (Exception e) {
                log.error("标记凭证为已处理失败, voucherId: {}", dto.getVoucherId(), e);
                // 不影响主流程，只记录日志
            }
        }

        // 3. 如果指定了支付通道，更新账单的支付通道字段
        if (result && dto.getPaymentChannel() != null) {
            try {
                LambdaUpdateWrapper<ContractPaymentPlan> updateWrapper = new LambdaUpdateWrapper<>();
                updateWrapper.eq(ContractPaymentPlan::getId, dto.getPlanId())
                        .set(ContractPaymentPlan::getPaymentChannel, dto.getPaymentChannel());
                this.update(updateWrapper);
            } catch (Exception e) {
                log.error("更新支付通道失败, planId: {}", dto.getPlanId(), e);
            }
        }

        return result;
    }

    @Override
    public Page<ContractPaymentPlan> getGlobalPlanPage(Page<ContractPaymentPlan> page, String status, String contractNo, String merchantName, Long merchantId, String dueDateStart, String dueDateEnd, String invoiceStatusFilter, Boolean billable) {
        int offset = (int) ((page.getCurrent() - 1) * page.getSize());
        int size = (int) page.getSize();

        // 数据权限过滤
        String dataScopeSql = dataScopeHelper.buildSqlSnippet("c.org_id", null, "p.create_by");

        // status=PLAN：查询计划记录（bill_no IS NULL），走自定义 JOIN SQL
        if ("PLAN".equals(status)) {
            List<ContractPaymentPlan> records = baseMapper.selectPlanRecordsPage(
                    merchantId, status, contractNo, merchantName, dueDateStart, dueDateEnd, dataScopeSql, offset, size);
            long total = baseMapper.selectPlanRecordsCount(
                    merchantId, status, contractNo, merchantName, dueDateStart, dueDateEnd, dataScopeSql);
            // 将状态标记为 PLAN 以便前端识别
            records.forEach(r -> r.setStatus("PLAN"));
            page.setRecords(records);
            page.setTotal(total);
            return page;
        }

        // 其他状态（含空）：查询正式账单（bill_no IS NOT NULL），使用 JOIN SQL 过滤 merchantId
        List<ContractPaymentPlan> records = baseMapper.selectBillsPage(
                merchantId, status, contractNo, merchantName, dueDateStart, dueDateEnd, invoiceStatusFilter, billable, dataScopeSql, offset, size);
        long total = baseMapper.selectBillsCount(
                merchantId, status, contractNo, merchantName, dueDateStart, dueDateEnd, invoiceStatusFilter, billable, dataScopeSql);
        page.setRecords(records);
        page.setTotal(total);
        return page;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ContractPaymentPlan generateBillFromPlan(Long planId) {
        if (planId == null) {
            throw BusinessException.badRequest("计划ID不能为空");
        }

        ContractPaymentPlan plan = this.getById(planId);
        if (plan == null || plan.getDeleted() == 1) {
            throw BusinessException.notFound("计划记录不存在");
        }
        if (plan.getBillNo() != null) {
            throw BusinessException.badRequest("该记录已是正式账单，无需重复生成");
        }

        // 获取合同详情（含 JOIN 的 merchantName/assetName）
        com.mallmanagesystem.vo.ContractDetailVO contractDetail = merchantContractService.getContractDetail(plan.getContractId());
        if (contractDetail == null) {
            throw BusinessException.notFound("关联合同不存在");
        }
        if (!"ACTIVE".equals(contractDetail.getContractStatus())) {
            throw BusinessException.badRequest("合同不是生效状态，无法生成账单");
        }

        // 生成账单编号
        String billNo = generateBillNo();

        // 更新计划记录为正式账单
        LambdaUpdateWrapper<ContractPaymentPlan> updateWrapper = new LambdaUpdateWrapper<>();
        updateWrapper.eq(ContractPaymentPlan::getId, planId)
                .set(ContractPaymentPlan::getBillNo, billNo)
                .set(ContractPaymentPlan::getContractNo, contractDetail.getContractNo())
                .set(ContractPaymentPlan::getMerchantName, getMerchantNameById(contractDetail.getMerchantId()))
                .set(ContractPaymentPlan::getAssetName, contractDetail.getAssetName())
                .set(ContractPaymentPlan::getFeeSource, "PLAN")
                .set(ContractPaymentPlan::getPlanDate, LocalDate.now());
        this.update(updateWrapper);

        // 关联月度费用：同 contractId + periodNum、未关联、非免租、排除 DRAFT
        // 同时包含 CONFIRMED 状态的手动/导入费用（periodNum 为 null，按 yearMonth 范围匹配）
        final String planStartYM1 = plan.getPeriodStart() != null
                ? plan.getPeriodStart().format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM")) : null;
        final String planEndYM1 = plan.getPeriodEnd() != null
                ? plan.getPeriodEnd().format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM")) : null;
        List<Bill> unlinkedFees = monthlyFeeService.getByContractId(plan.getContractId()).stream()
                .filter(f -> f.getPaymentPlanId() == null
                        && (f.getIsFree() == null || f.getIsFree() == 0)
                        && !"DRAFT".equals(f.getStatus())
                        && ((plan.getPeriodNum() != null && plan.getPeriodNum().equals(f.getPeriodNum()))
                            || (f.getPeriodNum() == null && "CONFIRMED".equals(f.getStatus())
                                && f.getYearMonth() != null && planStartYM1 != null && planEndYM1 != null
                                && f.getYearMonth().compareTo(planStartYM1) >= 0
                                && f.getYearMonth().compareTo(planEndYM1) <= 0)))
                .filter(f -> {
                    // 按收费主体过滤：只关联与账单收费主体匹配的费用
                    if (plan.getSignCompanyId() == null) return true;
                    return plan.getSignCompanyId().equals(f.getSignCompanyId());
                })
                .collect(Collectors.toList());

        // 安全网：对未结算的扣点费用先触发重算
        // 也包含 rent_calc_type = NULL 的旧数据（由 recalculateCommissionFees 内部通过 period 判断）
        Set<String> recalcedMonths = new HashSet<>();
        for (Bill fee : unlinkedFees) {
            if (fee.getFeeItemId() != null && fee.getFeeItemId() == -1L) {
                boolean needsRecalc = false;
                // 情况1：已标记为扣点类型但未结算
                if (fee.getRentCalcType() != null && !"FIXED".equals(fee.getRentCalcType())
                        && (fee.getCommissionSettled() == null || fee.getCommissionSettled() == 0)) {
                    needsRecalc = true;
                }
                // 情况2：旧数据 rent_calc_type = NULL，需要由重算方法检查 period 判断
                if (fee.getRentCalcType() == null) {
                    needsRecalc = true;
                }
                if (needsRecalc) {
                    String ym = fee.getYearMonth();
                    if (ym != null && recalcedMonths.add(ym)) {
                        monthlyFeeService.recalculateCommissionFees(plan.getContractId(), ym);
                    }
                }
            }
        }
        // 重新加载费用（重算可能更新了金额）
        if (!recalcedMonths.isEmpty()) {
            unlinkedFees = monthlyFeeService.getByContractId(plan.getContractId()).stream()
                    .filter(f -> f.getPaymentPlanId() == null
                            && (f.getIsFree() == null || f.getIsFree() == 0)
                            && !"DRAFT".equals(f.getStatus())
                            && ((plan.getPeriodNum() != null && plan.getPeriodNum().equals(f.getPeriodNum()))
                                || (f.getPeriodNum() == null && "CONFIRMED".equals(f.getStatus())
                                    && f.getYearMonth() != null && planStartYM1 != null && planEndYM1 != null
                                    && f.getYearMonth().compareTo(planStartYM1) >= 0
                                    && f.getYearMonth().compareTo(planEndYM1) <= 0)))
                    .filter(f -> {
                        if (plan.getSignCompanyId() == null) return true;
                        return plan.getSignCompanyId().equals(f.getSignCompanyId());
                    })
                    .collect(Collectors.toList());
        }

        for (Bill fee : unlinkedFees) {
            fee.setPaymentPlanId(plan.getId());
            fee.setStatus("PENDING");
            monthlyFeeService.updateById(fee);
        }

        // 返回更新后的记录
        return this.getById(planId);
    }

    @Override
    public Map<String, Object> getGlobalOverdueSummary() {
        // 全局汇总：查询所有未删除且有正式账单号的收付计划
        LambdaQueryWrapper<ContractPaymentPlan> allQuery = new LambdaQueryWrapper<>();
        allQuery.eq(ContractPaymentPlan::getDeleted, 0)
                .isNotNull(ContractPaymentPlan::getBillNo);
        dataScopeHelper.applyTo(allQuery);
        List<ContractPaymentPlan> allPlans = this.list(allQuery);

        BigDecimal totalPlanAmount = allPlans.stream()
                .map(p -> p.getPlanAmount() != null ? p.getPlanAmount() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal totalPaidAmount = allPlans.stream()
                .map(p -> p.getPaidAmount() != null ? p.getPaidAmount() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        // 逾期计划
        List<ContractPaymentPlan> overduePlans = getOverduePlans();

        BigDecimal totalOverdueAmount = overduePlans.stream()
                .map(p -> p.getPlanAmount() != null ? p.getPlanAmount().subtract(p.getPaidAmount() != null ? p.getPaidAmount() : BigDecimal.ZERO) : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal totalLateFee = overduePlans.stream()
                .map(p -> p.getLateFeeAmount() != null ? p.getLateFeeAmount() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        Map<String, Object> summary = new HashMap<>();
        summary.put("totalPlanAmount", totalPlanAmount);
        summary.put("totalPaidAmount", totalPaidAmount);
        summary.put("remainingAmount", totalPlanAmount.subtract(totalPaidAmount));
        summary.put("totalOverdueAmount", totalOverdueAmount);
        summary.put("overdueCount", overduePlans.size());
        summary.put("totalLateFee", totalLateFee);

        return summary;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ContractPaymentPlan adjustBillAmount(Long id, BillAdjustDTO dto) {
        if (id == null) {
            throw BusinessException.badRequest("账单ID不能为空");
        }

        ContractPaymentPlan plan = this.getById(id);
        if (plan == null || plan.getDeleted() == 1) {
            throw BusinessException.notFound("账单不存在");
        }
        if (plan.getBillNo() == null) {
            throw BusinessException.badRequest("只能对正式账单进行费用调整");
        }
        if ("PAID".equals(plan.getStatus())) {
            throw BusinessException.badRequest("已付清的账单不能调整");
        }
        if ("CONFIRMED".equals(plan.getStatus())) {
            throw BusinessException.badRequest("已确认的账单不能调整");
        }

        BigDecimal currentAmount = plan.getPlanAmount() != null ? plan.getPlanAmount() : BigDecimal.ZERO;
        BigDecimal adjustAmount = dto.getAdjustAmount();
        BigDecimal newAmount;

        if ("INCREASE".equals(dto.getAdjustType())) {
            newAmount = currentAmount.add(adjustAmount);
        } else if ("DECREASE".equals(dto.getAdjustType())) {
            newAmount = currentAmount.subtract(adjustAmount);
        } else {
            throw BusinessException.badRequest("调整类型无效");
        }

        if (newAmount.compareTo(BigDecimal.ZERO) < 0) {
            throw BusinessException.badRequest("调整后金额不能为负数");
        }

        // 追加调整记录到 remark
        String adjustRecord = String.format("[%s 费用调整: %s%s, 原因: %s]",
                LocalDate.now().toString(),
                "INCREASE".equals(dto.getAdjustType()) ? "+" : "-",
                adjustAmount.toPlainString(),
                dto.getAdjustReason() != null ? dto.getAdjustReason() : "");
        String newRemark = plan.getRemark() != null ? plan.getRemark() + " " + adjustRecord : adjustRecord;

        // 重算状态
        BigDecimal paidAmount = plan.getPaidAmount() != null ? plan.getPaidAmount() : BigDecimal.ZERO;
        String newStatus;
        if (paidAmount.compareTo(newAmount) >= 0) {
            newStatus = "PAID";
        } else if (paidAmount.compareTo(BigDecimal.ZERO) > 0) {
            newStatus = "PARTIAL";
        } else {
            newStatus = plan.getStatus();
        }

        LambdaUpdateWrapper<ContractPaymentPlan> updateWrapper = new LambdaUpdateWrapper<>();
        updateWrapper.eq(ContractPaymentPlan::getId, id)
                .set(ContractPaymentPlan::getPlanAmount, newAmount)
                .set(ContractPaymentPlan::getStatus, newStatus)
                .set(ContractPaymentPlan::getRemark, newRemark);
        this.update(updateWrapper);

        return this.getById(id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ContractPaymentPlan addFeeToBill(Long billId, Long feeItemId, String feeItemName,
                                             BigDecimal amount, String yearMonth, String remark) {
        if (billId == null) {
            throw BusinessException.badRequest("账单ID不能为空");
        }

        ContractPaymentPlan plan = this.getById(billId);
        if (plan == null || plan.getDeleted() == 1) {
            throw BusinessException.notFound("账单不存在");
        }
        if (plan.getBillNo() == null) {
            throw BusinessException.badRequest("只能向正式账单中添加费用");
        }
        if ("PAID".equals(plan.getStatus())) {
            throw BusinessException.badRequest("已付清的账单不能添加费用");
        }
        if ("CONFIRMED".equals(plan.getStatus())) {
            throw BusinessException.badRequest("已确认的账单不能添加费用");
        }

        // 创建月度费用记录
        Bill fee = new Bill();
        fee.setContractId(plan.getContractId());
        fee.setPaymentPlanId(billId);
        fee.setFeeSource("MANUAL");
        fee.setFeeType("SUPPLEMENT");
        fee.setPeriodNum(plan.getPeriodNum());
        fee.setFeeItemId(feeItemId);
        fee.setFeeItemName(feeItemName);
        fee.setYearMonth(yearMonth);
        fee.setBillDate(plan.getBillDate());
        fee.setDueDate(plan.getDueDate());
        fee.setOriginalAmount(amount);
        fee.setActualAmount(amount);
        fee.setDiscountRate(BigDecimal.valueOf(100));
        fee.setIsFree(0);
        fee.setIsIncreaseApplied(0);
        fee.setStatus("PENDING");
        fee.setPaidAmount(BigDecimal.ZERO);
        fee.setRemark(remark);
        fee.setDeleted(0);

        monthlyFeeService.save(fee);

        // 更新账单金额
        BigDecimal currentAmount = plan.getPlanAmount() != null ? plan.getPlanAmount() : BigDecimal.ZERO;
        BigDecimal newAmount = currentAmount.add(amount);

        LambdaUpdateWrapper<ContractPaymentPlan> updateWrapper = new LambdaUpdateWrapper<>();
        updateWrapper.eq(ContractPaymentPlan::getId, billId)
                .set(ContractPaymentPlan::getPlanAmount, newAmount);
        this.update(updateWrapper);

        return this.getById(billId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ContractPaymentPlan regenerateBill(Long id) {
        if (id == null) {
            throw BusinessException.badRequest("账单ID不能为空");
        }

        ContractPaymentPlan plan = this.getById(id);
        if (plan == null || plan.getDeleted() == 1) {
            throw BusinessException.notFound("账单不存在");
        }
        if (plan.getBillNo() == null) {
            throw BusinessException.badRequest("只能对正式账单进行重新生成");
        }
        if (!"PENDING".equals(plan.getStatus()) && !"OVERDUE".equals(plan.getStatus())) {
            throw BusinessException.badRequest("只有待付或逾期状态的账单可以重新生成");
        }
        BigDecimal paidAmount = plan.getPaidAmount() != null ? plan.getPaidAmount() : BigDecimal.ZERO;
        if (paidAmount.compareTo(BigDecimal.ZERO) > 0) {
            throw BusinessException.badRequest("已有收款记录的账单不能重新生成");
        }

        // 安全网：对已关联到该账单的租金费用，先触发扣点重算（处理旧数据 rent_calc_type=NULL）
        List<Bill> existingLinkedFees = monthlyFeeService.getByContractId(plan.getContractId()).stream()
                .filter(f -> plan.getId().equals(f.getPaymentPlanId()))
                .collect(Collectors.toList());
        Set<String> recalcedMonths = new HashSet<>();
        for (Bill fee : existingLinkedFees) {
            if (fee.getFeeItemId() != null && fee.getFeeItemId() == -1L) {
                boolean needsRecalc = false;
                // 情况1：已标记为扣点类型但未结算
                if (fee.getRentCalcType() != null && !"FIXED".equals(fee.getRentCalcType())
                        && (fee.getCommissionSettled() == null || fee.getCommissionSettled() == 0)) {
                    needsRecalc = true;
                }
                // 情况2：旧数据 rent_calc_type = NULL
                if (fee.getRentCalcType() == null) {
                    needsRecalc = true;
                }
                if (needsRecalc) {
                    String ym = fee.getYearMonth();
                    if (ym != null && recalcedMonths.add(ym)) {
                        monthlyFeeService.recalculateCommissionFees(plan.getContractId(), ym);
                    }
                }
            }
        }

        // 先撤销该账单所有已关联费用的关联，后续重新匹配
        List<Bill> allContractFees = monthlyFeeService.getByContractId(plan.getContractId());
        for (Bill fee : allContractFees) {
            if (plan.getId().equals(fee.getPaymentPlanId())) {
                fee.setPaymentPlanId(null);
                if ("CONTRACT".equals(fee.getFeeSource())) {
                    fee.setStatus("PENDING");
                }
                monthlyFeeService.updateById(fee);
            }
        }

        // 重新匹配所有符合条件的费用（排除 DRAFT 和免租）
        // 匹配条件1：periodNum 匹配（合同生成的费用）
        // 匹配条件2：yearMonth 在账单周期范围内（手动/导入费用，无 periodNum）
        final String planStartYM2 = plan.getPeriodStart() != null
                ? plan.getPeriodStart().format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM")) : null;
        final String planEndYM2 = plan.getPeriodEnd() != null
                ? plan.getPeriodEnd().format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM")) : null;
        List<Bill> matchedFees = allContractFees.stream()
                .filter(f -> f.getPaymentPlanId() == null
                        && (f.getIsFree() == null || f.getIsFree() == 0)
                        && !"DRAFT".equals(f.getStatus())
                        && ((plan.getPeriodNum() != null && plan.getPeriodNum().equals(f.getPeriodNum()))
                            || (f.getPeriodNum() == null && "CONFIRMED".equals(f.getStatus())
                                && f.getYearMonth() != null && planStartYM2 != null && planEndYM2 != null
                                && f.getYearMonth().compareTo(planStartYM2) >= 0
                                && f.getYearMonth().compareTo(planEndYM2) <= 0)))
                .collect(Collectors.toList());

        for (Bill fee : matchedFees) {
            fee.setPaymentPlanId(plan.getId());
            fee.setStatus("PENDING");
            monthlyFeeService.updateById(fee);
        }

        // 重算 planAmount = SUM(所有关联费用的 actualAmount, 排除 isFree=1)
        List<Bill> allLinkedFees = monthlyFeeService.getByContractId(plan.getContractId()).stream()
                .filter(f -> plan.getId().equals(f.getPaymentPlanId())
                        && (f.getIsFree() == null || f.getIsFree() == 0))
                .collect(Collectors.toList());

        BigDecimal newPlanAmount = allLinkedFees.stream()
                .map(f -> f.getActualAmount() != null ? f.getActualAmount() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        LambdaUpdateWrapper<ContractPaymentPlan> updateWrapper = new LambdaUpdateWrapper<>();
        updateWrapper.eq(ContractPaymentPlan::getId, id)
                .set(ContractPaymentPlan::getPlanAmount, newPlanAmount);
        this.update(updateWrapper);

        return this.getById(id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ContractPaymentPlan confirmBill(Long id) {
        if (id == null) {
            throw BusinessException.badRequest("账单ID不能为空");
        }

        ContractPaymentPlan plan = this.getById(id);
        if (plan == null || plan.getDeleted() == 1) {
            throw BusinessException.notFound("账单不存在");
        }
        if (plan.getBillNo() == null) {
            throw BusinessException.badRequest("只能确认正式账单");
        }
        if (!"PENDING".equals(plan.getStatus()) && !"OVERDUE".equals(plan.getStatus())) {
            throw BusinessException.badRequest("只有待付或逾期状态的账单可以确认");
        }

        LambdaUpdateWrapper<ContractPaymentPlan> updateWrapper = new LambdaUpdateWrapper<>();
        updateWrapper.eq(ContractPaymentPlan::getId, id)
                .set(ContractPaymentPlan::getStatus, "CONFIRMED");
        this.update(updateWrapper);

        return this.getById(id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public List<ContractPaymentPlan> batchGenerateOrRegenerateBill(List<Long> planIds) {
        if (planIds == null || planIds.isEmpty()) {
            throw BusinessException.badRequest("请选择至少一条收付计划");
        }
        if (planIds.size() > 50) {
            throw BusinessException.badRequest("单次最多处理50条记录");
        }

        List<ContractPaymentPlan> results = new ArrayList<>();

        for (Long planId : planIds) {
            ContractPaymentPlan plan = this.getById(planId);
            if (plan == null || plan.getDeleted() == 1) {
                throw BusinessException.notFound("计划记录不存在: " + planId);
            }

            if ("CONFIRMED".equals(plan.getStatus()) || "PAID".equals(plan.getStatus())) {
                throw BusinessException.badRequest("已确认或已付清的账单不能重新生成: " + planId);
            }

            ContractPaymentPlan result;
            if (plan.getBillNo() == null) {
                // 无 billNo → 生成新账单
                result = generateBillFromPlan(planId);
            } else {
                // 有 billNo → 重新关联费用并重算金额
                result = doRegenerateBillForBatch(plan);
            }
            results.add(result);
        }

        return results;
    }

    /**
     * 内部：重新生成账单（不检查PENDING状态限制，供批量操作使用）
     */
    private ContractPaymentPlan doRegenerateBillForBatch(ContractPaymentPlan plan) {
        Long planId = plan.getId();

        // 关联同 contractId + periodNum 但 paymentPlanId 为空的费用（排除 DRAFT）
        // 同时包含 CONFIRMED 状态的手动/导入费用（periodNum 为 null，按 yearMonth 范围匹配）
        final String planStartYM3 = plan.getPeriodStart() != null
                ? plan.getPeriodStart().format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM")) : null;
        final String planEndYM3 = plan.getPeriodEnd() != null
                ? plan.getPeriodEnd().format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM")) : null;
        List<Bill> unlinkedFees = monthlyFeeService.getByContractId(plan.getContractId()).stream()
                .filter(f -> f.getPaymentPlanId() == null
                        && (f.getIsFree() == null || f.getIsFree() == 0)
                        && !"DRAFT".equals(f.getStatus())
                        && ((plan.getPeriodNum() != null && plan.getPeriodNum().equals(f.getPeriodNum()))
                            || (f.getPeriodNum() == null && "CONFIRMED".equals(f.getStatus())
                                && f.getYearMonth() != null && planStartYM3 != null && planEndYM3 != null
                                && f.getYearMonth().compareTo(planStartYM3) >= 0
                                && f.getYearMonth().compareTo(planEndYM3) <= 0)))
                .collect(Collectors.toList());

        for (Bill fee : unlinkedFees) {
            fee.setPaymentPlanId(planId);
            fee.setStatus("PENDING");
            monthlyFeeService.updateById(fee);
        }

        // 重算 planAmount = SUM(所有关联费用的 actualAmount, 排除 isFree=1)
        List<Bill> allLinkedFees = monthlyFeeService.getByContractId(plan.getContractId()).stream()
                .filter(f -> planId.equals(f.getPaymentPlanId())
                        && (f.getIsFree() == null || f.getIsFree() == 0))
                .collect(Collectors.toList());

        BigDecimal newPlanAmount = allLinkedFees.stream()
                .map(f -> f.getActualAmount() != null ? f.getActualAmount() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        LambdaUpdateWrapper<ContractPaymentPlan> updateWrapper = new LambdaUpdateWrapper<>();
        updateWrapper.eq(ContractPaymentPlan::getId, planId)
                .set(ContractPaymentPlan::getPlanAmount, newPlanAmount);
        this.update(updateWrapper);

        return this.getById(planId);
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
     * 根据品牌ID获取品牌名称
     */
    private String getBrandNameById(Long brandId) {
        if (brandId == null) {
            return null;
        }
        try {
            MerchantBrand brand = merchantBrandMapper.selectById(brandId);
            return brand != null ? brand.getBrandName() : null;
        } catch (Exception e) {
            log.warn("Failed to get brand name for brandId={}: {}", brandId, e.getMessage());
            return null;
        }
    }

    private String getMerchantNameById(Long merchantId) {
        if (merchantId == null) {
            return null;
        }
        try {
            MerchantInfo info = merchantInfoMapper.selectById(merchantId);
            return info != null ? info.getMerchantName() : null;
        } catch (Exception e) {
            log.warn("Failed to get merchant name for merchantId={}: {}", merchantId, e.getMessage());
            return null;
        }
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

    @Override
    public List<Long> getLockedPeriodIds(Long contractId) {
        if (contractId == null) {
            return new ArrayList<>();
        }

        // 查询该合同下已确认或已付的账单的期数
        LambdaQueryWrapper<ContractPaymentPlan> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(ContractPaymentPlan::getContractId, contractId)
               .eq(ContractPaymentPlan::getDeleted, 0)
               .isNotNull(ContractPaymentPlan::getBillNo)
               .in(ContractPaymentPlan::getStatus, "CONFIRMED", "PAID", "PARTIAL")
               .select(ContractPaymentPlan::getPeriodNum);

        List<ContractPaymentPlan> plans = this.list(wrapper);
        Set<Integer> lockedPeriodNums = plans.stream()
                .map(ContractPaymentPlan::getPeriodNum)
                .filter(pn -> pn != null)
                .collect(Collectors.toSet());

        if (lockedPeriodNums.isEmpty()) {
            return new ArrayList<>();
        }

        // 根据期数查找对应的分段ID
        // 通过 contract_period 表查询
        List<Long> lockedPeriodIds = new ArrayList<>();
        for (Integer periodNum : lockedPeriodNums) {
            // 查询 bill 表中该期数对应的 period_id
            LambdaQueryWrapper<Bill> feeWrapper = new LambdaQueryWrapper<>();
            feeWrapper.eq(Bill::getContractId, contractId)
                      .eq(Bill::getPeriodNum, periodNum)
                      .isNotNull(Bill::getPeriodId)
                      .select(Bill::getPeriodId)
                      .last("LIMIT 1");
            Bill fee = monthlyFeeService.getOne(feeWrapper);
            if (fee != null && fee.getPeriodId() != null) {
                lockedPeriodIds.add(fee.getPeriodId());
            }
        }

        return lockedPeriodIds;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int deleteUnpaidPlansAfterDate(Long contractId, LocalDate startDate) {
        if (contractId == null || startDate == null) {
            return 0;
        }
        LambdaQueryWrapper<ContractPaymentPlan> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(ContractPaymentPlan::getContractId, contractId)
                .ge(ContractPaymentPlan::getPeriodStart, startDate)
                .in(ContractPaymentPlan::getStatus, "PENDING", "OVERDUE")
                .eq(ContractPaymentPlan::getDeleted, 0);
        List<ContractPaymentPlan> plans = this.list(wrapper);
        if (plans.isEmpty()) {
            return 0;
        }
        List<Long> ids = new ArrayList<>();
        for (ContractPaymentPlan p : plans) {
            ids.add(p.getId());
        }
        this.removeByIds(ids);
        return plans.size();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean regeneratePlansFromDate(Long contractId, LocalDate startDate) {
        if (contractId == null || startDate == null) {
            return false;
        }
        // 1. 删除生效日后未支付计划（源头校验已保证该区间无 CONFIRMED/PAID/PARTIAL）
        int deleted = deleteUnpaidPlansAfterDate(contractId, startDate);
        log.info("合同变更重算：删除生效日({})后未支付计划 {} 条, contractId={}", startDate, deleted, contractId);

        // 2. 重算生效日后的月度费用（范围生成，保留生效日前已收款数据）
        monthlyFeeService.generateMonthlyFee(contractId, startDate);

        // 3. 对生效日后的月度费用，按「期数+收费主体」重新汇总生成计划
        List<Bill> allFees = monthlyFeeService.getByContractId(contractId);
        if (allFees == null || allFees.isEmpty()) {
            return true;
        }
        List<Bill> targetFees = new ArrayList<>();
        for (Bill f : allFees) {
            if (f.getMonthStartDate() != null && !f.getMonthStartDate().isBefore(startDate)) {
                targetFees.add(f);
            }
        }
        if (targetFees.isEmpty()) {
            return true;
        }

        // 合同冗余字段
        com.mallmanagesystem.vo.ContractDetailVO contractDetail = merchantContractService.getContractDetail(contractId);
        String assetName = contractDetail != null ? contractDetail.getAssetName() : null;
        String contractNo = contractDetail != null ? contractDetail.getContractNo() : null;
        String merchantName = contractDetail != null ? getMerchantNameById(contractDetail.getMerchantId()) : null;
        String brandName = contractDetail != null ? getBrandNameById(contractDetail.getMainBrandId()) : null;

        // 按 期数+收费主体 分组（与 generatePaymentPlan 一致）
        Map<String, List<Bill>> feesByPeriodAndCompany = new LinkedHashMap<>();
        for (Bill f : targetFees) {
            if (f.getIsFree() != null && f.getIsFree() != 0) {
                continue;
            }
            int pn = f.getPeriodNum() != null ? f.getPeriodNum() : 1;
            Long scId = f.getSignCompanyId();
            String key = pn + "_" + (scId != null ? scId : 0);
            feesByPeriodAndCompany.computeIfAbsent(key, k -> new ArrayList<>()).add(f);
        }

        List<ContractPaymentPlan> plans = new ArrayList<>();
        for (Map.Entry<String, List<Bill>> entry : feesByPeriodAndCompany.entrySet()) {
            List<Bill> groupFees = entry.getValue();
            if (groupFees.isEmpty()) {
                continue;
            }
            Bill first = groupFees.get(0);
            int periodNum = first.getPeriodNum() != null ? first.getPeriodNum() : 1;
            BigDecimal planAmount = BigDecimal.ZERO;
            for (Bill f : groupFees) {
                planAmount = planAmount.add(f.getActualAmount() != null ? f.getActualAmount() : BigDecimal.ZERO);
            }
            LocalDate billDate = first.getBillDate();
            LocalDate dueDate = first.getDueDate();
            LocalDate periodStart = null;
            LocalDate periodEnd = null;
            for (Bill f : groupFees) {
                LocalDate ps = LocalDate.of(
                        Integer.parseInt(f.getYearMonth().substring(0, 4)),
                        Integer.parseInt(f.getYearMonth().substring(5, 7)), 1);
                if (periodStart == null || ps.isBefore(periodStart)) {
                    periodStart = ps;
                }
                LocalDate pe = ps.plusMonths(1).minusDays(1);
                if (periodEnd == null || pe.isAfter(periodEnd)) {
                    periodEnd = pe;
                }
            }

            ContractPaymentPlan plan = new ContractPaymentPlan();
            plan.setContractId(contractId);
            plan.setContractNo(contractNo);
            plan.setMerchantName(merchantName);
            plan.setBrandName(brandName);
            plan.setAssetName(assetName);
            plan.setPeriodNum(periodNum);
            plan.setSignCompanyId(first.getSignCompanyId());
            plan.setSignCompanyName(first.getSignCompanyName());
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

        if (!plans.isEmpty()) {
            this.saveBatch(plans);
        }
        log.info("合同变更重算：重新生成计划 {} 条, contractId={}, startDate={}", plans.size(), contractId, startDate);
        return true;
    }

    @Override
    public List<ContractPaymentPlan> getPendingByMerchantId(Long merchantId) {
        return baseMapper.selectPendingByMerchantId(merchantId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean batchRegisterPayment(BatchPaymentRegisterDTO dto) {
        String batchNo = "BATCH-" + System.currentTimeMillis();

        // 1. Handle prepayment offset
        BigDecimal totalOffset = dto.getTotalOffsetAmount();
        if (totalOffset != null && totalOffset.compareTo(BigDecimal.ZERO) > 0) {
            prepaymentService.deductForOffset(
                    dto.getMerchantId(), totalOffset, batchNo,
                    dto.getBillPayments(), dto.getPaymentDate());
        }

        // 2. Register payment for each bill
        for (BatchPaymentRegisterDTO.BillPaymentItem item : dto.getBillPayments()) {
            BigDecimal totalForBill = item.getPaidAmount() != null ? item.getPaidAmount() : BigDecimal.ZERO;
            if (item.getOffsetAmount() != null && item.getOffsetAmount().compareTo(BigDecimal.ZERO) > 0) {
                totalForBill = totalForBill.add(item.getOffsetAmount());
            }
            if (totalForBill.compareTo(BigDecimal.ZERO) <= 0) {
                continue;
            }
            BigDecimal lateFee = item.getLateFeeAmount() != null ? item.getLateFeeAmount() : BigDecimal.ZERO;
            this.registerPayment(item.getPlanId(), totalForBill, lateFee);
        }

        log.info("批量收款登记成功, merchantId: {}, bills: {}, batchNo: {}",
                dto.getMerchantId(), dto.getBillPayments().size(), batchNo);
        return true;
    }
}
