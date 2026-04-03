package com.mallmanagesystem.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.mallmanagesystem.common.BusinessException;
import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.dto.ContractTerminationDTO;
import com.mallmanagesystem.entity.ContractMonthlyFee;
import com.mallmanagesystem.entity.ContractPaymentPlan;
import com.mallmanagesystem.entity.ContractTermination;
import com.mallmanagesystem.entity.MerchantContract;
import com.mallmanagesystem.entity.MerchantIntention;
import com.mallmanagesystem.entity.MerchantRenovation;
import com.mallmanagesystem.mapper.ContractTerminationMapper;
import com.mallmanagesystem.mapper.MerchantIntentionMapper;
import com.mallmanagesystem.service.IAssetShopService;
import com.mallmanagesystem.service.IContractMonthlyFeeService;
import com.mallmanagesystem.service.IContractPaymentPlanService;
import com.mallmanagesystem.service.IContractTerminationService;
import com.mallmanagesystem.service.IMerchantContractService;
import com.mallmanagesystem.service.IMerchantIntentionService;
import com.mallmanagesystem.service.IRenovationService;
import com.mallmanagesystem.vo.ContractTerminationVO;
import com.mallmanagesystem.workflow.dto.ProcessStartDTO;
import com.mallmanagesystem.workflow.service.IWfProcessInstanceService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 合同退场服务实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ContractTerminationServiceImpl extends ServiceImpl<ContractTerminationMapper, ContractTermination>
        implements IContractTerminationService {

    private final ContractTerminationMapper terminationMapper;
    private final IMerchantContractService merchantContractService;
    private final IContractPaymentPlanService paymentPlanService;
    private final IContractMonthlyFeeService monthlyFeeService;
    private final IAssetShopService assetShopService;
    private final IMerchantIntentionService intentionService;
    private final MerchantIntentionMapper merchantIntentionMapper;
    private final IRenovationService renovationService;
    private final IWfProcessInstanceService processInstanceService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ContractTerminationVO createTermination(ContractTerminationDTO dto) {
        // 1. 校验合同
        MerchantContract contract = merchantContractService.getById(dto.getContractId());
        if (contract == null) {
            throw BusinessException.notFound("合同不存在");
        }
        if (!"ACTIVE".equals(contract.getContractStatus())) {
            throw BusinessException.badRequest("仅生效状态的合同可发起退场");
        }

        // 2. 检查是否已有未完成的退场申请
        LambdaQueryWrapper<ContractTermination> existQuery = new LambdaQueryWrapper<>();
        existQuery.eq(ContractTermination::getContractId, dto.getContractId())
                .in(ContractTermination::getStatus, Arrays.asList("DRAFT", "PENDING"))
                .eq(ContractTermination::getDeleted, 0);
        long existCount = this.count(existQuery);
        if (existCount > 0) {
            throw BusinessException.badRequest("该合同已有进行中的退场申请");
        }

        // 3. 创建退场记录
        ContractTermination termination = new ContractTermination();
        termination.setTerminationNo(generateTerminationNo());
        termination.setContractId(contract.getId());
        termination.setContractNo(contract.getContractNo());
        termination.setMerchantId(contract.getMerchantId());
        termination.setMerchantName(contract.getMerchantName());
        termination.setAssetId(contract.getAssetId());
        termination.setAssetName(contract.getAssetName());
        termination.setTerminationType(dto.getTerminationType());
        termination.setExitReason(dto.getExitReason());
        termination.setExitDate(dto.getExitDate());
        termination.setContractEndDate(contract.getContractEnd());
        termination.setRemark(dto.getRemark());
        termination.setSettlementRemark(dto.getSettlementRemark());
        termination.setStatus("DRAFT");

        // 违约金
        if ("EARLY_TERMINATION".equals(dto.getTerminationType()) && dto.getPenaltyAmount() != null) {
            termination.setPenaltyAmount(dto.getPenaltyAmount());
        } else {
            termination.setPenaltyAmount(BigDecimal.ZERO);
        }

        // 4. 自动计算费用结算
        calculateAndSetSettlement(termination, contract);

        this.save(termination);
        log.info("创建退场申请: terminationNo={}, contractNo={}", termination.getTerminationNo(), contract.getContractNo());

        return terminationMapper.selectTerminationDetail(termination.getId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ContractTerminationVO updateTermination(Long id, ContractTerminationDTO dto) {
        ContractTermination termination = this.getById(id);
        if (termination == null) {
            throw BusinessException.notFound("退场申请不存在");
        }
        if (!"DRAFT".equals(termination.getStatus())) {
            throw BusinessException.badRequest("仅草稿状态可编辑");
        }

        termination.setTerminationType(dto.getTerminationType());
        termination.setExitReason(dto.getExitReason());
        termination.setExitDate(dto.getExitDate());
        termination.setRemark(dto.getRemark());
        termination.setSettlementRemark(dto.getSettlementRemark());

        if ("EARLY_TERMINATION".equals(dto.getTerminationType()) && dto.getPenaltyAmount() != null) {
            termination.setPenaltyAmount(dto.getPenaltyAmount());
        } else {
            termination.setPenaltyAmount(BigDecimal.ZERO);
        }

        // 重算费用
        MerchantContract contract = merchantContractService.getById(termination.getContractId());
        calculateAndSetSettlement(termination, contract);

        this.updateById(termination);
        return terminationMapper.selectTerminationDetail(id);
    }

    @Override
    public ContractTerminationVO getTerminationDetail(Long id) {
        ContractTerminationVO vo = terminationMapper.selectTerminationDetail(id);
        if (vo == null) {
            throw BusinessException.notFound("退场申请不存在");
        }
        return vo;
    }

    @Override
    public PageResult<ContractTerminationVO> getTerminationPage(Integer page, Integer size,
                                                                  String keyword, String status) {
        long offset = (long) (page - 1) * size;
        List<ContractTerminationVO> records = terminationMapper.selectTerminationPage(keyword, status, null, null, offset, size);
        long total = terminationMapper.selectTerminationCount(keyword, status, null, null);
        return PageResult.of(records, total, size, page);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deleteTermination(Long id) {
        ContractTermination termination = this.getById(id);
        if (termination == null) {
            throw BusinessException.notFound("退场申请不存在");
        }
        if (!"DRAFT".equals(termination.getStatus())) {
            throw BusinessException.badRequest("仅草稿状态可删除");
        }
        termination.setDeleted(1);
        return this.updateById(termination);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void submitForApproval(Long id) {
        ContractTermination termination = this.getById(id);
        if (termination == null) {
            throw BusinessException.notFound("退场申请不存在");
        }
        if (!"DRAFT".equals(termination.getStatus())) {
            throw BusinessException.badRequest("仅草稿状态可提交审批");
        }

        // 启动工作流
        ProcessStartDTO startDTO = new ProcessStartDTO();
        startDTO.setBusinessType("CONTRACT_TERMINATION");
        startDTO.setBusinessId(termination.getId());
        startDTO.setBusinessTitle("退场审批-" + termination.getTerminationNo());
        // 设置商户ID（用于工作流通知解析商户收件人）
        startDTO.setMerchantId(getMerchantIdFromTermination(termination));
        processInstanceService.startProcess(startDTO);

        log.info("退场申请已提交审批: terminationNo={}", termination.getTerminationNo());
    }

    @Override
    public Map<String, Object> calculateSettlement(Long id) {
        ContractTermination termination = this.getById(id);
        if (termination == null) {
            throw BusinessException.notFound("退场申请不存在");
        }

        MerchantContract contract = merchantContractService.getById(termination.getContractId());
        if (contract == null) {
            throw BusinessException.notFound("关联合同不存在");
        }

        // 如果是DRAFT，重算并更新
        if ("DRAFT".equals(termination.getStatus())) {
            calculateAndSetSettlement(termination, contract);
            this.updateById(termination);
        }

        Map<String, Object> result = new LinkedHashMap<String, Object>();
        result.put("totalOutstanding", termination.getTotalOutstanding());
        result.put("totalRefundable", termination.getTotalRefundable());
        result.put("penaltyAmount", termination.getPenaltyAmount());
        result.put("netSettlement", termination.getNetSettlement());
        result.put("depositAmount", contract.getDepositAmount());

        // 未付账单明细
        List<ContractPaymentPlan> unpaidPlans = getUnpaidPlans(termination.getContractId(), termination.getExitDate());
        result.put("unpaidPlans", unpaidPlans);

        // 可退费用明细
        List<ContractMonthlyFee> refundableFees = getRefundableFees(termination.getContractId());
        result.put("refundableFees", refundableFees);

        return result;
    }

    @Override
    public Map<String, Long> getStatistics() {
        List<Map<String, Object>> rawData = terminationMapper.selectCountByStatus();
        Map<String, Long> statistics = new LinkedHashMap<String, Long>();
        statistics.put("DRAFT", 0L);
        statistics.put("PENDING", 0L);
        statistics.put("COMPLETED", 0L);
        statistics.put("CANCELLED", 0L);
        for (Map<String, Object> row : rawData) {
            String status = (String) row.get("status");
            Number count = (Number) row.get("count");
            if (status != null && count != null) {
                statistics.put(status, count.longValue());
            }
        }
        return statistics;
    }

    @Override
    public List<ContractTerminationVO> getTerminationPage(String keyword, String status,
                                                            Long merchantId, long offset, int size) {
        return terminationMapper.selectTerminationPage(keyword, status, null, merchantId, offset, size);
    }

    @Override
    public long getTerminationCount(String keyword, String status, Long merchantId) {
        return terminationMapper.selectTerminationCount(keyword, status, null, merchantId);
    }

    @Override
    public List<ContractTerminationVO> getByContractId(Long contractId) {
        return terminationMapper.selectByContractId(contractId);
    }

    // ==================== 审批回调业务逻辑 ====================

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void onRecruitmentConfirmed(Long terminationId) {
        ContractTermination termination = this.getById(terminationId);
        if (termination == null) {
            return;
        }
        log.info("【招商确认通过】退场: terminationNo={}", termination.getTerminationNo());

        // 1. 铺位 → PENDING_EXIT
        if (termination.getAssetId() != null) {
            assetShopService.updateShopStatus(termination.getAssetId(), "PENDING_EXIT");
            log.info("铺位已设为PENDING_EXIT, assetId={}", termination.getAssetId());
        }

        // 2. 合同 → TERMINATING
        merchantContractService.updateContractStatus(termination.getContractId(), "TERMINATING");
        log.info("合同已设为TERMINATING, contractId={}", termination.getContractId());

        // 3. 取消退场日之后的月度费用
        cancelFutureMonthlyFees(termination.getContractId(), termination.getExitDate());

        // 4. 取消退场日之后的收付计划
        cancelFuturePaymentPlans(termination.getContractId(), termination.getExitDate());

        // 5. 可退费用标记为 PENDING_REFUND
        markRefundableFees(termination.getContractId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void onTerminationApproved(Long terminationId) {
        ContractTermination termination = this.getById(terminationId);
        if (termination == null) {
            return;
        }
        log.info("【退场审批全部通过】terminationNo={}", termination.getTerminationNo());

        // 1. 铺位 → AVAILABLE
        if (termination.getAssetId() != null) {
            assetShopService.updateShopStatus(termination.getAssetId(), "AVAILABLE");
            log.info("铺位已设为AVAILABLE, assetId={}", termination.getAssetId());
        }

        // 2. 合同 → TERMINATED
        merchantContractService.updateContractStatus(termination.getContractId(), "TERMINATED");
        log.info("合同已设为TERMINATED, contractId={}", termination.getContractId());

        // 3. 关闭该铺位的所有活跃意向
        if (termination.getAssetId() != null) {
            List<MerchantIntention> intentions = intentionService.getIntentionsByAssetId(termination.getAssetId(), null);
            for (MerchantIntention intention : intentions) {
                if ("ACTIVE".equals(intention.getIntentionStatus())
                        || "CONVERTED".equals(intention.getIntentionStatus())) {
                    intentionService.updateIntentionStatus(intention.getId(), "CANCELLED");
                    log.info("已关闭意向, intentionId={}", intention.getId());
                }
            }
        }

        // 4. 关闭未完成的开业筹备记录
        closeRenovationRecords(termination.getContractId());

        // 5. 更新退场状态
        termination.setStatus("COMPLETED");
        termination.setApprovalStatus("APPROVED");
        this.updateById(termination);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void onTerminationRejected(Long terminationId) {
        ContractTermination termination = this.getById(terminationId);
        if (termination == null) {
            return;
        }
        log.info("【退场审批驳回】terminationNo={}", termination.getTerminationNo());

        MerchantContract contract = merchantContractService.getById(termination.getContractId());

        // 回退铺位状态（如果已变更）
        if (termination.getAssetId() != null && contract != null) {
            String currentContractStatus = contract.getContractStatus();
            if ("TERMINATING".equals(currentContractStatus)) {
                // 合同回退 ACTIVE
                LambdaUpdateWrapper<MerchantContract> wrapper = new LambdaUpdateWrapper<>();
                wrapper.eq(MerchantContract::getId, termination.getContractId())
                        .set(MerchantContract::getContractStatus, "ACTIVE");
                merchantContractService.update(wrapper);

                // 铺位回退 RENTED（或 OPERATING）
                assetShopService.updateShopStatus(termination.getAssetId(), "RENTED");
                log.info("已回退铺位和合同状态, assetId={}, contractId={}",
                        termination.getAssetId(), termination.getContractId());
            }
        }

        // 更新退场状态
        termination.setStatus("CANCELLED");
        termination.setApprovalStatus("REJECTED");
        this.updateById(termination);
    }

    // ==================== 私有方法 ====================

    /**
     * 计算并设置费用结算数据
     */
    private void calculateAndSetSettlement(ContractTermination termination, MerchantContract contract) {
        // 1. 应收未收
        BigDecimal outstanding = calculateOutstanding(contract.getId(), termination.getExitDate());
        termination.setTotalOutstanding(outstanding);

        // 2. 应退金额（押金 + 可退费用）
        BigDecimal refundable = calculateRefundable(contract);
        termination.setTotalRefundable(refundable);

        // 3. 净结算 = 应收 + 违约金 - 应退
        BigDecimal penalty = termination.getPenaltyAmount() != null ? termination.getPenaltyAmount() : BigDecimal.ZERO;
        BigDecimal net = outstanding.add(penalty).subtract(refundable);
        termination.setNetSettlement(net);
    }

    /**
     * 计算应收未收
     */
    private BigDecimal calculateOutstanding(Long contractId, LocalDate exitDate) {
        List<ContractPaymentPlan> plans = getUnpaidPlans(contractId, exitDate);
        BigDecimal total = BigDecimal.ZERO;
        for (ContractPaymentPlan plan : plans) {
            BigDecimal planAmt = plan.getPlanAmount() != null ? plan.getPlanAmount() : BigDecimal.ZERO;
            BigDecimal paidAmt = plan.getPaidAmount() != null ? plan.getPaidAmount() : BigDecimal.ZERO;
            total = total.add(planAmt.subtract(paidAmt));
        }
        return total;
    }

    /**
     * 查询退场日前的未付账单
     */
    private List<ContractPaymentPlan> getUnpaidPlans(Long contractId, LocalDate exitDate) {
        LambdaQueryWrapper<ContractPaymentPlan> query = new LambdaQueryWrapper<>();
        query.eq(ContractPaymentPlan::getContractId, contractId)
                .in(ContractPaymentPlan::getStatus, Arrays.asList("PENDING", "CONFIRMED", "PARTIAL", "OVERDUE"))
                .le(ContractPaymentPlan::getPeriodEnd, exitDate)
                .eq(ContractPaymentPlan::getDeleted, 0);
        return paymentPlanService.list(query);
    }

    /**
     * 计算应退金额
     */
    private BigDecimal calculateRefundable(MerchantContract contract) {
        BigDecimal total = BigDecimal.ZERO;

        // 1. 押金
        if (contract.getDepositAmount() != null) {
            total = total.add(contract.getDepositAmount());
        }

        // 2. 可退费用
        List<ContractMonthlyFee> refundableFees = getRefundableFees(contract.getId());
        for (ContractMonthlyFee fee : refundableFees) {
            if (fee.getActualAmount() != null) {
                total = total.add(fee.getActualAmount());
            }
        }

        return total;
    }

    /**
     * 查询可退费用
     */
    private List<ContractMonthlyFee> getRefundableFees(Long contractId) {
        LambdaQueryWrapper<ContractMonthlyFee> query = new LambdaQueryWrapper<>();
        query.eq(ContractMonthlyFee::getContractId, contractId)
                .eq(ContractMonthlyFee::getIsRefundable, 1)
                .eq(ContractMonthlyFee::getRefundStatus, "NONE")
                .eq(ContractMonthlyFee::getDeleted, 0);
        return monthlyFeeService.list(query);
    }

    /**
     * 取消退场日之后的月度费用
     */
    private void cancelFutureMonthlyFees(Long contractId, LocalDate exitDate) {
        LambdaUpdateWrapper<ContractMonthlyFee> wrapper = new LambdaUpdateWrapper<>();
        wrapper.eq(ContractMonthlyFee::getContractId, contractId)
                .gt(ContractMonthlyFee::getMonthStartDate, exitDate)
                .ne(ContractMonthlyFee::getStatus, "PAID")
                .eq(ContractMonthlyFee::getDeleted, 0)
                .set(ContractMonthlyFee::getStatus, "CANCELLED");
        monthlyFeeService.update(wrapper);
        log.info("已取消退场日({})之后的月度费用, contractId={}", exitDate, contractId);
    }

    /**
     * 取消退场日之后的收付计划
     */
    private void cancelFuturePaymentPlans(Long contractId, LocalDate exitDate) {
        LambdaUpdateWrapper<ContractPaymentPlan> wrapper = new LambdaUpdateWrapper<>();
        wrapper.eq(ContractPaymentPlan::getContractId, contractId)
                .gt(ContractPaymentPlan::getPeriodStart, exitDate)
                .ne(ContractPaymentPlan::getStatus, "PAID")
                .eq(ContractPaymentPlan::getDeleted, 0)
                .set(ContractPaymentPlan::getStatus, "CANCELLED");
        paymentPlanService.update(wrapper);
        log.info("已取消退场日({})之后的收付计划, contractId={}", exitDate, contractId);
    }

    /**
     * 标记可退费用为 PENDING_REFUND
     */
    private void markRefundableFees(Long contractId) {
        LambdaUpdateWrapper<ContractMonthlyFee> wrapper = new LambdaUpdateWrapper<>();
        wrapper.eq(ContractMonthlyFee::getContractId, contractId)
                .eq(ContractMonthlyFee::getIsRefundable, 1)
                .eq(ContractMonthlyFee::getRefundStatus, "NONE")
                .eq(ContractMonthlyFee::getDeleted, 0)
                .set(ContractMonthlyFee::getRefundStatus, "PENDING_REFUND");
        monthlyFeeService.update(wrapper);
        log.info("可退费用已标记为PENDING_REFUND, contractId={}", contractId);
    }

    /**
     * 关闭未完成的开业筹备记录
     */
    private void closeRenovationRecords(Long contractId) {
        try {
            LambdaQueryWrapper<MerchantRenovation> query = new LambdaQueryWrapper<>();
            query.eq(MerchantRenovation::getContractId, contractId)
                    .notIn(MerchantRenovation::getStatus,
                            Arrays.asList("OPENED", "CANCELLED"));
            List<MerchantRenovation> renovations = renovationService.list(query);
            for (MerchantRenovation r : renovations) {
                r.setStatus("CANCELLED");
                renovationService.updateById(r);
                log.info("已关闭筹备记录, renovationId={}", r.getId());
            }
        } catch (Exception e) {
            log.error("关闭筹备记录失败, contractId={}", contractId, e);
        }
    }

    /**
     * 生成退场编号 TC-YYYYMMDD-NNN
     */
    private String generateTerminationNo() {
        String dateStr = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        String prefix = "TC-" + dateStr + "-";
        String maxNo = terminationMapper.selectMaxTerminationNoByDate(prefix);
        int seq = 1;
        if (maxNo != null && maxNo.length() > prefix.length()) {
            try {
                seq = Integer.parseInt(maxNo.substring(prefix.length())) + 1;
            } catch (NumberFormatException e) {
                // ignore
            }
        }
        return prefix + String.format("%03d", seq);
    }

    private Long getMerchantIdFromTermination(ContractTermination termination) {
        if (termination == null || termination.getContractId() == null) {
            return null;
        }
        try {
            MerchantContract contract = merchantContractService.getById(termination.getContractId());
            if (contract != null) {
                return contract.getMerchantId();
            }
        } catch (Exception e) {
            log.warn("获取退场商户ID失败: terminationId={}, contractId={}, error={}",
                    termination.getId(), termination.getContractId(), e.getMessage());
        }
        return null;
    }
}
