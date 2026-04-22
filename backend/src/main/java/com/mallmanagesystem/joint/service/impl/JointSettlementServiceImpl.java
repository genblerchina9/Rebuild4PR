package com.mallmanagesystem.joint.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.entity.MerchantSalesPayment;
import com.mallmanagesystem.entity.MerchantSalesReport;
import com.mallmanagesystem.entity.SysPayInstrument;
import com.mallmanagesystem.joint.calculator.JointCommissionCalculator;
import com.mallmanagesystem.joint.calculator.JointCommissionCalculator.CommissionResult;
import com.mallmanagesystem.joint.dto.*;
import com.mallmanagesystem.joint.entity.*;
import com.mallmanagesystem.joint.mapper.*;
import com.mallmanagesystem.joint.service.IJointSettlementService;
import com.mallmanagesystem.mapper.MerchantSalesPaymentMapper;
import com.mallmanagesystem.mapper.MerchantSalesReportMapper;
import com.mallmanagesystem.mapper.SysPayInstrumentMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 联营结算服务实现
 *
 * @author system
 * @since 2026-03-28
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class JointSettlementServiceImpl extends ServiceImpl<JointSettlementMapper, JointSettlement>
        implements IJointSettlementService {

    private final JointContractMapper contractMapper;
    private final JointContractShopMapper contractShopMapper;
    private final JointGuaranteeMonthlyMapper guaranteeMonthlyMapper;
    private final JointCommissionRateMapper commissionRateMapper;
    private final JointPaymentFeeMapper paymentFeeMapper;
    private final JointCommissionCalculator commissionCalculator;
    private final MerchantSalesReportMapper salesReportMapper;
    private final MerchantSalesPaymentMapper salesPaymentMapper;
    private final SysPayInstrumentMapper payInstrumentMapper;

    private static final DateTimeFormatter MONTH_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM");

    @Override
    public PageResult<JointSettlementListVO> getSettlementPage(JointSettlementQueryDTO query) {
        Page<JointSettlement> page = new Page<>(query.getPageNum(), query.getPageSize());
        LambdaQueryWrapper<JointSettlement> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(StringUtils.hasText(query.getSettlementMonth()),
                JointSettlement::getSettlementMonth, query.getSettlementMonth())
               .eq(query.getMerchantId() != null,
                JointSettlement::getMerchantId, query.getMerchantId())
               .like(StringUtils.hasText(query.getMerchantName()),
                JointSettlement::getMerchantName, query.getMerchantName())
               .eq(StringUtils.hasText(query.getStatus()),
                JointSettlement::getStatus, query.getStatus())
               .ge(query.getStartDateBegin() != null,
                JointSettlement::getSettlementStartDate, query.getStartDateBegin())
               .le(query.getEndDateEnd() != null,
                JointSettlement::getSettlementEndDate, query.getEndDateEnd())
               .orderByDesc(JointSettlement::getCreateTime);

        // Filter by contractNo via subquery
        if (StringUtils.hasText(query.getContractNo())) {
            LambdaQueryWrapper<JointContract> contractWrapper = new LambdaQueryWrapper<>();
            contractWrapper.like(JointContract::getContractNo, query.getContractNo())
                    .select(JointContract::getId);
            List<JointContract> contracts = contractMapper.selectList(contractWrapper);
            List<Long> contractIds = contracts.stream().map(JointContract::getId).collect(Collectors.toList());
            if (contractIds.isEmpty()) {
                return PageResult.of(new ArrayList<>(), 0L, query.getPageSize(), query.getPageNum());
            }
            wrapper.in(JointSettlement::getContractId, contractIds);
        }

        Page<JointSettlement> result = baseMapper.selectPage(page, wrapper);

        List<JointSettlementListVO> voList = result.getRecords().stream()
                .map(this::convertToListVO)
                .collect(Collectors.toList());

        return PageResult.of(voList, result.getTotal(), result.getSize(), result.getCurrent());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void generateMonthlySettlement(String yearMonth) {
        // Find all effective contracts
        LambdaQueryWrapper<JointContract> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(JointContract::getStatus, JointContract.STATUS_EFFECTIVE);
        List<JointContract> contracts = contractMapper.selectList(wrapper);

        for (JointContract contract : contracts) {
            try {
                generateSettlement(contract.getId(), yearMonth);
            } catch (Exception e) {
                log.error("Failed to generate settlement for contract {}: {}",
                        contract.getContractNo(), e.getMessage());
            }
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long generateSettlement(Long contractId, String yearMonth) {
        JointContract contract = contractMapper.selectById(contractId);
        if (contract == null) {
            throw new RuntimeException("Contract not found: " + contractId);
        }

        // 解析结算日和提前结算日
        int settlementDay = contract.getSettlementDay() != null ? contract.getSettlementDay() : 31;
        List<Integer> advanceDays = com.mallmanagesystem.joint.util.SettlementDateUtil
                .parseAdvanceDays(contract.getAdvanceSettlementDays());

        // 计算结算区段
        List<com.mallmanagesystem.joint.util.SettlementDateUtil.SettlementSegment> segments =
                com.mallmanagesystem.joint.util.SettlementDateUtil
                        .calculateSegments(yearMonth, settlementDay, advanceDays);

        // 检查是否已存在结算单
        LambdaQueryWrapper<JointSettlement> existWrapper = new LambdaQueryWrapper<>();
        existWrapper.eq(JointSettlement::getContractId, contractId)
                    .eq(JointSettlement::getSettlementMonth, yearMonth);
        Long existCount = baseMapper.selectCount(existWrapper);
        if (existCount != null && existCount > 0) {
            throw new RuntimeException("Settlement already exists for contract " +
                    contract.getContractNo() + " in " + yearMonth);
        }

        Long firstId = null;
        int segmentCount = segments.size();

        for (com.mallmanagesystem.joint.util.SettlementDateUtil.SettlementSegment segment : segments) {
            Long id = createSegmentSettlement(contract, yearMonth, segment, segmentCount);
            if (firstId == null) {
                firstId = id;
            }
        }

        return firstId;
    }

    /**
     * 创建单个区段的结算单
     */
    private Long createSegmentSettlement(JointContract contract, String yearMonth,
                                          com.mallmanagesystem.joint.util.SettlementDateUtil.SettlementSegment segment,
                                          int segmentCount) {
        Long contractId = contract.getId();
        LocalDate startDate = segment.getStartDate();
        LocalDate endDate = segment.getEndDate();

        // Find monthly guarantee data
        LambdaQueryWrapper<JointGuaranteeMonthly> monthlyWrapper = new LambdaQueryWrapper<>();
        monthlyWrapper.eq(JointGuaranteeMonthly::getContractId, contractId)
                      .eq(JointGuaranteeMonthly::getYearMonth, yearMonth);
        JointGuaranteeMonthly monthlyData = guaranteeMonthlyMapper.selectOne(monthlyWrapper);

        // Get commission rates
        LambdaQueryWrapper<JointCommissionRate> rateWrapper = new LambdaQueryWrapper<>();
        rateWrapper.eq(JointCommissionRate::getContractId, contractId);
        List<JointCommissionRate> rates = commissionRateMapper.selectList(rateWrapper);

        // Calculate settlement
        BigDecimal totalSales = BigDecimal.ZERO;
        if (monthlyData != null && monthlyData.getActualSales() != null) {
            totalSales = monthlyData.getActualSales();
        }

        CommissionResult calcResult = commissionCalculator.calculate(
                contract, monthlyData, totalSales, rates);

        // Calculate payment fees
        BigDecimal paymentFee = calculatePaymentFee(contractId, monthlyData);

        // Build settlement entity
        JointSettlement settlement = new JointSettlement();
        settlement.setSettlementNo(generateSettlementNo());
        settlement.setContractId(contractId);
        settlement.setMerchantId(contract.getMerchantId());
        settlement.setMerchantName(contract.getMerchantName());
        settlement.setSettlementMonth(yearMonth);
        settlement.setSegmentIndex(segment.getSegmentIndex());
        settlement.setSegmentCount(segmentCount);
        settlement.setSettlementStartDate(startDate);
        settlement.setSettlementEndDate(endDate);
        settlement.setTotalSales(totalSales);
        settlement.setAppliedRate(calcResult.getAppliedRate());
        settlement.setGuaranteeMet(calcResult.getGuaranteeMet());
        settlement.setSalesShortfall(calcResult.getSalesShortfall());
        settlement.setTotalCommission(calcResult.getTotalCommission());
        settlement.setPaymentFee(paymentFee);
        settlement.setAdjustmentAmount(BigDecimal.ZERO);
        settlement.setPayableAmount(calcResult.getTotalCommission()
                .add(paymentFee)
                .setScale(2, RoundingMode.HALF_UP));
        settlement.setStatus("DRAFT");
        settlement.setRemark("");

        // Set guarantee fields from monthly data
        if (monthlyData != null) {
            settlement.setGuaranteeAmount(monthlyData.getGuaranteedSales());
            settlement.setGuaranteeRate(monthlyData.getGuaranteedGrossProfit());
            settlement.setCashSales(monthlyData.getCashSales());
            settlement.setWechatSales(monthlyData.getWechatSales());
            settlement.setAlipaySales(monthlyData.getAlipaySales());
            settlement.setBankSales(monthlyData.getBankSales());
            settlement.setOtherSales(monthlyData.getOtherSales());
        }

        // Calculate base and excess commission
        if (calcResult.getTotalCommission() != null && calcResult.getAppliedRate() != null
                && totalSales.compareTo(BigDecimal.ZERO) > 0) {
            settlement.setBaseCommission(calcResult.getTotalCommission());
            settlement.setExcessCommission(BigDecimal.ZERO);
        }

        baseMapper.insert(settlement);
        return settlement.getId();
    }

    @Override
    public JointSettlementDetailVO getSettlementDetail(Long id) {
        JointSettlement settlement = baseMapper.selectById(id);
        if (settlement == null) {
            throw new RuntimeException("Settlement not found: " + id);
        }

        JointSettlementDetailVO detail = new JointSettlementDetailVO();
        detail.setId(settlement.getId());
        detail.setSettlementNo(settlement.getSettlementNo());
        detail.setContractId(settlement.getContractId());
        detail.setMerchantId(settlement.getMerchantId());
        detail.setMerchantName(settlement.getMerchantName());
        detail.setSettlementMonth(settlement.getSettlementMonth());
        detail.setSettlementStartDate(settlement.getSettlementStartDate());
        detail.setSettlementEndDate(settlement.getSettlementEndDate());
        detail.setTotalSales(settlement.getTotalSales());
        detail.setCashSales(settlement.getCashSales());
        detail.setWechatSales(settlement.getWechatSales());
        detail.setAlipaySales(settlement.getAlipaySales());
        detail.setBankSales(settlement.getBankSales());
        detail.setOtherSales(settlement.getOtherSales());
        detail.setGuaranteeAmount(settlement.getGuaranteeAmount());
        detail.setGuaranteeRate(settlement.getGuaranteeRate());
        detail.setGuaranteeMet(settlement.getGuaranteeMet());
        detail.setSalesShortfall(settlement.getSalesShortfall());
        detail.setAppliedRate(settlement.getAppliedRate());
        detail.setBaseCommission(settlement.getBaseCommission());
        detail.setExcessCommission(settlement.getExcessCommission());
        detail.setTotalCommission(settlement.getTotalCommission());
        detail.setPaymentFee(settlement.getPaymentFee());
        detail.setAdjustmentAmount(settlement.getAdjustmentAmount());
        detail.setPayableAmount(settlement.getPayableAmount());
        detail.setStatus(settlement.getStatus());
        detail.setPaymentTime(settlement.getPaymentTime());
        detail.setPaymentBy(settlement.getPaymentBy());
        detail.setPaymentVoucher(settlement.getPaymentVoucher());
        detail.setRemark(settlement.getRemark());
        detail.setCreateTime(settlement.getCreateTime());

        // Get contract info
        JointContract contract = contractMapper.selectById(settlement.getContractId());
        if (contract != null) {
            detail.setContractNo(contract.getContractNo());
            detail.setSettlementMode(contract.getSettlementMode());
        }

        // Get shop names
        LambdaQueryWrapper<JointContractShop> shopWrapper = new LambdaQueryWrapper<>();
        shopWrapper.eq(JointContractShop::getContractId, settlement.getContractId());
        List<JointContractShop> shops = contractShopMapper.selectList(shopWrapper);
        if (!shops.isEmpty()) {
            String shopNames = shops.stream()
                    .map(JointContractShop::getShopName)
                    .collect(Collectors.joining(", "));
            detail.setShopNames(shopNames);
        }

        // Build payment fee details
        LambdaQueryWrapper<JointPaymentFee> feeWrapper = new LambdaQueryWrapper<>();
        feeWrapper.eq(JointPaymentFee::getContractId, settlement.getContractId());
        List<JointPaymentFee> fees = paymentFeeMapper.selectList(feeWrapper);
        List<JointSettlementDetailVO.SalesPaymentDetail> salesDetails = new ArrayList<>();

        Map<String, BigDecimal> salesMap = new HashMap<>();
        salesMap.put("CASH", settlement.getCashSales());
        salesMap.put("WECHAT", settlement.getWechatSales());
        salesMap.put("ALIPAY", settlement.getAlipaySales());
        salesMap.put("BANK", settlement.getBankSales());
        salesMap.put("OTHER", settlement.getOtherSales());

        for (JointPaymentFee fee : fees) {
            JointSettlementDetailVO.SalesPaymentDetail spd = new JointSettlementDetailVO.SalesPaymentDetail();
            spd.setPaymentMethod(fee.getPaymentMethod());
            BigDecimal salesAmount = salesMap.getOrDefault(fee.getPaymentMethod(), BigDecimal.ZERO);
            spd.setSalesAmount(salesAmount);
            if (settlement.getTotalSales() != null && settlement.getTotalSales().compareTo(BigDecimal.ZERO) > 0) {
                spd.setSalesRatio(salesAmount.multiply(BigDecimal.valueOf(100))
                        .divide(settlement.getTotalSales(), 2, RoundingMode.HALF_UP));
            } else {
                spd.setSalesRatio(BigDecimal.ZERO);
            }
            spd.setFeeRate(fee.getFeeRate());
            spd.setFeeAmount(salesAmount.multiply(fee.getFeeRate())
                    .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP));
            spd.setNetSales(salesAmount.subtract(spd.getFeeAmount()));
            salesDetails.add(spd);
        }

        detail.setSalesDetails(salesDetails);
        return detail;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void confirmSettlement(Long id) {
        JointSettlement settlement = baseMapper.selectById(id);
        if (settlement == null) {
            throw new RuntimeException("Settlement not found: " + id);
        }
        if (!"DRAFT".equals(settlement.getStatus())) {
            throw new RuntimeException("Only DRAFT settlements can be confirmed");
        }
        settlement.setStatus("CONFIRMED");
        baseMapper.updateById(settlement);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void executeSettlement(Long id, BigDecimal adjustmentAmount, String remark) {
        JointSettlement settlement = baseMapper.selectById(id);
        if (settlement == null) {
            throw new RuntimeException("Settlement not found: " + id);
        }
        if (!"CONFIRMED".equals(settlement.getStatus())) {
            throw new RuntimeException("Only CONFIRMED settlements can be settled");
        }
        settlement.setAdjustmentAmount(adjustmentAmount != null ? adjustmentAmount : BigDecimal.ZERO);
        if (StringUtils.hasText(remark)) {
            settlement.setRemark(remark);
        }
        // Recalculate payable amount
        BigDecimal payable = settlement.getTotalCommission()
                .add(settlement.getPaymentFee())
                .add(settlement.getAdjustmentAmount())
                .setScale(2, RoundingMode.HALF_UP);
        settlement.setPayableAmount(payable);
        settlement.setStatus("SETTLED");
        baseMapper.updateById(settlement);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void markAsPaid(Long id, String paymentVoucher) {
        JointSettlement settlement = baseMapper.selectById(id);
        if (settlement == null) {
            throw new RuntimeException("Settlement not found: " + id);
        }
        if (!"SETTLED".equals(settlement.getStatus())) {
            throw new RuntimeException("Only SETTLED settlements can be marked as paid");
        }
        settlement.setPaymentVoucher(paymentVoucher);
        settlement.setPaymentTime(LocalDateTime.now());
        settlement.setStatus("PAID");
        baseMapper.updateById(settlement);
    }

    @Override
    public List<JointSettlement> getPendingSettlements(Long contractId) {
        LambdaQueryWrapper<JointSettlement> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(JointSettlement::getContractId, contractId)
               .in(JointSettlement::getStatus, "DRAFT", "CONFIRMED")
               .orderByAsc(JointSettlement::getSettlementMonth);
        return baseMapper.selectList(wrapper);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void inputSalesData(JointSalesDataInputDTO dto) {
        // 1. 写入统一销售表 merchant_sales_report（V2 对接）
        createSalesReportFromJoint(dto);

        // 2. 同步月度汇总到 joint_guarantee_monthly（保持结算模块兼容）
        LambdaQueryWrapper<JointGuaranteeMonthly> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(JointGuaranteeMonthly::getContractId, dto.getContractId())
               .eq(JointGuaranteeMonthly::getYearMonth, dto.getYearMonth());
        JointGuaranteeMonthly monthly = guaranteeMonthlyMapper.selectOne(wrapper);

        // 重新从 merchant_sales_report 聚合当月数据
        BigDecimal totalSales = aggregateMonthlySales(dto.getContractId(), dto.getYearMonth());
        Map<String, BigDecimal> paymentBreakdown = aggregateMonthlyPayments(dto.getContractId(), dto.getYearMonth());

        if (monthly == null) {
            monthly = new JointGuaranteeMonthly();
            monthly.setContractId(dto.getContractId());
            monthly.setYearMonth(dto.getYearMonth());
            monthly.setActualSales(totalSales);
            monthly.setCashSales(paymentBreakdown.getOrDefault("CASH", BigDecimal.ZERO));
            monthly.setWechatSales(paymentBreakdown.getOrDefault("WECHAT", BigDecimal.ZERO));
            monthly.setAlipaySales(paymentBreakdown.getOrDefault("ALIPAY", BigDecimal.ZERO));
            monthly.setBankSales(paymentBreakdown.getOrDefault("BANK_CARD", BigDecimal.ZERO));
            monthly.setOtherSales(paymentBreakdown.getOrDefault("OTHER", BigDecimal.ZERO));
            guaranteeMonthlyMapper.insert(monthly);
        } else {
            monthly.setActualSales(totalSales);
            monthly.setCashSales(paymentBreakdown.getOrDefault("CASH", BigDecimal.ZERO));
            monthly.setWechatSales(paymentBreakdown.getOrDefault("WECHAT", BigDecimal.ZERO));
            monthly.setAlipaySales(paymentBreakdown.getOrDefault("ALIPAY", BigDecimal.ZERO));
            monthly.setBankSales(paymentBreakdown.getOrDefault("BANK_CARD", BigDecimal.ZERO));
            monthly.setOtherSales(paymentBreakdown.getOrDefault("OTHER", BigDecimal.ZERO));
            guaranteeMonthlyMapper.updateById(monthly);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void batchInputSalesData(List<JointSalesDataInputDTO> dtoList) {
        for (JointSalesDataInputDTO dto : dtoList) {
            inputSalesData(dto);
        }
    }

    @Override
    public CommissionResult calculateSettlementResult(Long contractId, String yearMonth) {
        JointContract contract = contractMapper.selectById(contractId);
        if (contract == null) {
            throw new RuntimeException("Contract not found: " + contractId);
        }

        // Get monthly data
        LambdaQueryWrapper<JointGuaranteeMonthly> monthlyWrapper = new LambdaQueryWrapper<>();
        monthlyWrapper.eq(JointGuaranteeMonthly::getContractId, contractId)
                      .eq(JointGuaranteeMonthly::getYearMonth, yearMonth);
        JointGuaranteeMonthly monthlyData = guaranteeMonthlyMapper.selectOne(monthlyWrapper);

        // Get rates
        LambdaQueryWrapper<JointCommissionRate> rateWrapper = new LambdaQueryWrapper<>();
        rateWrapper.eq(JointCommissionRate::getContractId, contractId);
        List<JointCommissionRate> rates = commissionRateMapper.selectList(rateWrapper);

        BigDecimal sales = BigDecimal.ZERO;
        if (monthlyData != null && monthlyData.getActualSales() != null) {
            sales = monthlyData.getActualSales();
        }

        return commissionCalculator.calculate(contract, monthlyData, sales, rates);
    }

    // ========== Private methods ==========

    private JointSettlementListVO convertToListVO(JointSettlement settlement) {
        JointSettlementListVO vo = new JointSettlementListVO();
        vo.setId(settlement.getId());
        vo.setSettlementNo(settlement.getSettlementNo());
        vo.setContractId(settlement.getContractId());
        vo.setMerchantId(settlement.getMerchantId());
        vo.setMerchantName(settlement.getMerchantName());
        vo.setSettlementMonth(settlement.getSettlementMonth());
        vo.setSettlementStartDate(settlement.getSettlementStartDate());
        vo.setSettlementEndDate(settlement.getSettlementEndDate());
        vo.setTotalSales(settlement.getTotalSales());
        vo.setAppliedRate(settlement.getAppliedRate());
        vo.setGuaranteeAmount(settlement.getGuaranteeAmount());
        vo.setGuaranteeMet(settlement.getGuaranteeMet());
        vo.setTotalCommission(settlement.getTotalCommission());
        vo.setPaymentFee(settlement.getPaymentFee());
        vo.setAdjustmentAmount(settlement.getAdjustmentAmount());
        vo.setPayableAmount(settlement.getPayableAmount());
        vo.setStatus(settlement.getStatus());
        vo.setCreateTime(settlement.getCreateTime());

        // Get contract no and sales dept
        JointContract contract = contractMapper.selectById(settlement.getContractId());
        if (contract != null) {
            vo.setContractNo(contract.getContractNo());
            vo.setSalesDeptName(contract.getSalesDeptName());
        }

        // Get shop names
        LambdaQueryWrapper<JointContractShop> shopWrapper = new LambdaQueryWrapper<>();
        shopWrapper.eq(JointContractShop::getContractId, settlement.getContractId());
        List<JointContractShop> shops = contractShopMapper.selectList(shopWrapper);
        if (!shops.isEmpty()) {
            String shopNames = shops.stream()
                    .map(JointContractShop::getShopName)
                    .collect(Collectors.joining(", "));
            vo.setShopNames(shopNames);
        }

        return vo;
    }

    private BigDecimal calculatePaymentFee(Long contractId, JointGuaranteeMonthly monthlyData) {
        if (monthlyData == null) {
            return BigDecimal.ZERO;
        }
        LambdaQueryWrapper<JointPaymentFee> feeWrapper = new LambdaQueryWrapper<>();
        feeWrapper.eq(JointPaymentFee::getContractId, contractId)
                  .eq(JointPaymentFee::getFeeBearer, "MERCHANT");
        List<JointPaymentFee> fees = paymentFeeMapper.selectList(feeWrapper);

        BigDecimal totalFee = BigDecimal.ZERO;
        for (JointPaymentFee fee : fees) {
            BigDecimal sales = getSalesByPaymentMethod(monthlyData, fee.getPaymentMethod());
            totalFee = totalFee.add(sales.multiply(fee.getFeeRate())
                    .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP));
        }
        return totalFee;
    }

    private BigDecimal getSalesByPaymentMethod(JointGuaranteeMonthly monthly, String method) {
        if (monthly == null || method == null) {
            return BigDecimal.ZERO;
        }
        switch (method) {
            case "CASH": return monthly.getCashSales() != null ? monthly.getCashSales() : BigDecimal.ZERO;
            case "WECHAT": return monthly.getWechatSales() != null ? monthly.getWechatSales() : BigDecimal.ZERO;
            case "ALIPAY": return monthly.getAlipaySales() != null ? monthly.getAlipaySales() : BigDecimal.ZERO;
            case "BANK": return monthly.getBankSales() != null ? monthly.getBankSales() : BigDecimal.ZERO;
            case "OTHER": return monthly.getOtherSales() != null ? monthly.getOtherSales() : BigDecimal.ZERO;
            default: return BigDecimal.ZERO;
        }
    }

    private String generateSettlementNo() {
        return "JS" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"))
                + String.format("%03d", new Random().nextInt(1000));
    }

    /**
     * 从联营结算录入创建统一销售记录
     */
    private void createSalesReportFromJoint(JointSalesDataInputDTO dto) {
        JointContract contract = contractMapper.selectById(dto.getContractId());
        if (contract == null) {
            throw new RuntimeException("联营合同不存在: " + dto.getContractId());
        }

        // 获取铺位
        LambdaQueryWrapper<JointContractShop> shopWrapper = new LambdaQueryWrapper<>();
        shopWrapper.eq(JointContractShop::getContractId, dto.getContractId())
                   .last("LIMIT 1");
        JointContractShop shop = contractShopMapper.selectOne(shopWrapper);

        // 生成交易号
        String transactionNo = generateJointSalesTransactionNo();

        // 创建主记录
        MerchantSalesReport report = new MerchantSalesReport();
        report.setTransactionNo(transactionNo);
        report.setSource("MANUAL");
        report.setBusinessType("JOINT");
        report.setContractId(dto.getContractId());
        report.setMerchantId(contract.getMerchantId());
        report.setMerchantName(contract.getMerchantName());
        report.setShopId(shop != null ? shop.getShopId() : null);
        report.setShopName(shop != null ? shop.getShopName() : null);
        report.setContractNo(contract.getContractNo());
        report.setReportMonth(dto.getYearMonth());
        report.setReportDate(dto.getYearMonth() + "-01");
        report.setTransactionTime(LocalDateTime.now());
        report.setPeriodType("MONTHLY");
        report.setOriginalAmount(dto.getTotalSales());
        report.setDiscountAmount(BigDecimal.ZERO);
        report.setTotalAmount(dto.getTotalSales());
        report.setTotalQuantity(1);
        report.setSalesAmount(dto.getTotalSales());
        report.setRemark(dto.getRemark());
        report.setReportType("OPERATION_PROXY");
        report.setReportTime(LocalDateTime.now());
        report.setStatus("APPROVED"); // 联营录入的数据直接设为已通过
        report.setStatusFlag(1);
        report.setDeleted(0);

        salesReportMapper.insert(report);

        // 创建支付明细
        Map<String, BigDecimal> paymentMap = new LinkedHashMap<>();
        paymentMap.put("CASH", dto.getCashSales());
        paymentMap.put("WECHAT", dto.getWechatSales());
        paymentMap.put("ALIPAY", dto.getAlipaySales());
        paymentMap.put("BANK_CARD", dto.getBankSales());
        paymentMap.put("OTHER", dto.getOtherSales());

        // 查询支付方式名称映射
        LambdaQueryWrapper<SysPayInstrument> pmWrapper = new LambdaQueryWrapper<>();
        pmWrapper.eq(SysPayInstrument::getStatus, 1);
        List<SysPayInstrument> instruments = payInstrumentMapper.selectList(pmWrapper);
        Map<String, String> pmNameMap = new HashMap<>();
        for (SysPayInstrument inst : instruments) {
            pmNameMap.put(inst.getInstrumentCode(), inst.getInstrumentName());
        }

        for (Map.Entry<String, BigDecimal> entry : paymentMap.entrySet()) {
            BigDecimal amount = entry.getValue();
            if (amount != null && amount.compareTo(BigDecimal.ZERO) > 0) {
                MerchantSalesPayment payment = new MerchantSalesPayment();
                payment.setReportId(report.getId());
                payment.setPaymentMethodCode(entry.getKey());
                payment.setPaymentMethodName(pmNameMap.getOrDefault(entry.getKey(), entry.getKey()));
                payment.setAmount(amount);
                payment.setCreateTime(LocalDateTime.now());
                salesPaymentMapper.insert(payment);
            }
        }
    }

    /**
     * 生成联营销售交易号 SAL-yyyyMMdd-NNNN
     */
    private String generateJointSalesTransactionNo() {
        String dateStr = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        String prefix = "SAL-" + dateStr + "-";

        // 查询当天已有的交易号数量
        LambdaQueryWrapper<MerchantSalesReport> wrapper = new LambdaQueryWrapper<>();
        wrapper.likeRight(MerchantSalesReport::getTransactionNo, prefix);
        Long count = salesReportMapper.selectCount(wrapper);

        return prefix + String.format("%04d", count + 1);
    }

    /**
     * 聚合合同某月的销售总额（从 merchant_sales_report）
     */
    private BigDecimal aggregateMonthlySales(Long contractId, String yearMonth) {
        LambdaQueryWrapper<MerchantSalesReport> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(MerchantSalesReport::getContractId, contractId)
               .eq(MerchantSalesReport::getReportMonth, yearMonth)
               .eq(MerchantSalesReport::getBusinessType, "JOINT");
        List<MerchantSalesReport> reports = salesReportMapper.selectList(wrapper);

        BigDecimal total = BigDecimal.ZERO;
        for (MerchantSalesReport r : reports) {
            if (r.getTotalAmount() != null) {
                total = total.add(r.getTotalAmount());
            }
        }
        return total;
    }

    /**
     * 聚合合同某月的支付方式拆分（从 merchant_sales_payment）
     */
    private Map<String, BigDecimal> aggregateMonthlyPayments(Long contractId, String yearMonth) {
        // 先查当月所有 report id
        LambdaQueryWrapper<MerchantSalesReport> reportWrapper = new LambdaQueryWrapper<>();
        reportWrapper.eq(MerchantSalesReport::getContractId, contractId)
                     .eq(MerchantSalesReport::getReportMonth, yearMonth)
                     .eq(MerchantSalesReport::getBusinessType, "JOINT")
                     .select(MerchantSalesReport::getId);
        List<MerchantSalesReport> reports = salesReportMapper.selectList(reportWrapper);

        Map<String, BigDecimal> result = new HashMap<>();
        if (reports.isEmpty()) {
            return result;
        }

        List<Long> reportIds = new ArrayList<>();
        for (MerchantSalesReport r : reports) {
            reportIds.add(r.getId());
        }

        LambdaQueryWrapper<MerchantSalesPayment> paymentWrapper = new LambdaQueryWrapper<>();
        paymentWrapper.in(MerchantSalesPayment::getReportId, reportIds);
        List<MerchantSalesPayment> payments = salesPaymentMapper.selectList(paymentWrapper);

        for (MerchantSalesPayment p : payments) {
            String code = p.getPaymentMethodCode();
            BigDecimal current = result.getOrDefault(code, BigDecimal.ZERO);
            result.put(code, current.add(p.getAmount() != null ? p.getAmount() : BigDecimal.ZERO));
        }
        return result;
    }
}
