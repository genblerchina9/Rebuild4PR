package com.mallmanagesystem.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.mallmanagesystem.common.BusinessException;
import com.mallmanagesystem.dto.*;
import com.mallmanagesystem.entity.*;
import com.mallmanagesystem.mapper.*;
import com.mallmanagesystem.notification.NotificationHelper;
import com.mallmanagesystem.service.*;
import com.mallmanagesystem.util.DataScopeHelper;
import com.mallmanagesystem.util.SecurityUtils;
import com.mallmanagesystem.vo.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

import com.mallmanagesystem.entity.BaseFeeItem;
import com.mallmanagesystem.entity.ContractFeeItem;
import com.mallmanagesystem.service.IBaseFeeItemService;
import com.mallmanagesystem.service.IContractFeeItemService;

/**
 * 保证金服务实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MerchantDepositServiceImpl extends ServiceImpl<MerchantDepositMapper, MerchantDeposit>
        implements IMerchantDepositService {

    private final MerchantDepositRecordMapper recordMapper;
    private final MerchantDepositVoucherMapper voucherMapper;
    private final MerchantDepositMapper depositMapper;
    private final IMerchantInfoService merchantService;
    private final IMerchantContractService contractService;
    private final IContractPaymentPlanService planService;
    private final NotificationHelper notificationHelper;
    private final IBaseFeeItemService baseFeeItemService;
    private final IContractFeeItemService contractFeeItemService;
    private final DataScopeHelper dataScopeHelper;

    @Override
    public Page<DepositVO> getPage(Page<MerchantDeposit> page, Long merchantId, String depositType,
                                   String status, String sourceType, String dateStart, String dateEnd) {
        LambdaQueryWrapper<MerchantDeposit> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(MerchantDeposit::getDeleted, 0);
        if (merchantId != null) {
            wrapper.eq(MerchantDeposit::getMerchantId, merchantId);
        }
        if (depositType != null && !depositType.isEmpty()) {
            wrapper.eq(MerchantDeposit::getDepositType, depositType);
        }
        if (status != null && !status.isEmpty()) {
            wrapper.eq(MerchantDeposit::getStatus, status);
        }
        if (sourceType != null && !sourceType.isEmpty()) {
            wrapper.eq(MerchantDeposit::getSourceType, sourceType);
        }
        if (dateStart != null && !dateStart.isEmpty()) {
            wrapper.ge(MerchantDeposit::getCreateTime, LocalDate.parse(dateStart).atStartOfDay());
        }
        if (dateEnd != null && !dateEnd.isEmpty()) {
            wrapper.le(MerchantDeposit::getCreateTime, LocalDate.parse(dateEnd).plusDays(1).atStartOfDay());
        }
        wrapper.orderByDesc(MerchantDeposit::getCreateTime);
        dataScopeHelper.applyTo(wrapper);

        Page<MerchantDeposit> result = this.page(page, wrapper);

        Page<DepositVO> voPage = new Page<>(result.getCurrent(), result.getSize(), result.getTotal());
        voPage.setRecords(result.getRecords().stream().map(this::toVO).collect(Collectors.toList()));
        return voPage;
    }

    @Override
    public DepositVO getDetail(Long id) {
        MerchantDeposit deposit = this.getById(id);
        if (deposit == null || deposit.getDeleted() == 1) {
            throw BusinessException.notFound("保证金不存在");
        }
        DepositVO vo = toVO(deposit);
        vo.setRecords(getTimeline(id));
        return vo;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public MerchantDeposit create(DepositCreateDTO dto) {
        // 获取商户名称
        MerchantInfo merchant = merchantService.getById(dto.getMerchantId());
        if (merchant == null) {
            throw BusinessException.notFound("商户不存在");
        }

        // 获取合同信息
        String contractNo = null;
        if (dto.getContractId() != null) {
            MerchantContract contract = contractService.getById(dto.getContractId());
            if (contract != null) {
                contractNo = contract.getContractNo();
            }
        }

        MerchantDeposit deposit = new MerchantDeposit();
        deposit.setDepositNo(generateDepositNo());
        deposit.setMerchantId(dto.getMerchantId());
        deposit.setMerchantName(merchant.getMerchantName());
        deposit.setContractId(dto.getContractId());
        deposit.setContractNo(contractNo);
        deposit.setDepositType(dto.getDepositType());
        deposit.setFeeItemId(dto.getFeeItemId());
        // 如果传了 feeItemId，尝试获取费用项目名称
        if (dto.getFeeItemId() != null) {
            BaseFeeItem feeItem = baseFeeItemService.getFeeItemById(dto.getFeeItemId());
            if (feeItem != null) {
                deposit.setFeeItemName(feeItem.getItemName());
            }
        }
        deposit.setSourceType(dto.getSourceType());
        deposit.setSourceId(dto.getSourceId());
        deposit.setSourceNo(dto.getSourceNo());
        deposit.setTotalAmount(dto.getTotalAmount());
        deposit.setDeductedAmount(BigDecimal.ZERO);
        deposit.setRefundedAmount(BigDecimal.ZERO);
        deposit.setBalance(dto.getTotalAmount());
        deposit.setStatus(MerchantDeposit.STATUS_PENDING);
        deposit.setIsIntention(dto.getIsIntention() != null ? dto.getIsIntention() : 0);
        deposit.setIntentionId(dto.getIntentionId());
        deposit.setConvertedToContract(0);
        deposit.setRemark(dto.getRemark());

        this.save(deposit);
        log.info("创建保证金成功, depositNo={}, merchantId={}, amount={}",
                deposit.getDepositNo(), dto.getMerchantId(), dto.getTotalAmount());
        return deposit;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public MerchantDeposit update(Long id, DepositCreateDTO dto) {
        MerchantDeposit deposit = this.getById(id);
        if (deposit == null || deposit.getDeleted() == 1) {
            throw BusinessException.notFound("保证金不存在");
        }
        if (!MerchantDeposit.STATUS_PENDING.equals(deposit.getStatus())) {
            throw BusinessException.badRequest("只有待收状态的保证金才能编辑");
        }

        // 获取商户名称
        MerchantInfo merchant = merchantService.getById(dto.getMerchantId());
        if (merchant == null) {
            throw BusinessException.notFound("商户不存在");
        }

        // 获取合同信息
        String contractNo = null;
        if (dto.getContractId() != null) {
            MerchantContract contract = contractService.getById(dto.getContractId());
            if (contract != null) {
                contractNo = contract.getContractNo();
            }
        }

        // 更新字段
        deposit.setMerchantId(dto.getMerchantId());
        deposit.setMerchantName(merchant.getMerchantName());
        deposit.setContractId(dto.getContractId());
        deposit.setContractNo(contractNo);
        deposit.setDepositType(dto.getDepositType());
        deposit.setFeeItemId(dto.getFeeItemId());
        // 如果传了 feeItemId，尝试获取费用项目名称
        if (dto.getFeeItemId() != null) {
            BaseFeeItem feeItem = baseFeeItemService.getFeeItemById(dto.getFeeItemId());
            if (feeItem != null) {
                deposit.setFeeItemName(feeItem.getItemName());
            }
        }
        deposit.setSourceType(dto.getSourceType());
        deposit.setSourceId(dto.getSourceId());
        deposit.setSourceNo(dto.getSourceNo());
        deposit.setTotalAmount(dto.getTotalAmount());
        deposit.setBalance(dto.getTotalAmount()); // 待收状态余额=总额
        deposit.setIsIntention(dto.getIsIntention() != null ? dto.getIsIntention() : 0);
        deposit.setIntentionId(dto.getIntentionId());
        deposit.setRemark(dto.getRemark());

        this.updateById(deposit);
        log.info("更新保证金成功, depositNo={}, merchantId={}, amount={}",
                deposit.getDepositNo(), dto.getMerchantId(), dto.getTotalAmount());
        return deposit;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteById(Long id) {
        MerchantDeposit deposit = this.getById(id);
        if (deposit == null || deposit.getDeleted() == 1) {
            throw BusinessException.notFound("保证金不存在");
        }
        if (!MerchantDeposit.STATUS_PENDING.equals(deposit.getStatus())) {
            throw BusinessException.badRequest("只有待收状态的保证金才能删除");
        }

        // 软删除
        deposit.setDeleted(1);
        this.updateById(deposit);
        log.info("删除保证金成功, depositNo={}", deposit.getDepositNo());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public MerchantDeposit receive(DepositReceiveDTO dto) {
        MerchantDeposit deposit = this.getById(dto.getDepositId());
        if (deposit == null || deposit.getDeleted() == 1) {
            throw BusinessException.notFound("保证金不存在");
        }
        if (!MerchantDeposit.STATUS_PENDING.equals(deposit.getStatus())) {
            throw BusinessException.badRequest("只有待收状态的保证金才能收款确认");
        }

        String username = SecurityUtils.getCurrentUsername();
        LocalDateTime now = LocalDateTime.now();

        // 更新保证金状态
        deposit.setStatus(MerchantDeposit.STATUS_COLLECTED);
        deposit.setReceiveDate(dto.getReceiveDate() != null ? LocalDate.parse(dto.getReceiveDate()) : LocalDate.now());
        deposit.setReceiveMethod(dto.getReceiveMethod());
        deposit.setReceiveVoucher(dto.getReceiveVoucher());
        deposit.setReceiveBy(username);
        deposit.setReceiptNo(generateReceiptNo());
        this.updateById(deposit);

        // 创建收缴记录
        MerchantDepositRecord record = new MerchantDepositRecord();
        record.setRecordNo(generateRecordNo("REC"));
        record.setDepositId(deposit.getId());
        record.setDepositNo(deposit.getDepositNo());
        record.setMerchantId(deposit.getMerchantId());
        record.setMerchantName(deposit.getMerchantName());
        record.setRecordType(MerchantDepositRecord.RECORD_TYPE_RECEIVE);
        record.setAmount(dto.getAmount() != null ? dto.getAmount() : deposit.getTotalAmount());
        record.setBalanceBefore(BigDecimal.ZERO);
        record.setBalanceAfter(deposit.getBalance());
        record.setReason(dto.getRemark());
        record.setNeedApproval(0);
        record.setExecuteStatus(MerchantDepositRecord.EXECUTE_EXECUTED);
        record.setExecuteBy(username);
        record.setExecuteTime(now);
        recordMapper.insert(record);

        log.info("保证金收款确认成功, depositNo={}, amount={}", deposit.getDepositNo(), deposit.getTotalAmount());
        return deposit;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public DepositRecordVO deduct(DepositDeductDTO dto) {
        MerchantDeposit deposit = this.getById(dto.getDepositId());
        if (deposit == null || deposit.getDeleted() == 1) {
            throw BusinessException.notFound("保证金不存在");
        }
        if (!MerchantDeposit.STATUS_COLLECTED.equals(deposit.getStatus()) &&
            !MerchantDeposit.STATUS_DEDUCTING.equals(deposit.getStatus())) {
            throw BusinessException.badRequest("只有已收状态的保证金才能发起扣款");
        }
        if (dto.getAmount().compareTo(deposit.getBalance()) > 0) {
            throw BusinessException.badRequest("扣款金额不能超过可用余额");
        }

        String username = SecurityUtils.getCurrentUsername();
        LocalDateTime now = LocalDateTime.now();

        // 创建扣款记录
        MerchantDepositRecord record = new MerchantDepositRecord();
        record.setRecordNo(generateRecordNo("DED"));
        record.setDepositId(deposit.getId());
        record.setDepositNo(deposit.getDepositNo());
        record.setMerchantId(deposit.getMerchantId());
        record.setMerchantName(deposit.getMerchantName());
        record.setRecordType(MerchantDepositRecord.RECORD_TYPE_DEDUCT);
        record.setAmount(dto.getAmount());
        record.setBalanceBefore(deposit.getBalance());
        record.setBalanceAfter(deposit.getBalance().subtract(dto.getAmount()));
        record.setReasonType(dto.getReasonType());
        record.setReason(dto.getReason());
        record.setRelatedType(dto.getRelatedBillId() != null ? "BILL" : null);
        record.setRelatedId(dto.getRelatedBillId());
        record.setRelatedNo(dto.getRelatedBillNo());
        record.setNeedApproval(1);
        record.setApprovalStatus(MerchantDepositRecord.APPROVAL_PENDING);
        record.setApplyBy(username);
        record.setApplyTime(now);
        record.setExecuteStatus(MerchantDepositRecord.EXECUTE_PENDING);
        recordMapper.insert(record);

        // 保存凭证
        if (dto.getVouchers() != null && !dto.getVouchers().isEmpty()) {
            saveVouchers(record.getId(), dto.getVouchers());
        }

        // 更新保证金状态为扣款中
        deposit.setStatus(MerchantDeposit.STATUS_DEDUCTING);
        this.updateById(deposit);

        // 发送通知给财务
        notificationHelper.notify("DEPOSIT_DEDUCT_PENDING", deposit.getId(), deposit.getDepositNo());

        log.info("发起保证金扣款, depositNo={}, amount={}, reason={}",
                deposit.getDepositNo(), dto.getAmount(), dto.getReasonType());
        return toRecordVO(record);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public DepositRecordVO refund(DepositRefundDTO dto) {
        MerchantDeposit deposit = this.getById(dto.getDepositId());
        if (deposit == null || deposit.getDeleted() == 1) {
            throw BusinessException.notFound("保证金不存在");
        }
        if (!MerchantDeposit.STATUS_COLLECTED.equals(deposit.getStatus()) &&
            !MerchantDeposit.STATUS_DEDUCTING.equals(deposit.getStatus())) {
            throw BusinessException.badRequest("只有已收状态的保证金才能发起退款");
        }
        if (dto.getAmount().compareTo(deposit.getBalance()) > 0) {
            throw BusinessException.badRequest("退款金额不能超过可用余额");
        }

        // 校验欠费
        ArrearsCheckVO arrears = checkArrears(deposit.getMerchantId());
        if (arrears.getHasArrears() && arrears.getTotalArrears().compareTo(BigDecimal.ZERO) > 0) {
            throw BusinessException.badRequest("商户存在欠费 ¥" + arrears.getTotalArrears() + "，请先处理欠费");
        }

        String username = SecurityUtils.getCurrentUsername();
        LocalDateTime now = LocalDateTime.now();

        // 创建退款记录
        MerchantDepositRecord record = new MerchantDepositRecord();
        record.setRecordNo(generateRecordNo("REF"));
        record.setDepositId(deposit.getId());
        record.setDepositNo(deposit.getDepositNo());
        record.setMerchantId(deposit.getMerchantId());
        record.setMerchantName(deposit.getMerchantName());
        record.setRecordType(MerchantDepositRecord.RECORD_TYPE_REFUND);
        record.setAmount(dto.getAmount());
        record.setBalanceBefore(deposit.getBalance());
        record.setBalanceAfter(deposit.getBalance().subtract(dto.getAmount()));
        record.setReasonType(dto.getReasonType() != null ? dto.getReasonType() : MerchantDepositRecord.REASON_NORMAL);
        record.setReason(dto.getReason());
        record.setNeedApproval(1);
        record.setApprovalStatus(MerchantDepositRecord.APPROVAL_PENDING);
        record.setApplyBy(username);
        record.setApplyTime(now);
        record.setExecuteStatus(MerchantDepositRecord.EXECUTE_PENDING);
        recordMapper.insert(record);

        // 保存凭证
        if (dto.getVouchers() != null && !dto.getVouchers().isEmpty()) {
            saveVouchers(record.getId(), dto.getVouchers());
        }

        // 更新保证金状态为退款中
        deposit.setStatus(MerchantDeposit.STATUS_REFUNDING);
        this.updateById(deposit);

        // 发送通知给财务
        notificationHelper.notify("DEPOSIT_REFUND_PENDING", deposit.getId(), deposit.getDepositNo());

        log.info("发起保证金退款, depositNo={}, amount={}", deposit.getDepositNo(), dto.getAmount());
        return toRecordVO(record);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public DepositRecordVO offsetApply(DepositOffsetDTO dto) {
        MerchantDeposit deposit = this.getById(dto.getDepositId());
        if (deposit == null || deposit.getDeleted() == 1) {
            throw BusinessException.notFound("保证金不存在");
        }
        if (!MerchantDeposit.STATUS_COLLECTED.equals(deposit.getStatus())) {
            throw BusinessException.badRequest("只有已收状态的保证金才能申请抵扣");
        }
        if (dto.getAmount().compareTo(deposit.getBalance()) > 0) {
            throw BusinessException.badRequest("抵扣金额不能超过可用余额");
        }

        String username = SecurityUtils.getCurrentUsername();
        LocalDateTime now = LocalDateTime.now();

        // 创建抵扣申请记录
        MerchantDepositRecord record = new MerchantDepositRecord();
        record.setRecordNo(generateRecordNo("OFF"));
        record.setDepositId(deposit.getId());
        record.setDepositNo(deposit.getDepositNo());
        record.setMerchantId(deposit.getMerchantId());
        record.setMerchantName(deposit.getMerchantName());
        record.setRecordType(MerchantDepositRecord.RECORD_TYPE_OFFSET);
        record.setAmount(dto.getAmount());
        record.setBalanceBefore(deposit.getBalance());
        record.setBalanceAfter(deposit.getBalance().subtract(dto.getAmount()));
        record.setReasonType(MerchantDepositRecord.REASON_ARREARS);
        record.setReason(dto.getReason());
        record.setNeedApproval(1);
        record.setApprovalStatus(MerchantDepositRecord.APPROVAL_PENDING);
        record.setApplyBy(username);
        record.setApplyTime(now);
        record.setExecuteStatus(MerchantDepositRecord.EXECUTE_PENDING);
        recordMapper.insert(record);

        log.info("商户申请保证金抵扣, depositNo={}, amount={}", deposit.getDepositNo(), dto.getAmount());
        return toRecordVO(record);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public MerchantDeposit convert(DepositConvertDTO dto) {
        MerchantDeposit deposit = this.getById(dto.getDepositId());
        if (deposit == null || deposit.getDeleted() == 1) {
            throw BusinessException.notFound("保证金不存在");
        }
        if (deposit.getIsIntention() != 1) {
            throw BusinessException.badRequest("只有意向金才能转换");
        }
        if (deposit.getConvertedToContract() == 1) {
            throw BusinessException.badRequest("该意向金已转换");
        }

        MerchantContract contract = contractService.getById(dto.getContractId());
        if (contract == null) {
            throw BusinessException.notFound("目标合同不存在");
        }

        // 创建新的正式保证金
        DepositCreateDTO createDTO = new DepositCreateDTO();
        createDTO.setMerchantId(deposit.getMerchantId());
        createDTO.setContractId(dto.getContractId());
        createDTO.setDepositType(dto.getTargetDepositType() != null ? dto.getTargetDepositType() : MerchantDeposit.TYPE_RENT_DEPOSIT);
        createDTO.setSourceType(MerchantDeposit.SOURCE_CONTRACT);
        createDTO.setSourceId(dto.getContractId());
        createDTO.setSourceNo(contract.getContractNo());
        createDTO.setTotalAmount(deposit.getBalance());
        createDTO.setIsIntention(0);

        MerchantDeposit newDeposit = create(createDTO);

        // 更新原意向金状态
        deposit.setConvertedToContract(1);
        deposit.setConvertedDepositId(newDeposit.getId());
        deposit.setStatus(MerchantDeposit.STATUS_CLOSED);
        this.updateById(deposit);

        // 创建转换记录
        MerchantDepositRecord record = new MerchantDepositRecord();
        record.setRecordNo(generateRecordNo("CNV"));
        record.setDepositId(deposit.getId());
        record.setDepositNo(deposit.getDepositNo());
        record.setMerchantId(deposit.getMerchantId());
        record.setMerchantName(deposit.getMerchantName());
        record.setRecordType(MerchantDepositRecord.RECORD_TYPE_CONVERT);
        record.setAmount(deposit.getBalance());
        record.setBalanceBefore(deposit.getBalance());
        record.setBalanceAfter(BigDecimal.ZERO);
        record.setReason("转换为正式合同保证金：" + contract.getContractNo());
        record.setNeedApproval(0);
        record.setExecuteStatus(MerchantDepositRecord.EXECUTE_EXECUTED);
        record.setExecuteBy(SecurityUtils.getCurrentUsername());
        record.setExecuteTime(LocalDateTime.now());
        recordMapper.insert(record);

        log.info("意向金转换成功, oldDepositNo={}, newDepositNo={}, contractNo={}",
                deposit.getDepositNo(), newDeposit.getDepositNo(), contract.getContractNo());
        return newDeposit;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void approve(DepositApprovalDTO dto) {
        MerchantDepositRecord record = recordMapper.selectById(dto.getRecordId());
        if (record == null || record.getDeleted() == 1) {
            throw BusinessException.notFound("记录不存在");
        }
        if (!MerchantDepositRecord.APPROVAL_PENDING.equals(record.getApprovalStatus())) {
            throw BusinessException.badRequest("只有待审批状态的记录才能审批");
        }

        String username = SecurityUtils.getCurrentUsername();
        LocalDateTime now = LocalDateTime.now();

        record.setApprovalStatus(MerchantDepositRecord.APPROVAL_APPROVED);
        record.setApproveBy(username);
        record.setApproveTime(now);
        record.setApproveRemark(dto.getRemark());
        recordMapper.updateById(record);

        log.info("保证金操作审批通过, recordNo={}", record.getRecordNo());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void reject(DepositApprovalDTO dto) {
        MerchantDepositRecord record = recordMapper.selectById(dto.getRecordId());
        if (record == null || record.getDeleted() == 1) {
            throw BusinessException.notFound("记录不存在");
        }
        if (!MerchantDepositRecord.APPROVAL_PENDING.equals(record.getApprovalStatus())) {
            throw BusinessException.badRequest("只有待审批状态的记录才能驳回");
        }

        MerchantDeposit deposit = this.getById(record.getDepositId());
        String username = SecurityUtils.getCurrentUsername();
        LocalDateTime now = LocalDateTime.now();

        record.setApprovalStatus(MerchantDepositRecord.APPROVAL_REJECTED);
        record.setApproveBy(username);
        record.setApproveTime(now);
        record.setApproveRemark(dto.getRemark());
        record.setExecuteStatus(MerchantDepositRecord.EXECUTE_CANCELLED);
        recordMapper.updateById(record);

        // 恢复保证金状态
        if (deposit != null) {
            // 检查是否还有其他进行中的操作
            long pendingCount = recordMapper.selectCount(
                new LambdaQueryWrapper<MerchantDepositRecord>()
                    .eq(MerchantDepositRecord::getDepositId, deposit.getId())
                    .eq(MerchantDepositRecord::getApprovalStatus, MerchantDepositRecord.APPROVAL_PENDING)
                    .eq(MerchantDepositRecord::getDeleted, 0)
            );
            if (pendingCount == 0 && MerchantDeposit.STATUS_DEDUCTING.equals(deposit.getStatus())) {
                deposit.setStatus(MerchantDeposit.STATUS_COLLECTED);
                this.updateById(deposit);
            } else if (pendingCount == 0 && MerchantDeposit.STATUS_REFUNDING.equals(deposit.getStatus())) {
                deposit.setStatus(MerchantDeposit.STATUS_COLLECTED);
                this.updateById(deposit);
            }
        }

        log.info("保证金操作审批驳回, recordNo={}", record.getRecordNo());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void execute(DepositExecuteDTO dto) {
        MerchantDepositRecord record = recordMapper.selectById(dto.getRecordId());
        if (record == null || record.getDeleted() == 1) {
            throw BusinessException.notFound("记录不存在");
        }
        if (!MerchantDepositRecord.APPROVAL_APPROVED.equals(record.getApprovalStatus())) {
            throw BusinessException.badRequest("只有审批通过的记录才能执行");
        }
        if (!MerchantDepositRecord.EXECUTE_PENDING.equals(record.getExecuteStatus())) {
            throw BusinessException.badRequest("只有待执行状态的记录才能执行");
        }

        MerchantDeposit deposit = this.getById(record.getDepositId());
        if (deposit == null) {
            throw BusinessException.notFound("保证金不存在");
        }

        String username = SecurityUtils.getCurrentUsername();
        LocalDateTime now = LocalDateTime.now();

        // 更新保证金余额和状态
        deposit.setDeductedAmount(deposit.getDeductedAmount().add(
            MerchantDepositRecord.RECORD_TYPE_DEDUCT.equals(record.getRecordType()) ||
            MerchantDepositRecord.RECORD_TYPE_OFFSET.equals(record.getRecordType()) ? record.getAmount() : BigDecimal.ZERO
        ));
        deposit.setRefundedAmount(deposit.getRefundedAmount().add(
            MerchantDepositRecord.RECORD_TYPE_REFUND.equals(record.getRecordType()) ? record.getAmount() : BigDecimal.ZERO
        ));
        deposit.setBalance(record.getBalanceAfter());

        // 判断新状态
        if (deposit.getBalance().compareTo(BigDecimal.ZERO) == 0) {
            if (MerchantDepositRecord.RECORD_TYPE_REFUND.equals(record.getRecordType())) {
                deposit.setStatus(MerchantDeposit.STATUS_REFUNDED);
            } else {
                deposit.setStatus(MerchantDeposit.STATUS_CLOSED);
            }
        } else {
            // 检查是否还有其他进行中的操作
            long pendingCount = recordMapper.selectCount(
                new LambdaQueryWrapper<MerchantDepositRecord>()
                    .eq(MerchantDepositRecord::getDepositId, deposit.getId())
                    .eq(MerchantDepositRecord::getApprovalStatus, MerchantDepositRecord.APPROVAL_PENDING)
                    .eq(MerchantDepositRecord::getDeleted, 0)
                    .ne(MerchantDepositRecord::getId, record.getId())
            );
            deposit.setStatus(pendingCount > 0 ? deposit.getStatus() : MerchantDeposit.STATUS_COLLECTED);
        }
        this.updateById(deposit);

        // 更新记录执行状态
        record.setExecuteStatus(MerchantDepositRecord.EXECUTE_EXECUTED);
        record.setExecuteBy(username);
        record.setExecuteTime(now);
        record.setExecuteVoucher(dto.getExecuteVoucher());
        record.setExecuteRemark(dto.getRemark());
        recordMapper.updateById(record);

        // 如果是抵扣操作，更新账单
        if (MerchantDepositRecord.RECORD_TYPE_OFFSET.equals(record.getRecordType()) ||
            (MerchantDepositRecord.RECORD_TYPE_DEDUCT.equals(record.getRecordType()) &&
             "BILL".equals(record.getRelatedType()) && record.getRelatedId() != null)) {
            // 调用账单服务更新收款
            planService.registerPayment(record.getRelatedId(), record.getAmount(), BigDecimal.ZERO);
        }

        // 发送通知给商户
        if (MerchantDepositRecord.RECORD_TYPE_REFUND.equals(record.getRecordType())) {
            notificationHelper.notifyUsers("DEPOSIT_REFUND_COMPLETED",
                Collections.singletonList(deposit.getMerchantId()), deposit.getId(), deposit.getDepositNo());
        }

        log.info("保证金操作执行完成, recordNo={}, depositNo={}", record.getRecordNo(), deposit.getDepositNo());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void cancelRecord(Long recordId, String remark) {
        MerchantDepositRecord record = recordMapper.selectById(recordId);
        if (record == null || record.getDeleted() == 1) {
            throw BusinessException.notFound("记录不存在");
        }
        if (!MerchantDepositRecord.EXECUTE_PENDING.equals(record.getExecuteStatus())) {
            throw BusinessException.badRequest("只有待执行状态的记录才能取消");
        }

        MerchantDeposit deposit = this.getById(record.getDepositId());
        String username = SecurityUtils.getCurrentUsername();

        record.setExecuteStatus(MerchantDepositRecord.EXECUTE_CANCELLED);
        record.setExecuteBy(username);
        record.setExecuteTime(LocalDateTime.now());
        record.setExecuteRemark(remark);
        recordMapper.updateById(record);

        // 恢复保证金状态
        if (deposit != null) {
            long pendingCount = recordMapper.selectCount(
                new LambdaQueryWrapper<MerchantDepositRecord>()
                    .eq(MerchantDepositRecord::getDepositId, deposit.getId())
                    .eq(MerchantDepositRecord::getApprovalStatus, MerchantDepositRecord.APPROVAL_PENDING)
                    .eq(MerchantDepositRecord::getDeleted, 0)
            );
            if (pendingCount == 0) {
                deposit.setStatus(MerchantDeposit.STATUS_COLLECTED);
                this.updateById(deposit);
            }
        }

        log.info("保证金操作已取消, recordNo={}", record.getRecordNo());
    }

    @Override
    public List<DepositRecordVO> getRecords(Long depositId) {
        List<MerchantDepositRecord> records = recordMapper.selectList(
            new LambdaQueryWrapper<MerchantDepositRecord>()
                .eq(MerchantDepositRecord::getDepositId, depositId)
                .eq(MerchantDepositRecord::getDeleted, 0)
                .orderByDesc(MerchantDepositRecord::getCreateTime)
        );
        return records.stream().map(this::toRecordVO).collect(Collectors.toList());
    }

    @Override
    public List<DepositRecordVO> getTimeline(Long depositId) {
        List<DepositRecordVO> records = getRecords(depositId);
        // 加载凭证
        for (DepositRecordVO vo : records) {
            List<MerchantDepositVoucher> vouchers = voucherMapper.selectList(
                new LambdaQueryWrapper<MerchantDepositVoucher>()
                    .eq(MerchantDepositVoucher::getRecordId, vo.getId())
                    .eq(MerchantDepositVoucher::getDeleted, 0)
            );
            vo.setVouchers(vouchers.stream().map(this::toVoucherVO).collect(Collectors.toList()));
        }
        return records;
    }

    @Override
    public DepositSummaryVO getSummary() {
        List<Map<String, Object>> statusData = depositMapper.selectStatusSummary();

        DepositSummaryVO summary = new DepositSummaryVO();
        List<DepositSummaryVO.StatusSummary> statusList = new ArrayList<>();

        BigDecimal totalAmount = BigDecimal.ZERO;
        BigDecimal totalDeducted = BigDecimal.ZERO;
        BigDecimal totalRefunded = BigDecimal.ZERO;
        BigDecimal totalBalance = BigDecimal.ZERO;
        int totalCount = 0;

        for (Map<String, Object> data : statusData) {
            DepositSummaryVO.StatusSummary ss = new DepositSummaryVO.StatusSummary();
            ss.setStatus((String) data.get("status"));
            ss.setStatusName(getStatusName((String) data.get("status")));
            ss.setCount(((Number) data.get("count")).intValue());
            ss.setTotalAmount((BigDecimal) data.get("totalAmount"));
            ss.setDeductedAmount((BigDecimal) data.get("deductedAmount"));
            ss.setRefundedAmount((BigDecimal) data.get("refundedAmount"));
            ss.setBalance(ss.getTotalAmount().subtract(ss.getDeductedAmount()).subtract(ss.getRefundedAmount()));
            statusList.add(ss);

            totalCount += ss.getCount();
            totalAmount = totalAmount.add(ss.getTotalAmount() != null ? ss.getTotalAmount() : BigDecimal.ZERO);
            totalDeducted = totalDeducted.add(ss.getDeductedAmount() != null ? ss.getDeductedAmount() : BigDecimal.ZERO);
            totalRefunded = totalRefunded.add(ss.getRefundedAmount() != null ? ss.getRefundedAmount() : BigDecimal.ZERO);
            totalBalance = totalBalance.add(ss.getBalance() != null ? ss.getBalance() : BigDecimal.ZERO);
        }

        summary.setStatusSummary(statusList);

        DepositSummaryVO.TotalSummary total = new DepositSummaryVO.TotalSummary();
        total.setTotalCount(totalCount);
        total.setTotalAmount(totalAmount);
        total.setTotalDeducted(totalDeducted);
        total.setTotalRefunded(totalRefunded);
        total.setTotalBalance(totalBalance);
        summary.setTotal(total);

        return summary;
    }

    @Override
    public ArrearsCheckVO checkArrears(Long merchantId) {
        ArrearsCheckVO result = new ArrearsCheckVO();
        result.setHasArrears(false);
        result.setTotalArrears(BigDecimal.ZERO);
        result.setBills(new ArrayList<>());

        // 先获取商户的所有合同ID
        List<MerchantContract> contracts = contractService.list(
            new LambdaQueryWrapper<MerchantContract>()
                .eq(MerchantContract::getMerchantId, merchantId)
                .eq(MerchantContract::getDeleted, 0)
                .select(MerchantContract::getId)
        );

        if (contracts == null || contracts.isEmpty()) {
            return result;
        }

        List<Long> contractIds = contracts.stream()
            .map(MerchantContract::getId)
            .collect(Collectors.toList());

        // 查询商户所有未结清账单
        List<ContractPaymentPlan> unpaidBills = planService.list(
            new LambdaQueryWrapper<ContractPaymentPlan>()
                .in(ContractPaymentPlan::getContractId, contractIds)
                .eq(ContractPaymentPlan::getDeleted, 0)
                .isNotNull(ContractPaymentPlan::getBillNo)
                .apply("plan_amount > paid_amount")
        );

        if (unpaidBills != null && !unpaidBills.isEmpty()) {
            BigDecimal totalArrears = BigDecimal.ZERO;
            List<ArrearsCheckVO.ArrearsBill> billList = new ArrayList<>();

            for (ContractPaymentPlan bill : unpaidBills) {
                BigDecimal arrears = bill.getPlanAmount().subtract(
                    bill.getPaidAmount() != null ? bill.getPaidAmount() : BigDecimal.ZERO
                );
                if (arrears.compareTo(BigDecimal.ZERO) > 0) {
                    ArrearsCheckVO.ArrearsBill ab = new ArrearsCheckVO.ArrearsBill();
                    ab.setBillId(bill.getId());
                    ab.setBillNo(bill.getBillNo());
                    ab.setPeriodName(formatPeriod(bill.getPeriodStart(), bill.getPeriodEnd()));
                    ab.setAmount(bill.getPlanAmount());
                    ab.setPaidAmount(bill.getPaidAmount() != null ? bill.getPaidAmount() : BigDecimal.ZERO);
                    ab.setArrearsAmount(arrears);
                    billList.add(ab);
                    totalArrears = totalArrears.add(arrears);
                }
            }

            result.setHasArrears(totalArrears.compareTo(BigDecimal.ZERO) > 0);
            result.setTotalArrears(totalArrears);
            result.setBills(billList);
        }

        return result;
    }

    @Override
    public List<MerchantDeposit> getByContractId(Long contractId) {
        return this.list(
            new LambdaQueryWrapper<MerchantDeposit>()
                .eq(MerchantDeposit::getContractId, contractId)
                .eq(MerchantDeposit::getDeleted, 0)
        );
    }

    @Override
    public MerchantDeposit getByIntentionId(Long intentionId) {
        return this.getOne(
            new LambdaQueryWrapper<MerchantDeposit>()
                .eq(MerchantDeposit::getIntentionId, intentionId)
                .eq(MerchantDeposit::getIsIntention, 1)
                .eq(MerchantDeposit::getDeleted, 0)
        );
    }

    @Override
    public String generateDepositNo() {
        String prefix = "DEP" + LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMM"));
        return generateSeqNo(prefix);
    }

    @Override
    public String generateReceiptNo() {
        String prefix = "RCP" + LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMM"));
        return generateSeqNo(prefix);
    }

    @Override
    public void autoGenerateFromContract(Long contractId, String contractNo, Long merchantId, String merchantName) {
        if (contractId == null) {
            return;
        }
        // 获取合同下所有费用项目
        List<ContractFeeItem> contractFeeItems = contractFeeItemService.getByContractId(contractId);
        if (contractFeeItems == null || contractFeeItems.isEmpty()) {
            log.info("合同无费用项目，不生成保证金, contractId={}", contractId);
            return;
        }

        // 获取所有 DEPOSIT 和 INTENTION 类型的费用项目定义
        List<BaseFeeItem> depositFeeItems = baseFeeItemService.getFeeItemsByCategory("DEPOSIT");
        List<BaseFeeItem> intentionFeeItems = baseFeeItemService.getFeeItemsByCategory("INTENTION");

        Map<Long, BaseFeeItem> depositFeeItemMap = new HashMap<Long, BaseFeeItem>();
        if (depositFeeItems != null) {
            for (BaseFeeItem item : depositFeeItems) {
                depositFeeItemMap.put(item.getId(), item);
            }
        }
        Map<Long, BaseFeeItem> intentionFeeItemMap = new HashMap<Long, BaseFeeItem>();
        if (intentionFeeItems != null) {
            for (BaseFeeItem item : intentionFeeItems) {
                intentionFeeItemMap.put(item.getId(), item);
            }
        }

        int generated = 0;
        for (ContractFeeItem cfItem : contractFeeItems) {
            if (cfItem.getFeeItemId() == null) {
                continue;
            }
            // 判断是否为保证金类型
            BaseFeeItem baseItem = depositFeeItemMap.get(cfItem.getFeeItemId());
            boolean isIntention = false;
            if (baseItem == null) {
                baseItem = intentionFeeItemMap.get(cfItem.getFeeItemId());
                isIntention = true;
            }
            if (baseItem == null) {
                continue; // 非保证金类型，跳过
            }

            // 获取金额（calcValue 作为保证金金额）
            BigDecimal amount = cfItem.getCalcValue();
            if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
                log.warn("费用项目金额为0，跳过生成保证金, feeItemId={}, amount={}",
                        cfItem.getFeeItemId(), amount);
                continue;
            }

            // 检查是否已存在该费用项目对应的保证金（避免重复）
            List<MerchantDeposit> existing = depositMapper.selectByFeeItemId(cfItem.getFeeItemId());
            if (existing != null && !existing.isEmpty()) {
                // 进一步检查是否关联了当前合同
                boolean alreadyExists = false;
                for (MerchantDeposit dep : existing) {
                    if (dep.getContractId() != null && dep.getContractId().equals(contractId)
                            && dep.getDeleted() == 0) {
                        alreadyExists = true;
                        break;
                    }
                }
                if (alreadyExists) {
                    log.info("该合同已存在此费用项目的保证金，跳过, contractId={}, feeItemId={}",
                            contractId, cfItem.getFeeItemId());
                    continue;
                }
            }

            // 创建保证金记录
            MerchantDeposit deposit = new MerchantDeposit();
            deposit.setDepositNo(generateDepositNo());
            deposit.setMerchantId(merchantId);
            deposit.setMerchantName(merchantName);
            deposit.setContractId(contractId);
            deposit.setContractNo(contractNo);
            deposit.setDepositType(baseItem.getItemCode());
            deposit.setFeeItemId(cfItem.getFeeItemId());
            deposit.setFeeItemName(baseItem.getItemName());
            deposit.setSourceType(MerchantDeposit.SOURCE_CONTRACT);
            deposit.setSourceId(contractId);
            deposit.setSourceNo(contractNo);
            deposit.setTotalAmount(amount);
            deposit.setDeductedAmount(BigDecimal.ZERO);
            deposit.setRefundedAmount(BigDecimal.ZERO);
            deposit.setBalance(amount);
            deposit.setStatus(MerchantDeposit.STATUS_PENDING);
            deposit.setIsIntention(isIntention ? 1 : 0);

            this.save(deposit);
            generated++;
            log.info("合同审批通过，自动生成保证金, depositNo={}, merchantId={}, amount={}, feeItemId={}, isIntention={}",
                    deposit.getDepositNo(), merchantId, amount, cfItem.getFeeItemId(), isIntention);
        }
        log.info("合同审批通过，保证金自动生成完成, contractId={}, 生成数量={}", contractId, generated);
    }

    @Override
    public List<BaseFeeItem> getDepositTypes() {
        List<BaseFeeItem> items = baseFeeItemService.getFeeItemsByCategory("DEPOSIT");
        return items != null ? items : Collections.<BaseFeeItem>emptyList();
    }

    @Override
    public List<BaseFeeItem> getIntentionTypes() {
        List<BaseFeeItem> items = baseFeeItemService.getFeeItemsByCategory("INTENTION");
        return items != null ? items : Collections.<BaseFeeItem>emptyList();
    }

    // ========== 私有方法 ==========

    private String generateRecordNo(String type) {
        String prefix = type + LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        return generateSeqNo(prefix);
    }

    private String generateSeqNo(String prefix) {
        Long maxSeq = depositMapper.selectMaxSeqByPrefix(prefix);
        int seq = (maxSeq != null ? maxSeq.intValue() : 0) + 1;
        return prefix + String.format("%04d", seq);
    }

    private void saveVouchers(Long recordId, List<DepositDeductDTO.VoucherItem> vouchers) {
        for (DepositDeductDTO.VoucherItem item : vouchers) {
            MerchantDepositVoucher voucher = new MerchantDepositVoucher();
            voucher.setRecordId(recordId);
            voucher.setVoucherType(item.getVoucherType());
            voucher.setFileName(item.getFileName());
            voucher.setFileUrl(item.getFileUrl());
            voucher.setFileSize(item.getFileSize());
            voucherMapper.insert(voucher);
        }
    }

    private DepositVO toVO(MerchantDeposit deposit) {
        DepositVO vo = new DepositVO();
        BeanUtils.copyProperties(deposit, vo);
        return vo;
    }

    private DepositRecordVO toRecordVO(MerchantDepositRecord record) {
        DepositRecordVO vo = new DepositRecordVO();
        BeanUtils.copyProperties(record, vo);
        return vo;
    }

    private DepositVoucherVO toVoucherVO(MerchantDepositVoucher voucher) {
        DepositVoucherVO vo = new DepositVoucherVO();
        BeanUtils.copyProperties(voucher, vo);
        return vo;
    }

    private String getStatusName(String status) {
        if (status == null) return null;
        switch (status) {
            case "PENDING": return "待收";
            case "COLLECTED": return "已收";
            case "DEDUCTING": return "扣款中";
            case "REFUNDING": return "退款中";
            case "REFUNDED": return "已退";
            case "CLOSED": return "已结清";
            default: return status;
        }
    }

    private String formatPeriod(LocalDate start, LocalDate end) {
        if (start == null) return "";
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("yyyy-MM");
        if (end == null) return start.format(fmt);
        return start.format(fmt) + " ~ " + end.format(fmt);
    }
}
