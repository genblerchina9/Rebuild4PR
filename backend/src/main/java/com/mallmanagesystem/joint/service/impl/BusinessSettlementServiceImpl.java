package com.mallmanagesystem.joint.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.entity.BaseFeeItem;
import com.mallmanagesystem.entity.MerchantProduct;
import com.mallmanagesystem.entity.SalesItem;
import com.mallmanagesystem.entity.SalesPayment;
import com.mallmanagesystem.entity.SalesRecord;
import com.mallmanagesystem.entity.MerchantProductContract;
import com.mallmanagesystem.entity.SysPayInstrument;
import com.mallmanagesystem.mapper.BaseFeeItemMapper;
import com.mallmanagesystem.mapper.MerchantProductContractMapper;
import com.mallmanagesystem.mapper.MerchantProductMapper;
import com.mallmanagesystem.mapper.SalesItemMapper;
import com.mallmanagesystem.entity.Bill;
import com.mallmanagesystem.entity.SysDept;
import com.mallmanagesystem.mapper.BillMapper;
import com.mallmanagesystem.mapper.SysDeptMapper;
import com.mallmanagesystem.joint.calculator.JointCommissionCalculator;
import com.mallmanagesystem.joint.calculator.JointCommissionCalculator.CommissionResult;
import com.mallmanagesystem.joint.dto.*;
import com.mallmanagesystem.joint.entity.*;
import com.mallmanagesystem.joint.mapper.*;
import com.mallmanagesystem.joint.service.IBusinessSettlementService;
import com.mallmanagesystem.mapper.SalesPaymentMapper;
import com.mallmanagesystem.mapper.SalesRecordMapper;
import com.mallmanagesystem.mapper.SysPayInstrumentMapper;
import com.mallmanagesystem.util.DataScopeHelper;
import com.mallmanagesystem.voucher.core.model.VoucherDraftParams;
import com.mallmanagesystem.voucher.core.model.VoucherEventType;
import com.mallmanagesystem.voucher.core.service.VoucherDraftHelper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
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
public class BusinessSettlementServiceImpl extends ServiceImpl<BusinessSettlementMapper, BusinessSettlement>
        implements IBusinessSettlementService {

    private final JointContractMapper contractMapper;
    private final JointContractShopMapper contractShopMapper;
    private final JointGuaranteeMonthlyMapper guaranteeMonthlyMapper;
    private final JointCommissionRateMapper commissionRateMapper;
    private final JointPaymentFeeMapper paymentFeeMapper;
    private final JointCommissionCalculator commissionCalculator;
    private final SalesRecordMapper salesReportMapper;
    private final SalesPaymentMapper salesPaymentMapper;
    private final SysPayInstrumentMapper payInstrumentMapper;
    private final DataScopeHelper dataScopeHelper;
    private final JointSettlementItemMapper settlementItemMapper;
    private final JointSettlementFeeMapper settlementFeeMapper;
    private final SalesItemMapper salesItemMapper;
    private final MerchantProductContractMapper productContractMapper;
    private final BaseFeeItemMapper baseFeeItemMapper;
    private final MerchantProductMapper merchantProductMapper;
    private final JointContractFeeItemMapper contractFeeItemMapper;
    private final PlatformTransactionManager transactionManager;
    private final SysDeptMapper sysDeptMapper;
    private final BillMapper monthlyFeeMapper;
    private final VoucherDraftHelper voucherDraftHelper;

    private static final DateTimeFormatter MONTH_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM");

    @Override
    public PageResult<JointSettlementListVO> getSettlementPage(JointSettlementQueryDTO query) {
        Page<BusinessSettlement> page = new Page<>(query.getPageNum(), query.getPageSize());
        LambdaQueryWrapper<BusinessSettlement> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(StringUtils.hasText(query.getSettlementMonth()),
                BusinessSettlement::getSettlementMonth, query.getSettlementMonth())
               .eq(query.getMerchantId() != null,
                BusinessSettlement::getMerchantId, query.getMerchantId())
               .like(StringUtils.hasText(query.getMerchantName()),
                BusinessSettlement::getMerchantName, query.getMerchantName())
               .eq(StringUtils.hasText(query.getStatus()),
                BusinessSettlement::getStatus, query.getStatus())
               .ge(query.getStartDateBegin() != null,
                BusinessSettlement::getSettlementStartDate, query.getStartDateBegin())
               .le(query.getEndDateEnd() != null,
                BusinessSettlement::getSettlementEndDate, query.getEndDateEnd())
               .orderByDesc(BusinessSettlement::getCreateTime);

        // 数据权限过滤（org_id 维度）
        dataScopeHelper.applyTo(wrapper, "org_id", null, "create_by");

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
            wrapper.in(BusinessSettlement::getContractId, contractIds);
        }

        Page<BusinessSettlement> result = baseMapper.selectPage(page, wrapper);

        List<JointSettlementListVO> voList = result.getRecords().stream()
                .map(this::convertToListVO)
                .collect(Collectors.toList());

        return PageResult.of(voList, result.getTotal(), result.getSize(), result.getCurrent());
    }

    @Override
    public void generateMonthlySettlement(String yearMonth, List<Long> contractIds) {
        // Find effective contracts
        LambdaQueryWrapper<JointContract> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(JointContract::getStatus, JointContract.STATUS_EFFECTIVE);
        if (contractIds != null && !contractIds.isEmpty()) {
            wrapper.in(JointContract::getId, contractIds);
        }
        List<JointContract> contracts = contractMapper.selectList(wrapper);

        TransactionTemplate txTemplate = new TransactionTemplate(transactionManager);

        for (JointContract contract : contracts) {
            try {
                txTemplate.execute(status -> {
                    generateSettlement(contract.getId(), yearMonth);
                    return null;
                });
            } catch (Exception e) {
                log.error("Failed to generate settlement for contract {}: {}",
                        contract.getContractNo(), e.getMessage(), e);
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
        LambdaQueryWrapper<BusinessSettlement> existWrapper = new LambdaQueryWrapper<>();
        existWrapper.eq(BusinessSettlement::getContractId, contractId)
                    .eq(BusinessSettlement::getSettlementMonth, yearMonth);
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

        // Find monthly guarantee data (settle_month stores yyyyMM format)
        String settleMonth = yearMonth.replace("-", "");
        LambdaQueryWrapper<JointGuaranteeMonthly> monthlyWrapper = new LambdaQueryWrapper<>();
        monthlyWrapper.eq(JointGuaranteeMonthly::getContractId, contractId)
                      .eq(JointGuaranteeMonthly::getYearMonth, settleMonth);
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
        BusinessSettlement settlement = new BusinessSettlement();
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

        // 生成商品明细
        BigDecimal totalTaxedSettlement = generateSettlementItems(settlement, contract, yearMonth);

        // 生成费用明细（传入商品明细汇总后的销售额）
        BigDecimal itemTotalSales = calculateItemTotalSales(settlement.getId());
        BigDecimal deductFees = generateSettlementFees(settlement, contract, yearMonth, itemTotalSales);

        // 用商品明细数据回填结算单头
        if (totalTaxedSettlement.compareTo(BigDecimal.ZERO) > 0) {
            settlement.setTotalSales(itemTotalSales);
            settlement.setTotalCommission(itemTotalSales.subtract(totalTaxedSettlement)
                    .setScale(2, RoundingMode.HALF_UP));
            settlement.setBaseCommission(settlement.getTotalCommission());
        }

        // 更新应付金额：含税结算总额 - 账扣费用
        if (totalTaxedSettlement.compareTo(BigDecimal.ZERO) > 0 || deductFees.compareTo(BigDecimal.ZERO) > 0) {
            settlement.setPayableAmount(totalTaxedSettlement.subtract(deductFees)
                    .setScale(2, RoundingMode.HALF_UP));
        }

        if (totalTaxedSettlement.compareTo(BigDecimal.ZERO) > 0 || deductFees.compareTo(BigDecimal.ZERO) > 0) {
            baseMapper.updateById(settlement);
        }

        return settlement.getId();
    }

    @Override
    public JointSettlementDetailVO getSettlementDetail(Long id) {
        BusinessSettlement settlement = baseMapper.selectById(id);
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
        detail.setApprovalStatus(settlement.getApprovalStatus());
        detail.setApprovalInstanceId(settlement.getApprovalInstanceId());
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
            detail.setSalesDeptName(contract.getSalesDeptName());
            detail.setMainBrand(contract.getMainBrand());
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

        // Auto-generate fee records for legacy settlements (created before code change)
        Long feeCount = settlementFeeMapper.selectCount(
                new LambdaQueryWrapper<JointSettlementFee>().eq(JointSettlementFee::getSettlementId, id));
        if (feeCount != null && feeCount == 0) {
            BigDecimal deductFees = generateSettlementFees(settlement, contract,
                    settlement.getSettlementMonth(), settlement.getTotalSales());
            if (deductFees.compareTo(BigDecimal.ZERO) > 0 && settlement.getPayableAmount() != null) {
                settlement.setPayableAmount(settlement.getPayableAmount().subtract(deductFees)
                        .setScale(2, RoundingMode.HALF_UP));
                baseMapper.updateById(settlement);
            }
        }

        // Build product sales items
        LambdaQueryWrapper<JointSettlementItem> itemWrapper = new LambdaQueryWrapper<>();
        itemWrapper.eq(JointSettlementItem::getSettlementId, id)
                   .orderByAsc(JointSettlementItem::getId);
        List<JointSettlementItem> itemEntities = settlementItemMapper.selectList(itemWrapper);
        List<JointSettlementItemVO> itemVOs = new ArrayList<>();
        for (JointSettlementItem item : itemEntities) {
            JointSettlementItemVO vo = new JointSettlementItemVO();
            vo.setId(item.getId());
            vo.setProductId(item.getProductId());
            vo.setProductCode(item.getProductCode());
            vo.setProductName(item.getProductName());
            vo.setSalesDept(item.getSalesDept());
            vo.setSalesQuantity(item.getSalesQuantity());
            vo.setSalesAmount(item.getSalesAmount());
            vo.setDiscountAmount(item.getDiscountAmount());
            vo.setCouponAmount(item.getCouponAmount());
            vo.setCommissionRate(item.getCommissionRate());
            vo.setTaxedSettlement(item.getTaxedSettlement());
            vo.setTaxRate(item.getTaxRate());
            vo.setTaxAmount(item.getTaxAmount());
            vo.setUntaxedSettlement(item.getUntaxedSettlement());
            itemVOs.add(vo);
        }
        detail.setItems(itemVOs);

        // If no product-level items but settlement has sales data, generate a summary row for display
        if (itemVOs.isEmpty() && settlement.getTotalSales() != null
                && settlement.getTotalSales().compareTo(BigDecimal.ZERO) > 0) {
            BigDecimal rate = settlement.getAppliedRate() != null ? settlement.getAppliedRate() : BigDecimal.ZERO;
            BigDecimal taxedSettlement = settlement.getTotalSales()
                    .multiply(BigDecimal.ONE.subtract(rate.divide(BigDecimal.valueOf(100), 4, RoundingMode.HALF_UP)))
                    .setScale(2, RoundingMode.HALF_UP);
            BigDecimal defaultTaxRate = new BigDecimal("13");
            BigDecimal untaxedSettlement = taxedSettlement
                    .divide(BigDecimal.ONE.add(defaultTaxRate.divide(BigDecimal.valueOf(100), 4, RoundingMode.HALF_UP)), 2, RoundingMode.HALF_UP);
            BigDecimal taxAmount = taxedSettlement.subtract(untaxedSettlement).setScale(2, RoundingMode.HALF_UP);

            JointSettlementItemVO summaryItem = new JointSettlementItemVO();
            summaryItem.setProductCode("--");
            summaryItem.setProductName("（合同汇总，无商品明细）");
            summaryItem.setSalesDept(contract != null ? contract.getSalesDeptName() : null);
            summaryItem.setSalesQuantity(BigDecimal.ONE);
            summaryItem.setSalesAmount(settlement.getTotalSales());
            summaryItem.setDiscountAmount(BigDecimal.ZERO);
            summaryItem.setCouponAmount(BigDecimal.ZERO);
            summaryItem.setCommissionRate(rate);
            summaryItem.setTaxedSettlement(taxedSettlement);
            summaryItem.setTaxRate(defaultTaxRate);
            summaryItem.setTaxAmount(taxAmount);
            summaryItem.setUntaxedSettlement(untaxedSettlement);
            detail.setItems(Collections.singletonList(summaryItem));
        }

        // Build fee details
        LambdaQueryWrapper<JointSettlementFee> feeQWrapper = new LambdaQueryWrapper<>();
        feeQWrapper.eq(JointSettlementFee::getSettlementId, id)
                   .orderByAsc(JointSettlementFee::getId);
        List<JointSettlementFee> feeEntities = settlementFeeMapper.selectList(feeQWrapper);
        List<JointSettlementFeeVO> feeVOs = new ArrayList<>();
        BigDecimal costFees = BigDecimal.ZERO;
        BigDecimal feeFees = BigDecimal.ZERO;
        BigDecimal cashFees = BigDecimal.ZERO;
        for (JointSettlementFee fee : feeEntities) {
            JointSettlementFeeVO vo = new JointSettlementFeeVO();
            vo.setId(fee.getId());
            vo.setFeeItemId(fee.getFeeItemId());
            vo.setFeeItemCode(fee.getFeeItemCode());
            vo.setFeeItemName(fee.getFeeItemName());
            vo.setFeeAttribute(fee.getFeeAttribute());
            vo.setCollectionMethod(fee.getCollectionMethod());
            vo.setFeeDescription(fee.getFeeDescription());
            vo.setAmount(fee.getAmount());
            vo.setAffectsPayable(fee.getAffectsPayable());
            feeVOs.add(vo);

            BigDecimal amt = fee.getAmount() != null ? fee.getAmount() : BigDecimal.ZERO;
            if ("COST".equals(fee.getFeeAttribute())) {
                costFees = costFees.add(amt);
            } else {
                feeFees = feeFees.add(amt);
            }
            if ("CASH".equals(fee.getCollectionMethod())) {
                cashFees = cashFees.add(amt);
            }
        }
        detail.setFees(feeVOs);

        // Calculate invoice summary
        JointSettlementInvoiceVO invoice = new JointSettlementInvoiceVO();
        BigDecimal totalTaxedFromItems = BigDecimal.ZERO;
        for (JointSettlementItemVO itemVo : itemVOs) {
            if (itemVo.getTaxedSettlement() != null) {
                totalTaxedFromItems = totalTaxedFromItems.add(itemVo.getTaxedSettlement());
            }
        }
        // 商户应开票 = 含税结算总额 + 记成本费用
        invoice.setMerchantInvoiceAmount(totalTaxedFromItems.add(costFees)
                .setScale(2, RoundingMode.HALF_UP));
        // 商场应开票 = 记费用合计（分成是成本不开票）
        invoice.setMallInvoiceAmount(feeFees);
        // 现金缴纳合计 = CASH类费用
        invoice.setCashPaymentTotal(cashFees);
        detail.setInvoiceSummary(invoice);

        return detail;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void confirmSettlement(Long id) {
        BusinessSettlement settlement = baseMapper.selectById(id);
        if (settlement == null) {
            throw new RuntimeException("Settlement not found: " + id);
        }
        if (!"DRAFT".equals(settlement.getStatus())) {
            throw new RuntimeException("Only DRAFT settlements can be confirmed");
        }
        settlement.setStatus("CONFIRMED");
        baseMapper.updateById(settlement);

        // 自动生成应付账单
        try {
            generatePayableBill(settlement);
        } catch (Exception e) {
            log.error("Failed to generate payable bill for settlement {}: {}",
                    settlement.getSettlementNo(), e.getMessage(), e);
        }

        // 推送联营月结确认凭证草稿
        voucherDraftHelper.pushDraft(VoucherEventType.JOINT_MONTHLY_SETTLE,
                VoucherDraftParams.builder()
                        .bizId(settlement.getId())
                        .bizNo(settlement.getSettlementNo())
                        .amount(settlement.getPayableAmount())
                        .build());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void executeSettlement(Long id, BigDecimal adjustmentAmount, String remark) {
        BusinessSettlement settlement = baseMapper.selectById(id);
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

        // 推送联营销售款代收凭证草稿
        voucherDraftHelper.pushDraft(VoucherEventType.JOINT_SALES_COLLECT,
                VoucherDraftParams.builder()
                        .bizId(settlement.getId())
                        .bizNo(settlement.getSettlementNo())
                        .amount(payable)
                        .build());
    }
    @Transactional(rollbackFor = Exception.class)
    public void markAsPaid(Long id, String paymentVoucher) {
        BusinessSettlement settlement = baseMapper.selectById(id);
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
    public List<BusinessSettlement> getPendingSettlements(Long contractId) {
        LambdaQueryWrapper<BusinessSettlement> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(BusinessSettlement::getContractId, contractId)
               .in(BusinessSettlement::getStatus, "DRAFT", "CONFIRMED")
               .orderByAsc(BusinessSettlement::getSettlementMonth);
        return baseMapper.selectList(wrapper);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void inputSalesData(JointSalesDataInputDTO dto) {
        // 1. 写入统一销售表 sales_record（V2 对接）
        createSalesReportFromJoint(dto);

        // 2. 同步月度汇总到 joint_guarantee_monthly（保持结算模块兼容）
        LambdaQueryWrapper<JointGuaranteeMonthly> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(JointGuaranteeMonthly::getContractId, dto.getContractId())
               .eq(JointGuaranteeMonthly::getYearMonth, dto.getYearMonth());
        JointGuaranteeMonthly monthly = guaranteeMonthlyMapper.selectOne(wrapper);

        // 重新从 sales_record 聚合当月数据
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

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateFeeCollectionMethod(Long feeId, String collectionMethod) {
        JointSettlementFee fee = settlementFeeMapper.selectById(feeId);
        if (fee == null) {
            throw new RuntimeException("Fee record not found: " + feeId);
        }
        if (!"DEDUCT".equals(collectionMethod) && !"CASH".equals(collectionMethod)) {
            throw new RuntimeException("Invalid collection method: " + collectionMethod);
        }

        boolean oldAffectsPayable = Boolean.TRUE.equals(fee.getAffectsPayable());
        boolean newAffectsPayable = "DEDUCT".equals(collectionMethod);

        fee.setCollectionMethod(collectionMethod);
        fee.setAffectsPayable(newAffectsPayable);
        settlementFeeMapper.updateById(fee);

        // Recalculate payable if affects_payable changed
        if (oldAffectsPayable != newAffectsPayable) {
            Long settlementId = fee.getSettlementId();
            // Recalculate total deduct fees
            LambdaQueryWrapper<JointSettlementFee> feeWrapper = new LambdaQueryWrapper<>();
            feeWrapper.eq(JointSettlementFee::getSettlementId, settlementId)
                      .eq(JointSettlementFee::getAffectsPayable, true);
            List<JointSettlementFee> deductFees = settlementFeeMapper.selectList(feeWrapper);
            BigDecimal totalDeduct = BigDecimal.ZERO;
            for (JointSettlementFee f : deductFees) {
                if (f.getAmount() != null) {
                    totalDeduct = totalDeduct.add(f.getAmount());
                }
            }

            // Sum taxed settlement from items
            BigDecimal totalTaxedSettlement = BigDecimal.ZERO;
            LambdaQueryWrapper<JointSettlementItem> itemWrapper = new LambdaQueryWrapper<>();
            itemWrapper.eq(JointSettlementItem::getSettlementId, settlementId);
            List<JointSettlementItem> items = settlementItemMapper.selectList(itemWrapper);
            for (JointSettlementItem item : items) {
                if (item.getTaxedSettlement() != null) {
                    totalTaxedSettlement = totalTaxedSettlement.add(item.getTaxedSettlement());
                }
            }

            BusinessSettlement settlement = baseMapper.selectById(settlementId);
            if (settlement != null) {
                settlement.setPayableAmount(totalTaxedSettlement.subtract(totalDeduct)
                        .setScale(2, RoundingMode.HALF_UP));
                baseMapper.updateById(settlement);
            }
        }
    }

    // ========== Private methods ==========

    /**
     * 解析实际销售部门名称：品牌级叶子部门取其上级（品类部门）
     * 层级示例: 营业一部 → 服饰鞋品 → Dior → 取"服饰鞋品"
     */
    private String resolveSalesDeptName(JointContract contract) {
        if (contract.getSalesDeptId() == null) {
            return contract.getSalesDeptName();
        }
        SysDept dept = sysDeptMapper.selectById(contract.getSalesDeptId());
        if (dept == null || dept.getParentId() == null || dept.getParentId() == 0) {
            return contract.getSalesDeptName();
        }
        // 判断是否有子部门：有子部门说明是品类级（如"服饰鞋品"），直接用
        int childCount = sysDeptMapper.selectChildrenCount(dept.getId());
        if (childCount > 0) {
            return dept.getDeptName();
        }
        // 叶子节点（品牌级如 Dior），取父部门名
        SysDept parent = sysDeptMapper.selectById(dept.getParentId());
        return parent != null ? parent.getDeptName() : dept.getDeptName();
    }

    /**
     * 汇总商品明细的销售额
     */
    private BigDecimal calculateItemTotalSales(Long settlementId) {
        LambdaQueryWrapper<JointSettlementItem> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(JointSettlementItem::getSettlementId, settlementId);
        List<JointSettlementItem> items = settlementItemMapper.selectList(wrapper);
        BigDecimal total = BigDecimal.ZERO;
        for (JointSettlementItem item : items) {
            if (item.getSalesAmount() != null) {
                total = total.add(item.getSalesAmount());
            }
        }
        return total;
    }

    /**
     * 生成商品明细（从 sales_item 按 product_id 分组）
     * @return 含税结算金额合计
     */
    private BigDecimal generateSettlementItems(BusinessSettlement settlement, JointContract contract, String yearMonth) {
        Long contractId = contract.getId();

        // 查询当月该合同的所有销售报告
        LambdaQueryWrapper<SalesRecord> reportWrapper = new LambdaQueryWrapper<>();
        reportWrapper.eq(SalesRecord::getContractId, contractId)
                     .eq(SalesRecord::getReportMonth, yearMonth)
                     .eq(SalesRecord::getBusinessType, "JOINT")
                     .select(SalesRecord::getId);
        List<SalesRecord> reports = salesReportMapper.selectList(reportWrapper);
        if (reports.isEmpty()) {
            return BigDecimal.ZERO;
        }

        List<Long> reportIds = new ArrayList<>();
        for (SalesRecord r : reports) {
            reportIds.add(r.getId());
        }

        // 查询所有商品明细行
        LambdaQueryWrapper<SalesItem> itemWrapper = new LambdaQueryWrapper<>();
        itemWrapper.in(SalesItem::getReportId, reportIds);
        List<SalesItem> salesItems = salesItemMapper.selectList(itemWrapper);
        if (salesItems.isEmpty()) {
            return BigDecimal.ZERO;
        }

        // 按 productId 分组
        Map<Long, List<SalesItem>> grouped = new LinkedHashMap<>();
        for (SalesItem item : salesItems) {
            Long pid = item.getProductId();
            if (pid == null) {
                continue;
            }
            List<SalesItem> list = grouped.get(pid);
            if (list == null) {
                list = new ArrayList<>();
                grouped.put(pid, list);
            }
            list.add(item);
        }

        // 查询合同下的商品绑定（取扣率）
        LambdaQueryWrapper<MerchantProductContract> pcWrapper = new LambdaQueryWrapper<>();
        pcWrapper.eq(MerchantProductContract::getContractId, contractId);
        List<MerchantProductContract> productContracts = productContractMapper.selectList(pcWrapper);
        Map<Long, MerchantProductContract> pcMap = new HashMap<>();
        for (MerchantProductContract pc : productContracts) {
            pcMap.put(pc.getProductId(), pc);
        }

        BigDecimal totalTaxedSettlement = BigDecimal.ZERO;

        for (Map.Entry<Long, List<SalesItem>> entry : grouped.entrySet()) {
            Long productId = entry.getKey();
            List<SalesItem> items = entry.getValue();

            // 聚合商品数据
            BigDecimal salesQuantity = BigDecimal.ZERO;
            BigDecimal salesAmount = BigDecimal.ZERO;
            BigDecimal discountAmount = BigDecimal.ZERO;
            for (SalesItem si : items) {
                if (si.getQuantity() != null) {
                    salesQuantity = salesQuantity.add(BigDecimal.valueOf(si.getQuantity()));
                }
                // 销售额取原价 = unitPrice * quantity
                if (si.getUnitPrice() != null && si.getQuantity() != null) {
                    salesAmount = salesAmount.add(si.getUnitPrice().multiply(BigDecimal.valueOf(si.getQuantity())));
                }
                if (si.getDiscountAmount() != null) {
                    discountAmount = discountAmount.add(si.getDiscountAmount());
                }
            }

            // 取商品信息
            MerchantProduct product = merchantProductMapper.selectById(productId);
            String productCode = product != null ? product.getProductCode() : "";
            String productName = product != null ? product.getProductName() : "";

            // 取扣率：优先商品合同绑定，其次合同统一扣率
            BigDecimal commissionRate = BigDecimal.ZERO;
            MerchantProductContract pc = pcMap.get(productId);
            if (pc != null && pc.getCommissionRate() != null) {
                commissionRate = pc.getCommissionRate();
            } else if (contract.getDefaultCommissionRate() != null) {
                commissionRate = contract.getDefaultCommissionRate();
            }

            // 归一化扣率为小数：>=1 视为百分比（如18），<1 视为小数（如0.18）
            BigDecimal rateDecimal;
            if (commissionRate.compareTo(BigDecimal.ONE) >= 0) {
                rateDecimal = commissionRate.divide(BigDecimal.valueOf(100), 4, RoundingMode.HALF_UP);
            } else {
                rateDecimal = commissionRate;
            }
            // 存储百分比形式用于显示
            BigDecimal ratePercent = rateDecimal.multiply(BigDecimal.valueOf(100)).setScale(2, RoundingMode.HALF_UP);

            // 取税率：优先商品 outputTaxRate，兜底 13%
            BigDecimal taxRate = new BigDecimal("13");
            if (product != null && product.getOutputTaxRate() != null) {
                taxRate = product.getOutputTaxRate();
            }

            // 计算
            BigDecimal taxedSettlement = salesAmount.multiply(BigDecimal.ONE.subtract(rateDecimal))
                    .setScale(2, RoundingMode.HALF_UP);
            BigDecimal untaxedSettlement = taxedSettlement.divide(BigDecimal.ONE.add(taxRate.divide(BigDecimal.valueOf(100), 4, RoundingMode.HALF_UP)), 2, RoundingMode.HALF_UP);
            BigDecimal taxAmount = taxedSettlement.subtract(untaxedSettlement).setScale(2, RoundingMode.HALF_UP);

            totalTaxedSettlement = totalTaxedSettlement.add(taxedSettlement);

            // 构建明细记录
            JointSettlementItem settleItem = new JointSettlementItem();
            settleItem.setSettlementId(settlement.getId());
            settleItem.setProductId(productId);
            settleItem.setProductCode(productCode);
            settleItem.setProductName(productName);
            settleItem.setSalesDept(resolveSalesDeptName(contract));
            settleItem.setSalesQuantity(salesQuantity);
            settleItem.setSalesAmount(salesAmount.setScale(2, RoundingMode.HALF_UP));
            settleItem.setDiscountAmount(discountAmount.setScale(2, RoundingMode.HALF_UP));
            settleItem.setCouponAmount(BigDecimal.ZERO);
            settleItem.setCommissionRate(ratePercent);
            settleItem.setTaxedSettlement(taxedSettlement);
            settleItem.setTaxRate(taxRate);
            settleItem.setTaxAmount(taxAmount);
            settleItem.setUntaxedSettlement(untaxedSettlement);
            settlementItemMapper.insert(settleItem);
        }

        return totalTaxedSettlement;
    }

    /**
     * 生成费用明细（从 joint_contract_fee_item + base_fee_item）
     * @return 账扣费用合计（影响应付金额）
     */
    private BigDecimal generateSettlementFees(BusinessSettlement settlement, JointContract contract,
                                               String yearMonth, BigDecimal totalSales) {
        Long contractId = contract.getId();

        // 查询合同费用项目
        LambdaQueryWrapper<JointContractFeeItem> feeWrapper = new LambdaQueryWrapper<>();
        feeWrapper.eq(JointContractFeeItem::getContractId, contractId);
        List<JointContractFeeItem> contractFees = contractFeeItemMapper.selectList(feeWrapper);
        if (contractFees.isEmpty()) {
            return BigDecimal.ZERO;
        }

        // 预加载所有费用项目定义（用于名称匹配 feeAttribute/collectionMethod）
        List<BaseFeeItem> allFeeItems = baseFeeItemMapper.selectList(null);
        Map<String, BaseFeeItem> feeItemByName = new HashMap<>();
        for (BaseFeeItem fi : allFeeItems) {
            feeItemByName.put(fi.getItemName(), fi);
        }

        BigDecimal deductFees = BigDecimal.ZERO;

        for (JointContractFeeItem cf : contractFees) {
            // 检查费用是否在当前月份生效
            if (cf.getStartMonth() != null && cf.getStartMonth().compareTo(yearMonth) > 0) {
                continue;
            }
            if (cf.getEndMonth() != null && cf.getEndMonth().compareTo(yearMonth) < 0) {
                continue;
            }

            // 计算费用金额
            BigDecimal feeAmount = BigDecimal.ZERO;
            if (cf.getAmount() != null) {
                String chargeMethod = cf.getChargeMethod();
                if ("FIXED_MONTHLY".equals(chargeMethod) || "FIXED_ONE_TIME".equals(chargeMethod)) {
                    feeAmount = cf.getAmount();
                } else if ("FIXED_DAILY".equals(chargeMethod)) {
                    int days = settlement.getSettlementEndDate().getDayOfMonth();
                    feeAmount = cf.getAmount().multiply(BigDecimal.valueOf(days))
                            .setScale(2, RoundingMode.HALF_UP);
                } else if ("SALES_RATIO".equals(chargeMethod)) {
                    feeAmount = totalSales.multiply(cf.getAmount())
                            .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
                } else {
                    feeAmount = cf.getAmount();
                }
            }

            if (feeAmount.compareTo(BigDecimal.ZERO) == 0) {
                continue;
            }

            // 按名称匹配 base_fee_item 取 feeAttribute 和 collectionMethod
            BaseFeeItem matched = feeItemByName.get(cf.getFeeName());
            String feeAttribute = (matched != null && matched.getFeeAttribute() != null)
                    ? matched.getFeeAttribute() : "FEE";
            String collectionMethod = (matched != null && matched.getCollectionMethod() != null)
                    ? matched.getCollectionMethod() : "DEDUCT";
            Long feeItemId = (matched != null) ? matched.getId() : null;
            String feeItemCode = (matched != null && matched.getItemCode() != null)
                    ? matched.getItemCode() : "";

            boolean affectsPayable = "DEDUCT".equals(collectionMethod);
            if (affectsPayable) {
                deductFees = deductFees.add(feeAmount);
            }

            JointSettlementFee settleFee = new JointSettlementFee();
            settleFee.setSettlementId(settlement.getId());
            settleFee.setFeeItemId(feeItemId);
            settleFee.setFeeItemCode(feeItemCode);
            settleFee.setFeeItemName(cf.getFeeName());
            settleFee.setFeeAttribute(feeAttribute);
            settleFee.setCollectionMethod(collectionMethod);
            settleFee.setFeeDescription(cf.getRemark());
            settleFee.setAmount(feeAmount);
            settleFee.setAffectsPayable(affectsPayable);
            settlementFeeMapper.insert(settleFee);
        }

        return deductFees;
    }

    private JointSettlementListVO convertToListVO(BusinessSettlement settlement) {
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
        SalesRecord report = new SalesRecord();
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
                SalesPayment payment = new SalesPayment();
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
        LambdaQueryWrapper<SalesRecord> wrapper = new LambdaQueryWrapper<>();
        wrapper.likeRight(SalesRecord::getTransactionNo, prefix);
        Long count = salesReportMapper.selectCount(wrapper);

        return prefix + String.format("%04d", count + 1);
    }

    /**
     * 聚合合同某月的销售总额（从 sales_record）
     */
    private BigDecimal aggregateMonthlySales(Long contractId, String yearMonth) {
        LambdaQueryWrapper<SalesRecord> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(SalesRecord::getContractId, contractId)
               .eq(SalesRecord::getReportMonth, yearMonth)
               .eq(SalesRecord::getBusinessType, "JOINT");
        List<SalesRecord> reports = salesReportMapper.selectList(wrapper);

        BigDecimal total = BigDecimal.ZERO;
        for (SalesRecord r : reports) {
            if (r.getTotalAmount() != null) {
                total = total.add(r.getTotalAmount());
            }
        }
        return total;
    }

    /**
     * 聚合合同某月的支付方式拆分（从 sales_payment）
     */
    private Map<String, BigDecimal> aggregateMonthlyPayments(Long contractId, String yearMonth) {
        // 先查当月所有 report id
        LambdaQueryWrapper<SalesRecord> reportWrapper = new LambdaQueryWrapper<>();
        reportWrapper.eq(SalesRecord::getContractId, contractId)
                     .eq(SalesRecord::getReportMonth, yearMonth)
                     .eq(SalesRecord::getBusinessType, "JOINT")
                     .select(SalesRecord::getId);
        List<SalesRecord> reports = salesReportMapper.selectList(reportWrapper);

        Map<String, BigDecimal> result = new HashMap<>();
        if (reports.isEmpty()) {
            return result;
        }

        List<Long> reportIds = new ArrayList<>();
        for (SalesRecord r : reports) {
            reportIds.add(r.getId());
        }

        LambdaQueryWrapper<SalesPayment> paymentWrapper = new LambdaQueryWrapper<>();
        paymentWrapper.in(SalesPayment::getReportId, reportIds);
        List<SalesPayment> payments = salesPaymentMapper.selectList(paymentWrapper);

        for (SalesPayment p : payments) {
            String code = p.getPaymentMethodCode();
            BigDecimal current = result.getOrDefault(code, BigDecimal.ZERO);
            result.put(code, current.add(p.getAmount() != null ? p.getAmount() : BigDecimal.ZERO));
        }
        return result;
    }

    @Override
    @org.springframework.transaction.annotation.Transactional(rollbackFor = Exception.class)
    public void linkFeesToSettlement(List<Long> feeIds, Long settlementId) {
        BusinessSettlement settlement = this.getById(settlementId);
        if (settlement == null) {
            throw new com.mallmanagesystem.common.BusinessException("结算单不存在");
        }

        for (Long feeId : feeIds) {
            Bill fee = monthlyFeeMapper.selectById(feeId);
            if (fee == null) {
                throw new com.mallmanagesystem.common.BusinessException("费用记录不存在: " + feeId);
            }
            if (fee.getPaymentPlanId() != null) {
                throw new com.mallmanagesystem.common.BusinessException("费用已关联账单: " + feeId);
            }

            // 创建结算费用明细
            JointSettlementFee settlementFee = new JointSettlementFee();
            settlementFee.setSettlementId(settlementId);
            settlementFee.setFeeItemId(fee.getFeeItemId());
            settlementFee.setFeeItemName(fee.getFeeItemName());
            settlementFee.setFeeAttribute("FEE");
            settlementFee.setCollectionMethod("CASH");
            settlementFee.setAmount(fee.getActualAmount());
            settlementFee.setAffectsPayable(true);
            settlementFeeMapper.insert(settlementFee);

            // 标记费用已关联（用 settlementId 作为关联标识）
            fee.setPaymentPlanId(settlementId);
            fee.setStatus("PENDING");
            monthlyFeeMapper.updateById(fee);
        }
    }

    /**
     * 月结确认后自动生成应付账单
     */
    private void generatePayableBill(BusinessSettlement settlement) {
        Bill bill = new Bill();
        bill.setContractId(settlement.getContractId());
        bill.setPartnerId(settlement.getMerchantId());
        bill.setDeptId(settlement.getDeptId());
        bill.setYearMonth(settlement.getSettlementMonth());
        bill.setDirection("PAYABLE");
        bill.setBillSource("JOINT_SETTLEMENT");

        // 设置日期字段
        bill.setBillDate(LocalDate.now());
        bill.setDueDate(LocalDate.now().plusMonths(1)); // 默认账期一个月

        // 设置金额
        bill.setGrossAmount(settlement.getPayableAmount());
        bill.setNetAmount(settlement.getPayableAmount());
        bill.setTaxAmount(java.math.BigDecimal.ZERO);
        bill.setPaidAmount(java.math.BigDecimal.ZERO);

        // 设置状态为已确认（月结已确认，账单直接确认）
        bill.setStatus("CONFIRMED");

        // 设置费用项目信息
        bill.setFeeItemName("联营结算分成");
        bill.setFeeItemCode("JOINT_SETTLEMENT");
        bill.setFeeSource("MANUAL");
        bill.setFeeType("NORMAL");

        monthlyFeeMapper.insert(bill);

        log.info("Generated payable bill {} for settlement {}",
                bill.getId(), settlement.getSettlementNo());
    }
}
